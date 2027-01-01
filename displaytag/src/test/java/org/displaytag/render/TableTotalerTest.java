/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.render;

import jakarta.servlet.jsp.JspException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.displaytag.decorator.DisplaytagColumnDecorator;
import org.displaytag.decorator.TotalTableDecorator;
import org.displaytag.export.DefaultPdfExportView;
import org.displaytag.export.FopExportView;
import org.displaytag.export.XmlTotalsWriter;
import org.displaytag.export.excel.DefaultHssfExportView;
import org.displaytag.model.Cell;
import org.displaytag.model.Column;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.Row;
import org.displaytag.model.TableModel;
import org.displaytag.properties.TableProperties;
import org.displaytag.test.KnownValue;
import org.displaytag.util.HtmlAttributeMap;
import org.displaytag.util.MultipleHtmlAttribute;
import org.displaytag.util.TagConstants;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.mock.web.MockPageContext;
import org.xmlunit.assertj3.XmlAssert;

/**
 * User: rapruitt Date: May 31, 2010 Time: 1:08:02 PM.
 */
public class TableTotalerTest {

    /**
     * Instantiates a new table totaler test.
     */
    public TableTotalerTest() {
    }

    /**
     * Gets the model.
     *
     * @return the model
     */
    TableModel getModel() {
        final TableProperties props = TableProperties.getInstance(null);
        final TableModel model = new TableModel(props, "", null);
        model.setRowListPage(model.getRowListFull());
        {
            final HeaderCell ha = new HeaderCell();
            ha.setTitle("ColumnAnt");
            ha.setBeanPropertyName("ant");
            ha.setHtmlAttributes(new HtmlAttributeMap());
            ha.setGroup(1);
            model.addColumnHeader(ha);
        }
        {
            final HeaderCell hb = new HeaderCell();
            hb.setTitle("Column2");
            hb.setHtmlAttributes(new HtmlAttributeMap());
            hb.setBeanPropertyName("bee");
            hb.setGroup(2);
            model.addColumnHeader(hb);
        }
        {
            final HeaderCell hb = new HeaderCell();
            hb.setTitle("long");
            hb.setBeanPropertyName("camel");
            hb.setTotaled(false);
            final HtmlAttributeMap mm = new HtmlAttributeMap();
            mm.put(TagConstants.ATTRIBUTE_STYLE, "font-weight: bold; text-align: right");
            mm.put(TagConstants.ATTRIBUTE_CLASS, new MultipleHtmlAttribute("right rowish"));
            hb.setHtmlAttributes(mm);
            model.addColumnHeader(hb);
        }
        {
            final HeaderCell hb = new HeaderCell();
            hb.setTitle("Column3");
            hb.setHtmlAttributes(new HtmlAttributeMap());
            hb.setBeanPropertyName("two");
            hb.setTotaled(true);
            model.addColumnHeader(hb);
        }
        model.addRow(new Row(new KnownValue(), 0));
        model.addRow(new Row(new KnownValue(), 1));
        final KnownValue third = new KnownValue();
        third.beeValue = "BeeAnt";
        third.twoValue = 3;
        third.camelValue = "arealllylongtextstringthatshouldforceafailuretowrapontheoutputline";
        // third.camelValue = "a reallly long text string that should force a failure to wrap on the output line";
        model.addRow(new Row(third, 2));
        final KnownValue antv = new KnownValue();
        antv.antValue = "bee";
        antv.twoValue = 4;
        model.addRow(new Row(antv, 3));
        return model;
    }

