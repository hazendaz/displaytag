/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.export.excel;

import jakarta.servlet.jsp.JspException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Calendar;

import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.DateUtil;
import org.displaytag.model.Cell;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.Row;
import org.displaytag.model.TableModel;
import org.displaytag.properties.TableProperties;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class ExcelCellTest.
 */
class ExcelCellTest {

    /**
     * Instantiates a new excel cell test.
     */
    ExcelCellTest() {
    }

    /**
     * Writes typed cells and blanks for missing numbers.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void writesTypedCellsAndBlanksForMissingNumbers() throws Exception {
        final ExcelHssfView view = new ExcelHssfView();
        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        try (HSSFWorkbook book = new HSSFWorkbook()) {
            view.setWb(book);
            view.setParameters(model, true, false, true);
            Assertions.assertSame(model, view.getTableModel());
            Assertions.assertTrue(view.isExportFull());
            Assertions.assertFalse(view.isIncludeHeaderInExport());
            Assertions.assertTrue(view.isDecorateExport());

            final var row = book.createSheet().createRow(0);
            final Calendar date = Calendar.getInstance();
            date.clear();
            date.set(2024, Calendar.FEBRUARY, 29);
            view.writeCell(null, row.createCell(0));
            view.writeCell(Double.NaN, row.createCell(1));
            view.writeCell(12.75, row.createCell(2));
            view.writeCell(date, row.createCell(3));
            Assertions.assertEquals("", row.getCell(0).getStringCellValue());
            Assertions.assertEquals("", row.getCell(1).getStringCellValue());
            Assertions.assertEquals(12.75, row.getCell(2).getNumericCellValue());
            Assertions.assertTrue(DateUtil.isCellDateFormatted(row.getCell(3)));
            Assertions.assertEquals(date.getTime(), row.getCell(3).getDateCellValue());
        }
    }

    /**
     * Requires sheet name and derives missing column title.
     */
    @Test
    void requiresSheetNameAndDerivesMissingColumnTitle() {
        final ExcelHssfView view = new ExcelHssfView();
        Assertions.assertThrows(JspException.class, () -> view.setSheetName(" "));
        final HeaderCell header = new HeaderCell();
        header.setBeanPropertyName("amount");
        Assertions.assertEquals("Amount", view.getHeaderCellValue(header));
    }

    /**
     * Headerless export starts with data and limits sheet name length.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void headerlessExportStartsWithDataAndLimitsSheetNameLength() throws Exception {
        final ExcelHssfView view = new ExcelHssfView();
        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        model.addColumnHeader(new HeaderCell());
        final Row row = new Row("value", 0);
        row.addCell(new Cell("value"));
        model.addRow(row);
        model.getProperties().setProperty(ExcelUtils.EXCEL_SHEET_NAME, "A".repeat(32));
        view.setParameters(model, true, false, false);
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        view.doExport(out);
        try (HSSFWorkbook book = new HSSFWorkbook(new ByteArrayInputStream(out.toByteArray()))) {
            Assertions.assertEquals("A".repeat(28) + "...", book.getSheetName(0));
            Assertions.assertEquals("value", book.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
        }
        Assertions.assertNull(ExcelUtils.escapeColumnValue(null));
    }

    /**
     * Custom styles use assigned workbook.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void customStylesUseAssignedWorkbook() throws Exception {
        final ExcelHssfView detached = new ExcelHssfView() {
            @Override
            public HSSFWorkbook getWb() {
                return null;
            }
        };
        Assertions.assertNull(detached.getNewCellStyle());
        final ExcelUtils utils = new ExcelUtils(null);
        Assertions.assertNull(utils.getNewCellStyle());
        try (HSSFWorkbook book = new HSSFWorkbook()) {
            utils.setWb(book);
            utils.initCellStyles(TableProperties.getInstance(null));
            final HSSFCellStyle style = utils.getNewCellStyle();
            utils.addCellStyle("currency", style);
            Assertions.assertSame(style, utils.getStyle("currency"));
            final ExcelHssfView view = new ExcelHssfView();
            view.setWb(book);
            final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
            view.setModel(model);
            Assertions.assertSame(model, view.getModel());
            Assertions.assertNotNull(view.createRowStyle(book, 0, null));
            for (final ExcelUtils.CellFormatTypes type : ExcelUtils.CellFormatTypes.values()) {
                Assertions.assertNotNull(utils.getStyle(type.name().toLowerCase(java.util.Locale.ROOT)));
            }
        }
    }
}
