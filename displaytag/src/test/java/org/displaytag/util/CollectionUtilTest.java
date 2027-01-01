/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.util;

import java.util.List;

import org.displaytag.model.Row;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link CollectionUtil}.
 */
class CollectionUtilTest {

    /**
     * Instantiates a new collection util test.
     */
    CollectionUtilTest() {
    }

    /**
     * Test get list from list input with explicit size.
     */
    @Test
    void testGetListFromListInputWithExplicitSize() {
        final List<Row> rows = List.of(new Row("r0", 0), new Row("r1", 1), new Row("r2", 2), new Row("r3", 3));

        final List<Row> cropped = CollectionUtil.getListFromObject(rows, 1, 2);

        Assertions.assertEquals(2, cropped.size());
        Assertions.assertSame(rows.get(1), cropped.get(0));
        Assertions.assertSame(rows.get(2), cropped.get(1));
    }

    /**
     * Test get list from list input with zero limit returns remaining items.
     */
    @Test
    void testGetListFromListInputWithZeroLimitReturnsRemainingItems() {
        final List<Row> rows = List.of(new Row("r0", 0), new Row("r1", 1), new Row("r2", 2), new Row("r3", 3));

        final List<Row> cropped = CollectionUtil.getListFromObject(rows, 2, 0);

        Assertions.assertEquals(2, cropped.size());
        Assertions.assertSame(rows.get(2), cropped.get(0));
        Assertions.assertSame(rows.get(3), cropped.get(1));
    }

    /**
     * Test get list from list input with start beyond size returns empty.
     */
    @Test
    void testGetListFromListInputWithStartBeyondSizeReturnsEmpty() {
        final List<Row> rows = List.of(new Row("r0", 0), new Row("r1", 1));

        final List<Row> cropped = CollectionUtil.getListFromObject(rows, 5, 2);

        Assertions.assertTrue(cropped.isEmpty());
    }

    /**
     * Test get list from array input uses iterator path.
     */
    @Test
    void testGetListFromArrayInputUsesIteratorPath() {
        final Row[] rows = new Row[] { new Row("r0", 0), new Row("r1", 1), new Row("r2", 2), new Row("r3", 3) };

        final List<Row> cropped = CollectionUtil.getListFromObject(rows, 1, 2);

        Assertions.assertEquals(2, cropped.size());
        Assertions.assertSame(rows[1], cropped.get(0));
        Assertions.assertSame(rows[2], cropped.get(1));
    }

    /**
     * Zero limit consumes all remaining iterator rows.
     */
    @Test
    void zeroLimitConsumesAllRemainingIteratorRows() {
        final List<Row> rows = List.of(new Row("first", 0), new Row("second", 1), new Row("third", 2));
        Assertions.assertEquals(rows.subList(1, 3), CollectionUtil.getListFromObject(rows.iterator(), 1, 0));
    }
}
