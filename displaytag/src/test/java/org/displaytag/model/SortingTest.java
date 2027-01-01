/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.model;

import java.text.Collator;
import java.util.List;
import java.util.Locale;

import org.apache.commons.beanutils2.ConvertUtils;
import org.apache.commons.beanutils2.Converter;
import org.displaytag.decorator.TableDecorator;
import org.displaytag.properties.TableProperties;
import org.displaytag.test.NumberComparator;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class SortingTest.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.displaytag.test.DebugLogging.class)
class SortingTest {

    /**
     * Instantiates a new sorting test.
     */
    SortingTest() {
    }

    /**
     * Cells use collation for strings and natural order for numbers.
     */
    @Test
    void cellsUseCollationForStringsAndNaturalOrderForNumbers() {
        final DefaultComparator comparator = new DefaultComparator(Collator.getInstance(Locale.ENGLISH));
        Assertions.assertEquals(0, comparator.compare(new Cell("Café"), new Cell("CAFE")));
        Assertions.assertTrue(comparator.compare(new Cell(2), new Cell(10)) < 0);
        Assertions.assertTrue(comparator.compare(new Cell(2), 1) > 0);
        Assertions.assertThrows(ClassCastException.class, () -> comparator.compare(new Cell("2"), new Cell(2)));
        Assertions.assertTrue(comparator.compare(Cell.EMPTY_CELL, new Cell(1)) < 0);
        Assertions.assertTrue(comparator.compare(new Cell(1), Cell.EMPTY_CELL) > 0);
    }

    /**
     * Non comparable values use text.
     */
    @Test
    void nonComparableValuesUseText() {
        final Object value = new Object() {
            @Override
            public String toString() {
                return "text";
            }
        };
        final DefaultComparator comparator = new DefaultComparator();
        Assertions.assertEquals(0, comparator.compare(value, "text"));
        Assertions.assertEquals(0, comparator.compare("text", value));
    }

    /**
     * Null rows sort before values in ascending order.
     */
    @Test
    void nullRowsSortBeforeValuesInAscendingOrder() {
        final Row row = new Row("present", 0);
        row.addCell(new Cell("item"));
        final RowSorter sorter = new RowSorter(0, null, null, true, new DefaultComparator());
        Assertions.assertEquals(0, sorter.compare(null, null));
        Assertions.assertTrue(sorter.compare(row, null) > 0);
        Assertions.assertTrue(sorter.compare(null, row) < 0);
        final RowSorter byProperty = new RowSorter(0, "currentRowObject", new TableDecorator() {
        }, false, new DefaultComparator());
        Assertions.assertEquals(0, byProperty.compare(null, null));
        Assertions.assertTrue(byProperty.compare(row, null) < 0);
    }

    /**
     * Sorting accounts for hidden columns and restores requested index.
     */
    @Test
    void sortingAccountsForHiddenColumnsAndRestoresRequestedIndex() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        final HeaderCell header = new HeaderCell();
        header.setComparator(new DefaultComparator());
        model.addColumnHeader(header);
        model.getColumnVisibilities().addAll(List.of(false, true));
        for (final int value : new int[] { 2, 1 }) {
            final Row row = new Row(value, value);
            row.addCell(new Cell(value));
            model.addRow(row);
        }
        model.setSortedColumnNumber(1);
        model.setSortOrderAscending(true);
        Assertions.assertNull(model.getSortedColumnHeader());
        model.sortFullList();
        Assertions.assertEquals(1, model.getRowListFull().get(0).getObject());
        Assertions.assertEquals(1, model.getSortedColumnNumber());
        model.setSortedColumnNumber(5);
        model.sortFullList();
        Assertions.assertEquals(5, model.getSortedColumnNumber());
    }

    /**
     * Numeric comparator treats missing first value as zero.
     */
    @Test
    void numericComparatorTreatsMissingFirstValueAsZero() {
        final NumberComparator comparator = new NumberComparator();
        Assertions.assertEquals(0, comparator.compare(null, null));
        Assertions.assertTrue(comparator.compare(null, 1) < 0);
        Assertions.assertEquals(0, comparator.compare(2, 2.0));
    }

    /**
     * Numeric strings use application number converter.
     */
    @Test
    void numericStringsUseApplicationNumberConverter() {
        // BeanUtils stores converters per context loader. Keep these registrations local to the test.
        final Thread thread = Thread.currentThread();
        final ClassLoader original = thread.getContextClassLoader();
        try {
            thread.setContextClassLoader(new ClassLoader(original) {
            });
            ConvertUtils.register(new Converter<Number>() {
                @Override
                public <R> R convert(final Class<R> type, final Object value) {
                    return type.cast(Double.valueOf(value.toString()));
                }
            }, Number.class);
            final NumberComparator comparator = new NumberComparator();
            Assertions.assertTrue(comparator.compare("10", "2") > 0);
            Assertions.assertEquals(0, comparator.compare("2.5", 2.5));
        } finally {
            thread.setContextClassLoader(original);
        }
    }

    /**
     * Old decorator without row styling still renders row.
     */
    @Test
    void oldDecoratorWithoutRowStylingStillRendersRow() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        model.setTableDecorator(new TableDecorator() {
            @Override
            public String addRowClass() {
                throw new NoSuchMethodError("addRowClass");
            }
        });
        final Row row = new Row("item", 0);
        model.addRow(row);
        Assertions.assertTrue(row.getOpenTag().stripLeading().startsWith("<tr"));
    }
}
