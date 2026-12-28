/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.tags;

import jakarta.servlet.jsp.JspException;

import java.util.List;

import org.displaytag.model.HeaderCell;
import org.displaytag.model.TableModel;
import org.displaytag.test.NumberedItem;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockPageContext;

/**
 * The Class TableTagTest.
 */
class TableTagTest {

    /**
     * Instantiates a new table tag test.
     */
    TableTagTest() {
    }

    /**
     * External sort preserves row order when full list sorting is enabled.
     *
     * @throws JspException
     *             the jsp exception
     */
    @Test
    void externalSortPreservesRowOrderWhenFullListSortingIsEnabled() throws JspException {
        final NumberedItem first = new NumberedItem(2);
        final NumberedItem second = new NumberedItem(1);
        final TableTag tag = new TableTag();
        tag.setPageContext(new MockPageContext());
        tag.setItems(List.of(first, second));
        tag.setSort("external");
        tag.setDefaultsort(1);
        tag.doStartTag();

        final TableModel model = tag.getTableModel();
        // Simulate sort.amount=list without changing the application-wide properties.
        model.setSortFullTable(true);
        final HeaderCell column = new HeaderCell();
        column.setBeanPropertyName("number");
        column.setComparator(tag.getProperties().getDefaultComparator());
        tag.addColumn(column);
        tag.doEndTag();

        Assertions.assertSame(first, model.getRowListPage().get(0).getObject());
        Assertions.assertSame(second, model.getRowListPage().get(1).getObject());
    }
}
