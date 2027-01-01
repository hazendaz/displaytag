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
import java.util.Calendar;
import java.util.GregorianCalendar;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.DateUtil;
import org.displaytag.export.excel.DefaultHssfExportView;
import org.displaytag.model.Cell;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.Row;
import org.displaytag.model.TableModel;
import org.displaytag.properties.TableProperties;
import org.displaytag.render.TableTotaler;
import org.displaytag.test.DebugLogging;
import org.displaytag.util.HtmlAttributeMap;
import org.displaytag.util.MultipleHtmlAttribute;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
        final HeaderCell name = new HeaderCell();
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
        model.getHeaderCellList().get(0).setTitle("Product");
        model.getProperties().setProperty(FopExportView.SPECIFIC_STYLESHEET,
                "<xsl:stylesheet version='1.0' xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>"
                        + "<xsl:template match='/'><invalid/></xsl:template></xsl:stylesheet>");
        final FopExportView view = new FopExportView();
        view.setParameters(model, true, true, false);
        final JspException error = Assertions.assertThrows(JspException.class,
                () -> view.doExport(new ByteArrayOutputStream()));
        Assertions.assertTrue(error.getMessage().contains("invalid xsl-fo"), error.getMessage());
    }
}
