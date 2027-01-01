/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.render;

import jakarta.servlet.jsp.JspWriter;

import java.io.IOException;
import java.io.StringWriter;
import java.util.Map;

import org.displaytag.exception.WrappedRuntimeException;
import org.displaytag.model.Row;
import org.displaytag.model.TableModel;
import org.displaytag.pagination.PaginatedListSmartListHelper;
import org.displaytag.pagination.SimplePaginatedList;
import org.displaytag.properties.TableProperties;
import org.displaytag.util.DefaultHref;
import org.displaytag.util.HtmlAttributeMap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockJspWriter;

/**
 * The Class HtmlWriterTest.
 */
class HtmlWriterTest {

    /** The properties. */
    private final TableProperties properties = TableProperties.getInstance(null);
    /** The model. */
    private final TableModel model = new TableModel(properties, "UTF-8", null);
    /** The output. */
    private final StringWriter output = new StringWriter();

    /**
     * Instantiates a new html writer test.
     */
    HtmlWriterTest() {
    }

    /**
     * Writer.
     *
     * @param href
     *            the href
     * @param out
     *            the out
     *
     * @return the html table writer
     */
    private HtmlTableWriter writer(final DefaultHref href, final JspWriter out) {
        return new HtmlTableWriter(properties, href, true, out, null, null, null, 5, new HtmlAttributeMap(), "items");
    }

    /**
     * Banners are shown only on requested side of nonempty table.
     */
    @Test
    void bannersAreShownOnlyOnRequestedSideOfNonemptyTable() {
        model.setId("items");
        model.setRowListPage(model.getRowListFull());
        model.addRow(new Row("a", 0));
        properties.setProperty("export.csv", "true");
        properties.setProperty("export.banner.placement", "top");
        final HtmlTableWriter writer = writer(new DefaultHref("/items"), new MockJspWriter(output));
        writer.writeTopBanner(model);
        Assertions.assertTrue(output.toString().contains("exportlinks"), output.toString());
        output.getBuffer().setLength(0);
        writer.writeBottomBanner(model);
        Assertions.assertFalse(output.toString().contains("exportlinks"));
    }

    /**
     * Form preserves repeated and missing parameters.
     */
    @Test
    void formPreservesRepeatedAndMissingParameters() {
        final DefaultHref href = new DefaultHref("/items?key=a&key=b") {
            @Override
            public Map<String, String[]> getParameterMap() {
                final Map<String, String[]> params = super.getParameterMap();
                params.put("missing", null);
                params.put(null, new String[] { "unnamed" });
                return params;
            }
        };
        properties.setProperty("export.banner.placement", "bottom");
        model.setId("items");
        model.setForm("search");
        final HtmlTableWriter writer = writer(href, new MockJspWriter(output));
        writer.writeTopBanner(model);
        final String html = output.toString();
        Assertions.assertTrue(html.contains("name=\"key\" value=\"a\""), html);
        Assertions.assertTrue(html.contains("name=\"key\" value=\"b\""), html);
        Assertions.assertTrue(html.contains("name=\"missing\""), html);
        Assertions.assertTrue(html.contains("name=\"\" value=\"unnamed\""), html);
    }

    /**
     * Pagination preserves explicit search id.
     */
    @Test
    void paginationPreservesExplicitSearchId() {
        final SimplePaginatedList list = new SimplePaginatedList(2, 1);
        final DefaultHref href = new DefaultHref("/items?searchId=existing");
        final HtmlTableWriter writer = new HtmlTableWriter(properties, href, false, new MockJspWriter(output), null,
                list, new PaginatedListSmartListHelper(list, properties), 2, new HtmlAttributeMap(), "items");
        writer.writeSearchResultAndNavigation(model);
        Assertions.assertTrue(output.toString().contains("searchId=existing"), output.toString());
    }

    /**
     * Null output is ignored and writer errors retain cause.
     */
    @Test
    void nullOutputIsIgnoredAndWriterErrorsRetainCause() {
        final IOException failure = new IOException("writer closed");
        final JspWriter closed = new MockJspWriter(output) {
            @Override
            public void write(final String value) throws IOException {
                throw failure;
            }
        };
        final HtmlTableWriter writer = writer(new DefaultHref("/"), closed);
        writer.write((String) null);
        writer.write((Object) null);
        Assertions.assertSame(failure,
                Assertions.assertThrows(WrappedRuntimeException.class, () -> writer.write("text")).getCause());
        Assertions.assertSame(failure,
                Assertions.assertThrows(WrappedRuntimeException.class, () -> writer.write(42)).getCause());
    }
}
