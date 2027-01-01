/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.render;

import java.math.BigDecimal;

import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.displaytag.decorator.TableDecorator;
import org.displaytag.decorator.hssf.DecoratesHssf;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.TableModel;
import org.displaytag.properties.TableProperties;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openpdf.text.Document;
import org.openpdf.text.Font;
import org.openpdf.text.pdf.PdfPTable;

/**
 * The Class BinaryWriterTest.
 */
class BinaryWriterTest {

    /**
     * The Class ReportDecorator.
     */
    private static class ReportDecorator extends TableDecorator
            implements DecoratesHssf, ItextTableWriter.ItextDecorator {
        /** The sheet. */
        private HSSFSheet sheet;
        /** The table. */
        private PdfPTable table;
        /** The font. */
        private Font font;

        /**
         * Instantiates a new report decorator.
         */
        private ReportDecorator() {
        }

        @Override
        public void setSheet(final HSSFSheet value) {
            this.sheet = value;
        }

        @Override
        public void setTable(final PdfPTable value) {
            this.table = value;
        }

        @Override
        public void setFont(final Font value) {
            this.font = value;
        }
    }

    /**
     * Instantiates a new binary writer test.
     */
    BinaryWriterTest() {
    }

    /**
     * Pdf decorator receives table and font at row start.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void pdfDecoratorReceivesTableAndFontAtRowStart() throws Exception {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        final ReportDecorator decorator = new ReportDecorator();
        model.setTableDecorator(decorator);
        final PdfPTable table = new PdfPTable(1);
        final ItextTableWriter writer = new ItextTableWriter(table, new Document());
        writer.writeTableOpener(model);
        writer.writeDecoratedRowStart(model);
        Assertions.assertSame(table, decorator.table);
        Assertions.assertNotNull(decorator.font);
        writer.writeColumnValue(null, null);
        Assertions.assertEquals(1, table.size());
    }

    /**
     * Spreadsheet writer converts percentage and exposes sheet to decorator.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void spreadsheetWriterConvertsPercentageAndExposesSheetToDecorator() throws Exception {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        final HeaderCell header = new HeaderCell();
        header.setBeanPropertyName("rate");
        model.addColumnHeader(header);
        final ReportDecorator decorator = new ReportDecorator();
        try (HSSFWorkbook book = new HSSFWorkbook()) {
            final HssfTableWriter writer = new HssfTableWriter(book);
            writer.writeTableOpener(model);
            model.setTableDecorator(decorator);
            writer.writeTableHeader(model);
            writer.writeRowOpener(null);
            writer.writeColumnOpener(null);
            writer.writeCellValue(new BigDecimal("12.5") {
                @Override
                public String toString() {
                    return "12.5%";
                }
            });
            writer.writeDecoratedRowFinish(model);
            Assertions.assertSame(book.getSheetAt(0), decorator.sheet);
            Assertions.assertSame(writer.getSheet(), decorator.sheet);
            Assertions.assertEquals(writer.getSheetName(), decorator.sheet.getSheetName());
            Assertions.assertEquals("Rate", decorator.sheet.getRow(0).getCell(0).getStringCellValue());
            Assertions.assertEquals(0.125, decorator.sheet.getRow(1).getCell(0).getNumericCellValue());
        }
    }
}
