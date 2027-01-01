/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.export.excel;

import jakarta.servlet.jsp.JspException;

import java.util.Calendar;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.DateUtil;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.TableModel;
import org.displaytag.properties.TableProperties;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ExcelCellTest {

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

    @Test
    void requiresSheetNameAndDerivesMissingColumnTitle() {
        final ExcelHssfView view = new ExcelHssfView();
        Assertions.assertThrows(JspException.class, () -> view.setSheetName(" "));
        final HeaderCell header = new HeaderCell();
        header.setBeanPropertyName("amount");
        Assertions.assertEquals("Amount", view.getHeaderCellValue(header));
    }
}