    /**
     * Test simple totals correct.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testSimpleTotalsCorrect() throws Exception {
        final TableModel m = this.getModel();
        final TableTotaler tt = new TableTotaler();
        m.setTotaler(tt);
        tt.init(m);
        final XmlTotalsWriter tw = new XmlTotalsWriter(m);
        tw.writeTable(m, "safd");
        final String xml = tw.getXml();
        XmlAssert xmlAssert = XmlAssert.assertThat(xml);
        xmlAssert.valueByXPath("//subgroup[@grouped-by=0]/subtotal/subtotal-cell[4]").isEqualTo("11.0");
        xmlAssert.valueByXPath("//subgroup[@grouped-by=1]/subtotal/subtotal-cell[4]").isEqualTo("7.0");
        xmlAssert.valueByXPath("//subgroup[@grouped-by=2]/subtotal/subtotal-cell[4]").isEqualTo("4.0");
        xmlAssert.hasXPath("//cell[@text-align='right']");

        final File f = Files.createTempFile("displaytag", "pdf").toFile();

        FopExportView.transform(tw.getXml(), "/org/displaytag/export/asFo_us.xsl", f);

        // verify that the total for the entire table is correct
        // We want an overlay that gives us a model of the grouping, so
        // Ant | Bee | Value grouping
        // --------- --
        // A | B | 2 0, 1 2
        // A | B | 2
        // A | BA | 2 2, 2
        // B | B | 2
        // reduces to
        // A:B=2
        // A:BB=3
        // A=5

        // so, GroupTotal[] = getGroups(colNumber) for colNumber = 1 gives GroupTotal[a],GroupTotal[b]
        // for colNumber = 2 gives GroupTotal[a:b],GroupTotal[a:ba],GroupTotal[b:b]

    }

    /**
     * Spreadsheet merges caption and footer across all columns.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void spreadsheetMergesCaptionAndFooterAcrossAllColumns() throws Exception {
        final TableModel model = this.getModel();
        model.setCaption("Sales");
        model.setFooter("End of report");
        final DefaultHssfExportView view = new DefaultHssfExportView();
        view.setParameters(model, true, true, false);
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        view.doExport(out);
        try (HSSFWorkbook book = new HSSFWorkbook(new ByteArrayInputStream(out.toByteArray()))) {
            final var sheet = book.getSheetAt(0);
            Assertions.assertEquals("Sales", sheet.getRow(0).getCell(0).getStringCellValue());
            Assertions.assertEquals("End of report",
                    sheet.getRow(sheet.getLastRowNum()).getCell(0).getStringCellValue());
            Assertions.assertEquals("A1:D1", sheet.getMergedRegion(0).formatAsString());
            Assertions.assertEquals(sheet.getLastRowNum(),
                    sheet.getMergedRegion(sheet.getNumMergedRegions() - 1).getFirstRow());
        }
    }

    /**
     * Pdf includes caption and footer.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void pdfIncludesCaptionAndFooter() throws Exception {
        final TableModel model = this.getModel();
        model.setCaption("Sales");
        model.setFooter("End of report");
        final DefaultPdfExportView view = new DefaultPdfExportView();
        view.setParameters(model, true, true, false);
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        view.doExport(out);
        try (PdfReader reader = new PdfReader(out.toByteArray())) {
            final String text = new PdfTextExtractor(reader).getTextFromPage(1);
            Assertions.assertTrue(text.contains("Sales"), text);
            Assertions.assertTrue(text.contains("End of report"), text);
        }
    }

    /**
     * Spreadsheet recognizes formatted numbers.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void spreadsheetRecognizesFormattedNumbers() throws Exception {
        try (HSSFWorkbook book = new HSSFWorkbook()) {
            final HssfTableWriter writer = new HssfTableWriter(book);
            Assertions.assertTrue(writer.isNumber("$1,200.50"));
            Assertions.assertTrue(writer.isNumber("42%"));
            Assertions.assertFalse(writer.isNumber(null));
            Assertions.assertFalse(writer.isNumber("unknown"));
        }
    }

    /**
     * Group change resets subtotal and preserves grand total.
     */
    @Test
    void groupChangeResetsSubtotalAndPreservesGrandTotal() {
        final TableModel model = this.getModel();
        final List<Row> rows = model.getRowListFull();
        model.getHeaderCellList().get(3)
                .setColumnDecorators(new DisplaytagColumnDecorator[] { (value, page, media) -> "$" + value });
        final TotalTableDecorator totals = new TotalTableDecorator();
        totals.setSubtotalLabel("Subtotal for {0}");
        totals.setTotalLabel("Grand total");
        totals.init(new MockPageContext(), rows, model);
        for (int i = 0; i < 3; i++) {
            totals.initRow(rows.get(i).getObject(), i, i);
            Assertions.assertNull(totals.startRow());
            Assertions.assertEquals("", totals.finishRow());
        }
        totals.initRow(rows.get(3).getObject(), 3, 3);
        final String first = totals.startRow();
        Assertions.assertTrue(first.contains("Subtotal for ant"), first);
        Assertions.assertTrue(first.contains("$7.0"), first);
        Assertions.assertTrue(first.contains("right rowish"), first);
        final String last = totals.finishRow();
        Assertions.assertTrue(last.contains("Subtotal for bee"), last);
        Assertions.assertTrue(last.contains("$4.0"), last);
        Assertions.assertTrue(last.contains("Grand total"), last);
        Assertions.assertTrue(last.contains("$11.0"), last);
    }

    /**
     * Totals ignore missing and empty values but reject text.
     */
    @Test
    void totalsIgnoreMissingAndEmptyValuesButRejectText() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        final HeaderCell header = new HeaderCell();
        header.setTitle("Amount");
        header.setTotaled(true);
        model.addColumnHeader(header);
        for (final Object value : new Object[] { null, "", 2, 3 }) {
            final Row row = new Row(value, model.getRowListFull().size());
            row.addCell(new Cell(value));
            model.addRow(row);
        }
        final TableTotaler totals = new TableTotaler();
        totals.init(model);
        Assertions.assertEquals(5.0, totals.getTotalForList(model.getRowListFull(), header.getColumnNumber()));
        Assertions.assertEquals(2, totals.add(null, 2, null));
        Assertions.assertEquals("", totals.formatTotal(header, null));
        Assertions.assertEquals("n/a", totals.formatTotal(header, "n/a"));
        final Column column = new Column(header, new Cell("text"), model.getRowListFull().get(0));
        Assertions.assertThrows(UnsupportedOperationException.class, () -> totals.add(column, null, "text"));
    }

    /**
     * Null and unreadable amounts do not contribute to total.
     */
    @Test
    void nullAndUnreadableAmountsDoNotContributeToTotal() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        final HeaderCell amount = new HeaderCell();
        amount.setBeanPropertyName("missing");
        amount.setShowNulls(true);
        model.addColumnHeader(amount);
        model.addRow(new Row(new Object(), 0));
        model.addRow(new Row(java.util.Map.of(), 1));
        final Row valid = new Row("item", 2);
        valid.addCell(new Cell(8));
        model.addRow(valid);
        final TableTotaler totals = new TableTotaler();
        totals.init(model);
        Assertions.assertEquals(8.0, totals.getTotalForList(model.getRowListFull(), 0));
    }

    /**
     * Table writer propagates opening failure.
     */
    @Test
    void tableWriterPropagatesOpeningFailure() {
        final IOException cause = new IOException("Closed");
        final TableWriterAdapter writer = new TableWriterAdapter() {
            @Override
            protected void writeTableOpener(final TableModel model) throws IOException {
                throw cause;
            }
        };
        final TableModel model = getModel();
        final JspException error = Assertions.assertThrows(JspException.class, () -> writer.writeTable(model, "data"));
        Assertions.assertSame(cause, error.getCause());
    }
}
