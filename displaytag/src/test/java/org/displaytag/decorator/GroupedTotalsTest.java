/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.decorator;

import java.util.List;
import java.util.Map;

import org.displaytag.model.Cell;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.Row;
import org.displaytag.model.TableModel;
import org.displaytag.properties.TableProperties;
import org.displaytag.util.HtmlAttributeMap;
import org.displaytag.util.MultipleHtmlAttribute;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class GroupedTotalsTest.
 */
class GroupedTotalsTest {

    /**
     * Instantiates a new grouped totals test.
     */
    GroupedTotalsTest() {
    }

    /**
     * Column.
     *
     * @param group
     *            the group
     *
     * @return the header cell
     */
    private HeaderCell column(final int group) {
        final HeaderCell header = new HeaderCell();
        header.setGroup(group);
        header.setHtmlAttributes(new HtmlAttributeMap());
        return header;
    }

    /**
     * Nested subtotals skip missing levels and blank amounts.
     */
    @Test
    void nestedSubtotalsSkipMissingLevelsAndBlankAmounts() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        model.addColumnHeader(column(3));
        model.addColumnHeader(column(1));
        final HeaderCell amount = column(0);
        amount.setShowNulls(true);
        amount.setTotaled(true);
        amount.getHtmlAttributes().put("class", new MultipleHtmlAttribute("money"));
        model.addColumnHeader(amount);
        for (final Object value : new Object[] { null, "", 7 }) {
            final Row row = new Row("item", model.getRowListFull().size());
            row.addCell(new Cell("Shop"));
            row.addCell(new Cell("East"));
            row.addCell(new Cell(value));
            model.addRow(row);
        }
        model.setRowListPage(model.getRowListFull());
        final MultilevelTotalTableDecorator totals = new MultilevelTotalTableDecorator();
        totals.init(null, model.getRowListFull(), model);
        totals.initRow("item", 0, 0);
        totals.startOfGroup("East", 1);
        Assertions.assertTrue(totals.startRow().contains("East"));
        Assertions.assertNull(totals.finishRow());
        totals.initRow("item", 2, 2);
        totals.endOfGroup("East", 1);
        totals.endOfGroup("Shop", 3);
        final String html = totals.finishRow();
        Assertions.assertTrue(html.contains("Shop"), html);
        Assertions.assertTrue(html.contains("East"), html);
        Assertions.assertTrue(html.contains("money"), html);
        Assertions.assertEquals(3, html.split("7\\.0", -1).length - 1, html);
        final RuntimeException error = Assertions.assertThrows(RuntimeException.class, () -> totals.getCellValue(9, 0));
        Assertions.assertTrue(error.getMessage().contains("9"));
    }

    /**
     * Ungrouped rows with missing amounts contribute zero.
     */
    @Test
    void ungroupedRowsWithMissingAmountsContributeZero() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        model.addColumnHeader(column(0));
        final HeaderCell amount = column(0);
        amount.setBeanPropertyName("amount");
        amount.setTotaled(true);
        model.addColumnHeader(amount);
        final List<Map<String, Integer>> rows = List.of(Map.of(), Map.of("amount", 5));
        final TotalTableDecorator totals = new TotalTableDecorator();
        totals.init(null, rows, model);
        for (int i = 0; i < rows.size(); i++) {
            totals.initRow(rows.get(i), i, i);
            Assertions.assertNull(totals.startRow());
            if (i == 0) {
                Assertions.assertEquals("", totals.finishRow());
            }
        }
        Assertions.assertTrue(totals.finishRow().contains(">5.0</td>"));
    }
}
