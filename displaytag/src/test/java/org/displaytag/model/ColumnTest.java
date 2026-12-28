/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.model;

import org.displaytag.util.HtmlAttributeMap;
import org.displaytag.util.TagConstants;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link Column}.
 */
class ColumnTest {

    /**
     * Instantiates a new column test.
     */
    ColumnTest() {
    }

    /**
     * Row attributes can be the only attributes on a cell.
     */
    @Test
    void testRowAttributesWithoutColumnAttributes() {
        final HtmlAttributeMap attributes = new HtmlAttributeMap();
        attributes.put(TagConstants.ATTRIBUTE_CLASS, "highlight");
        final Cell cell = new Cell("value");
        cell.setPerRowAttributes(attributes);

        final Column column = new Column(new HeaderCell(), cell, new Row("row", 0));
        Assertions.assertEquals("\n<td class=\"highlight\">", column.getOpenTag());
    }

    /**
     * Abbreviating a value adds a title only to the affected cell.
     *
     * @throws Exception
     *             if the cell cannot be initialized
     */
    @Test
    void testAbbreviationWithoutColumnAttributes() throws Exception {
        final HeaderCell header = new HeaderCell();
        header.setMaxLength(5);
        final Column column = new Column(header, new Cell("longer value"), new Row("first", 0));
        column.initialize();

        Assertions.assertEquals("longe...", column.getChoppedAndLinkedValue());
        Assertions.assertEquals("\n<td title=\"longer value\">", column.getOpenTag());
        final Column next = new Column(header, Cell.EMPTY_CELL, new Row("second", 1));
        Assertions.assertEquals("\n<td>", next.getOpenTag());
    }

    /**
     * Row overrides must leave the shared column attributes unchanged.
     */
    @Test
    void testRowOverridesColumnClass() {
        final HeaderCell header = new HeaderCell();
        final HtmlAttributeMap defaults = new HtmlAttributeMap();
        defaults.put(TagConstants.ATTRIBUTE_CLASS, "default");
        header.setHtmlAttributes(defaults);
        final HtmlAttributeMap overrides = new HtmlAttributeMap();
        overrides.put(TagConstants.ATTRIBUTE_CLASS, "highlight");
        final Cell cell = new Cell("value");
        cell.setPerRowAttributes(overrides);

        final Column column = new Column(header, cell, new Row("first", 0));
        Assertions.assertEquals("\n<td class=\"highlight\">", column.getOpenTag());
        final Column next = new Column(header, Cell.EMPTY_CELL, new Row("second", 1));
        Assertions.assertEquals("\n<td class=\"default\">", next.getOpenTag());
    }
}
