/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.decorator;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.displaytag.exception.DecoratorException;
import org.displaytag.exception.ObjectLookupException;
import org.displaytag.model.Cell;
import org.displaytag.model.Column;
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

    /**
     * Custom subtotal rows and grand total use configured labels.
     */
    @Test
    void customSubtotalRowsAndGrandTotalUseConfiguredLabels() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        model.addColumnHeader(column(1));
        model.addColumnHeader(column(0));
        final HeaderCell amount = column(0);
        amount.setTotaled(true);
        model.addColumnHeader(amount);
        for (int i = 0; i < 2; i++) {
            final Row row = new Row("line", i);
            row.addCell(new Cell("North"));
            row.addCell(new Cell("Shop"));
            row.addCell(new Cell(3));
            model.addRow(row);
        }
        model.setRowListPage(model.getRowListFull());
        final MultilevelTotalTableDecorator totals = new MultilevelTotalTableDecorator();
        totals.setGrandTotalDescription("All shops");
        totals.setGrandTotalLabel("all-label");
        totals.setGrandTotalSum("all-sum");
        totals.setGrandTotalNoSum("all-blank");
        totals.setSubtotalLabel("Region {0}", Locale.ENGLISH);
        totals.setSubtotalLabelClass("region-label");
        totals.setSubtotalValueClass("region-value");
        totals.setSubtotalHeaderClass("region-heading");
        totals.init(null, model.getRowListFull(), model);
        totals.initRow("line", 1, 1);
        totals.startOfGroup("North", 1);
        Assertions.assertTrue(totals.startRow().contains("region-heading"));
        totals.endOfGroup("North", 1);
        final String html = totals.finishRow();
        for (final String fragment : List.of("All shops", "all-label", "all-sum", "all-blank", "Region North",
                "region-label", "region-value", "6.0")) {
            Assertions.assertTrue(html.contains(fragment), html);
        }
        final MultilevelTotalTableDecorator.GroupTotals group = totals.new GroupTotals(0);
        group.setTotalsRowOpen("<tr id='north'>");
        group.setTotalLabelClass("label");
        group.setTotalValueClass("amount");
        final StringBuilder output = new StringBuilder();
        group.printTotals(1, output);
        Assertions.assertTrue(output.toString().startsWith("<tr id='north'>"));
        Assertions.assertTrue(output.toString().contains("label group-1"));
        Assertions.assertTrue(output.toString().contains("amount group-1"));
    }

    /**
     * Missing properties are skipped for totals but reported for explicit cell lookups.
     */
    @Test
    void missingPropertiesAreSkippedForTotalsButReportedForExplicitCellLookups() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        final HeaderCell header = column(0);
        header.setBeanPropertyName("missing");
        header.setTotaled(true);
        model.addColumnHeader(header);
        final Row row = new Row(new Object(), 0);
        model.addRow(row);
        model.setRowListPage(model.getRowListFull());
        final MultilevelTotalTableDecorator totals = new MultilevelTotalTableDecorator();
        totals.init(null, model.getRowListFull(), model);
        totals.initRow(row.getObject(), 0, 0);
        Assertions.assertNull(totals.getTotalForColumn(0, 0, 0));
        Assertions.assertTrue(totals.finishRow().contains("Grand Total"));
        final RuntimeException lookup = Assertions.assertThrows(RuntimeException.class,
                () -> totals.getCellValue(0, 0));
        Assertions.assertInstanceOf(ObjectLookupException.class, lookup.getCause());
        final RuntimeException add = Assertions.assertThrows(RuntimeException.class,
                () -> header.addCell(new Column(header, Cell.EMPTY_CELL, row)));
        Assertions.assertInstanceOf(ObjectLookupException.class, add.getCause());
    }

    /**
     * Failed formatting keeps original total.
     */
    @Test
    void failedFormattingKeepsOriginalTotal() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        final HeaderCell amount = column(0);
        amount.setBeanPropertyName("amount");
        amount.setTotaled(true);
        amount.setColumnDecorators(new DisplaytagColumnDecorator[] { (value, page, media) -> {
            throw new DecoratorException(getClass(), "format failed", new IllegalArgumentException());
        } });
        model.addColumnHeader(amount);
        final Map<String, Integer> row = Map.of("amount", 5);
        final MultilevelTotalTableDecorator multi = new MultilevelTotalTableDecorator();
        multi.init(null, List.of(row), model);
        Assertions.assertEquals("5", multi.formatTotal(amount, 5));
        final TotalTableDecorator totals = new TotalTableDecorator();
        totals.init(null, List.of(row), model);
        totals.initRow(row, 0, 0);
        totals.startRow();
        Assertions.assertTrue(totals.finishRow().contains(">5.0</td>"));
    }
}
