/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.export;

import jakarta.servlet.jsp.JspException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.Calendar;
import java.util.GregorianCalendar;

import javax.xml.transform.TransformerFactory;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.DateUtil;
import org.displaytag.exception.BaseNestableJspTagException;
import org.displaytag.exception.SeverityEnum;
import org.displaytag.export.excel.DefaultHssfExportView;
import org.displaytag.export.excel.ExcelHssfView;
import org.displaytag.export.excel.HssfDoubleExportView;
import org.displaytag.model.Cell;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.Row;
import org.displaytag.model.TableModel;
import org.displaytag.properties.MediaTypeEnum;
import org.displaytag.properties.TableProperties;
import org.displaytag.render.TableTotaler;
import org.displaytag.test.DebugLogging;
import org.displaytag.util.HtmlAttributeMap;
import org.displaytag.util.MultipleHtmlAttribute;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

/**
 * The Class SparseExportTest.
 */
class SparseExportTest {

    /**
     * Instantiates a new sparse export test.
     */
    SparseExportTest() {
    }

    /**
     * Report.
     *
     * @param value
     *            the value
     *
     * @return the table model
     */
    private TableModel report(final Object value) {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        final HeaderCell name = new HeaderCell() {
            @Override
            public String getTitle() {
                return null;
            }
        };
        name.setBeanPropertyName("product");
        name.setMaxLength(20);
        model.addColumnHeader(name);
        final HeaderCell optional = new HeaderCell();
        optional.setTitle("Optional");
        optional.setShowNulls(true);
        model.addColumnHeader(optional);
        final Row row = new Row("item", 0);
        row.addCell(new Cell("Pencil"));
        row.addCell(new Cell(value));
        model.addRow(row);
        model.setRowListPage(model.getRowListFull());
        return model;
    }

    /**
     * Pdf handles missing values and optional headers.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void pdfHandlesMissingValuesAndOptionalHeaders() throws Exception {
        for (final BinaryExportView view : new BinaryExportView[] { new PdfView(), new DefaultPdfExportView() }) {
            for (final boolean header : new boolean[] { true, false }) {
                view.setParameters(report(null), true, header, false);
                final ByteArrayOutputStream out = new ByteArrayOutputStream();
                view.doExport(out);
                try (PdfReader reader = new PdfReader(out.toByteArray())) {
                    final String text = new PdfTextExtractor(reader).getTextFromPage(1);
                    Assertions.assertTrue(text.contains("Pencil"), text);
                    Assertions.assertFalse(text.contains("null"), text);
                    Assertions.assertEquals(header || view instanceof DefaultPdfExportView, text.contains("Product"),
                            text);
                }
            }
        }
    }

    /**
     * Spreadsheet keeps calendar and omits totals for plain columns.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void spreadsheetKeepsCalendarAndOmitsTotalsForPlainColumns() throws Exception {
        final Calendar date = new GregorianCalendar(2024, Calendar.MARCH, 12);
        final TableModel model = report(date);
        model.setTotaler(TableTotaler.NULL);
        final DefaultHssfExportView view = new DefaultHssfExportView();
        view.setParameters(model, true, true, false);
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        view.doExport(out);
        try (HSSFWorkbook book = new HSSFWorkbook(new ByteArrayInputStream(out.toByteArray()))) {
            final var sheet = book.getSheetAt(0);
            Assertions.assertEquals("Product", sheet.getRow(0).getCell(0).getStringCellValue());
            Assertions.assertEquals(1, sheet.getLastRowNum());
            final var cell = sheet.getRow(1).getCell(1);
            Assertions.assertTrue(DateUtil.isCellDateFormatted(cell));
            Assertions.assertEquals(date.getTime(), cell.getDateCellValue());
        }
    }

    /**
     * Xml omits empty attributes and initializes totals.
     */
    @Test
    void xmlOmitsEmptyAttributesAndInitializesTotals() {
        final TableModel model = report(null);
        model.setTotaler(TableTotaler.NULL);
        final XmlTotalsWriter writer = new XmlTotalsWriter(model);
        Assertions.assertNotSame(TableTotaler.NULL, model.getTotaler());
        final HtmlAttributeMap attrs = new HtmlAttributeMap();
        attrs.put("class", new MultipleHtmlAttribute(""));
        final String before = writer.getXml();
        writer.writeAttributes(null);
        writer.writeAttributes(attrs);
        Assertions.assertEquals(before, writer.getXml());
    }

    /**
     * Delimited views quote special values.
     */
    @Test
    void delimitedViewsQuoteSpecialValues() {
        final CsvView csv = new CsvView();
        Assertions.assertEquals("\"red,blue\"", csv.escapeColumnValue("red,blue"));
        Assertions.assertNull(new ExcelView().escapeColumnValue(null));
    }

