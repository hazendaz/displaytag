/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.tags;

import jakarta.servlet.jsp.JspTagException;
import jakarta.servlet.jsp.tagext.Tag;

import java.util.Arrays;
import java.util.List;

import org.displaytag.pagination.SimplePaginatedList;
import org.displaytag.properties.SortOrderEnum;
import org.displaytag.test.KnownValue;
import org.displaytag.util.ParamEncoder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockPageContext;

/**
 * The Class TableRenderingTest.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.displaytag.test.DebugLogging.class)
class TableRenderingTest {

    /**
     * Instantiates a new table rendering test.
     */
    TableRenderingTest() {
    }

    /**
     * Table.
     *
     * @param page
     *            the page
     *
     * @return the table tag
     */
    private TableTag table(final MockPageContext page) {
        final TableTag table = new TableTag();
        table.setPageContext(page);
        table.setUid("data");
        table.setOffset(0);
        return table;
    }

    /**
     * Partial list requires integer size.
     */
    @Test
    void partialListRequiresIntegerSize() {
        for (final Object size : new Object[] { null, 2L }) {
            final TableTag table = table(new MockPageContext());
            table.setList(List.of(new KnownValue()));
            table.setPartialList(true);
            table.setSize(size);
            Assertions.assertThrows(JspTagException.class, table::doStartTag);
        }
    }

    /**
     * Partial list can resolve size and list from scope.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void partialListCanResolveSizeAndListFromScope() throws Exception {
        final MockPageContext page = new MockPageContext();
        page.getRequest().setAttribute("rows", List.of(new KnownValue()));
        page.getRequest().setAttribute("count", 10);
        final TableTag table = table(page);
        table.setNameString("rows");
        table.setSizeObjectName("count");
        table.setPagesize(1);
        table.setPartialList(true);
        table.setSort("external");
        table.doStartTag();
        Assertions.assertInstanceOf(KnownValue.class, page.getAttribute("data"));
        table.doEndTag();
        Assertions.assertTrue(page.getContentAsString().contains("ant"));
    }

    /**
     * Null row removes previous row from scope.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void nullRowRemovesPreviousRowFromScope() throws Exception {
        final MockPageContext page = new MockPageContext();
        final TableTag table = table(page);
        table.setItems(Arrays.asList(new KnownValue(), null));
        table.doStartTag();
        Assertions.assertNotNull(page.getAttribute("data"));
        table.doAfterBody();
        Assertions.assertNull(page.getAttribute("data"));
    }

    /**
     * External sorting handles explicit properties and optional search id.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void externalSortingHandlesExplicitPropertiesAndOptionalSearchId() throws Exception {
        for (final String criterion : new String[] { "number", null }) {
            final MockPageContext page = new MockPageContext();
            final TableTag table = table(page);
            table.setItems(new SimplePaginatedList(2, 1) {
                @Override
                public String getSortCriterion() {
                    return criterion;
                }

                @Override
                public SortOrderEnum getSortDirection() {
                    return SortOrderEnum.ASCENDING;
                }

                @Override
                public String getSearchId() {
                    return null;
                }
            });
            table.setForm("search");
            table.doStartTag();
            table.setProperty("pagination.sort.skippagenumber", "false");
            table.setProperty("legacy.form.submit", "true");
            do {
                for (final String property : new String[] { "number", "other", null }) {
                    final ColumnTag column = new ColumnTag();
                    column.setParent(table);
                    column.setPageContext(page);
                    column.setProperty("number");
                    column.setSortable(property != null);
                    column.setSortProperty(property);
                    column.doStartTag();
                    column.doEndTag();
                }
            } while (table.doAfterBody() != Tag.SKIP_BODY);
            table.doEndTag();
            final String html = page.getContentAsString();
            Assertions.assertTrue(html.contains("number"), html);
            Assertions.assertFalse(html.contains("searchId="), html);
        }
    }

    /**
     * Column links use scoped parameters and per row styles.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void columnLinksUseScopedParametersAndPerRowStyles() throws Exception {
        final MockPageContext page = new MockPageContext();
        final MockHttpServletRequest request = (MockHttpServletRequest) page.getRequest();
        request.setContextPath("/app");
        request.setRequestURI("/app/report");
        request.setParameter(new ParamEncoder("data").encodeParameterName(TableTagParameters.PARAMETER_SORT), "0");
        page.getRequest().setAttribute("owner", new KnownValue());
        final TableTag table = table(page);
        table.setRequestURI("/app/report");
        table.setRequestURIcontext(true);
        table.setList(List.of(new KnownValue()));
        table.setVarTotals("totals");
        table.doStartTag();
        for (final String property : new String[] { "ant", "two" }) {
            final ColumnTag column = new ColumnTag();
            column.setPageContext(page);
            column.setParent(table);
            column.setProperty(property);
            column.setStyle("color: red");
            if ("ant".equals(property)) {
                column.setHref("/detail");
                column.setParamId("key");
                column.setParamName("owner");
                column.setParamProperty("bee");
                column.setMaxWords(2);
                column.setAutolink(true);
            } else {
                column.setTotal(true);
            }
            column.doStartTag();
            column.doEndTag();
        }
        final TableFooterTag footer = new TableFooterTag();
        footer.setParent(table);
        footer.setPageContext(page);
        footer.doStartTag();
        footer.doEndTag();
        table.doAfterBody();
        table.doEndTag();
        final String html = page.getContentAsString();
        Assertions.assertTrue(html.contains("key=bee"), html);
        Assertions.assertTrue(html.contains("color: red"), html);
        Assertions.assertNotNull(page.getAttribute("totals"));
    }
}