    /**
     * Invalid formatting objects report stylesheet failure.
     */
    @Test
    @ExtendWith(DebugLogging.class)
    void invalidFormattingObjectsReportStylesheetFailure() {
        final TableModel model = report(3);

        model.getProperties().setProperty(FopExportView.SPECIFIC_STYLESHEET,
                "<xsl:stylesheet version='1.0' xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>"
                        + "<xsl:template match='/'><invalid/></xsl:template></xsl:stylesheet>");
        final FopExportView view = new FopExportView();
        view.setParameters(model, true, true, false);
        final JspException error = Assertions.assertThrows(JspException.class,
                () -> view.doExport(new ByteArrayOutputStream()));
        Assertions.assertTrue(error.getMessage().contains("invalid xsl-fo"), error.getMessage());
    }

    /**
     * Spreadsheet exports preserve write failure.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void spreadsheetExportsPreserveWriteFailure() throws Exception {
        final IOException failure = new IOException("Output closed");
        final OutputStream closed = new OutputStream() {
            @Override
            public void write(final int value) throws IOException {
                throw failure;
            }
        };
        for (final BinaryExportView view : new BinaryExportView[] { new DefaultHssfExportView(),
                new HssfDoubleExportView(), new ExcelHssfView() }) {
            view.setParameters(report(2), true, true, false);
            Assertions.assertEquals("application/vnd.ms-excel", view.getMimeType());
            final BaseNestableJspTagException error = Assertions.assertThrows(BaseNestableJspTagException.class,
                    () -> view.doExport(closed));
            Assertions.assertEquals(SeverityEnum.ERROR, error.getSeverity());
            Assertions.assertSame(failure, error.getCause());
        }
    }

    /**
     * Document initialization failure is reported as export error.
     */
    @Test
    void documentInitializationFailureIsReportedAsExportError() {
        final DocumentException failure = new DocumentException("Unable to open document");
        final DefaultItextExportView view = new DefaultItextExportView() {
            @Override
            protected void initItextWriter(final Document document, final OutputStream out) {
                throw failure;
            }
        };
        Assertions.assertNull(view.getMimeType());
        view.setParameters(report(1), true, true, false);
        final BaseNestableJspTagException error = Assertions.assertThrows(BaseNestableJspTagException.class,
                () -> view.doExport(new ByteArrayOutputStream()));
        Assertions.assertSame(failure, error.getCause());
        Assertions.assertEquals(SeverityEnum.ERROR, error.getSeverity());
    }

    /**
     * Stylesheet compilation and execution failures are distinct.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void stylesheetCompilationAndExecutionFailuresAreDistinct() throws Exception {
        final FopExportView view = new FopExportView();
        final TableModel model = report(2);
        view.setParameters(model, true, true, false);
        final String stylesheet = "<xsl:stylesheet version='1.0' xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>"
                + "<xsl:template match='/'><xsl:message terminate='yes'>stop</xsl:message></xsl:template></xsl:stylesheet>";
        model.getProperties().setProperty(FopExportView.SPECIFIC_STYLESHEET, "<broken>");
        final JspException config = Assertions.assertThrows(JspException.class,
                () -> view.doExport(new ByteArrayOutputStream()));
        Assertions.assertTrue(config.getMessage().contains("Cannot configure"), config.getMessage());
        model.getProperties().setProperty(FopExportView.SPECIFIC_STYLESHEET, stylesheet);
        final JspException transform = Assertions.assertThrows(JspException.class,
                () -> view.doExport(new ByteArrayOutputStream()));
        Assertions.assertTrue(transform.getMessage().contains("creating pdf output"), transform.getMessage());
        final var identity = TransformerFactory.newInstance().newTransformer();
        final JspException diagnostic = Assertions.assertThrows(JspException.class,
                () -> view.logXsl("<broken>", identity, null));
        Assertions.assertTrue(diagnostic.getMessage().contains("creating pdf output"));
    }

    /**
     * Xml emits an empty row for items with no columns.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    @ExtendWith(DebugLogging.class)
    void xmlEmitsAnEmptyRowForItemsWithNoColumns() throws Exception {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        model.setMedia(MediaTypeEnum.XML);
        model.getProperties().setProperty("export.amount", "page");
        model.addRow(new Row("one", 0));
        model.addRow(new Row("two", 1));
        model.setRowListPage(model.getRowListFull().subList(0, 1));
        final XmlTotalsWriter writer = new XmlTotalsWriter(model);
        writer.writeTable(model, "data");
        Assertions.assertEquals(1, writer.getXml().split("<row/>", -1).length - 1, writer.getXml());
    }

    /**
     * Standalone transform rejects non stylesheet resource before writing.
     *
     * @param directory
     *            the directory
     */
    @Test
    void standaloneTransformRejectsNonStylesheetResourceBeforeWriting(@TempDir final Path directory) {
        final Path output = directory.resolve("report.pdf");
        final JspException failure = Assertions.assertThrows(JspException.class, () -> FopExportView
                .transform("<table/>", "/org/displaytag/properties/displaytag.properties", output.toFile()));
        Assertions.assertTrue(failure.getMessage().contains("Cannot configure pdf export"));
        Assertions.assertFalse(java.nio.file.Files.exists(output));
    }
}
