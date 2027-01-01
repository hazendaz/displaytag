/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.tags;

import jakarta.servlet.jsp.JspTagException;
import jakarta.servlet.jsp.JspWriter;
import jakarta.servlet.jsp.tagext.Tag;

import java.io.IOException;
import java.io.StringWriter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.displaytag.exception.ExportException;
import org.displaytag.exception.WrappedRuntimeException;
import org.displaytag.export.CsvView;
import org.displaytag.export.ExportView;
import org.displaytag.model.Cell;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.TableModel;
import org.displaytag.pagination.SimplePaginatedList;
import org.displaytag.properties.MediaTypeEnum;
import org.displaytag.properties.SortOrderEnum;
import org.displaytag.test.KnownValue;
import org.displaytag.util.DefaultRequestHelper;
import org.displaytag.util.ParamEncoder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockJspWriter;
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
        Assertions.assertEquals("rows", table.getName());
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
        footer.setShowAsLastRow(true);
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

    /**
     * External sort accepts indices and explicit names only.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void externalSortAcceptsIndicesAndExplicitNamesOnly() throws Exception {
        final ParamEncoder encoder = new ParamEncoder("data");
        for (final String sort : List.of("2", "ant", "bad")) {
            final MockPageContext page = new MockPageContext();
            final MockHttpServletRequest request = (MockHttpServletRequest) page.getRequest();
            request.setParameter(encoder.encodeParameterName(TableTagParameters.PARAMETER_SORT), sort);
            if ("ant".equals(sort)) {
                request.setParameter(encoder.encodeParameterName(TableTagParameters.PARAMETER_SORTUSINGNAME), "1");
            }
            final TableTag table = table(page);
            table.setSort("external");
            table.setName(List.of(new KnownValue()));
            table.doStartTag();
            final HeaderCell header = new HeaderCell();
            header.setSortName("ant");
            table.addColumn(header);
            Assertions.assertEquals("ant".equals(sort), header.isAlreadySorted());
            Assertions.assertEquals("2".equals(sort) ? 2 : -1, table.getTableModel().getSortedColumnNumber());
        }
    }

    /**
     * Clear status removes saved page and keeps encoded parameters.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void clearStatusRemovesSavedPageAndKeepsEncodedParameters() throws Exception {
        final String key = new ParamEncoder("data").encodeParameterName(TableTagParameters.PARAMETER_PAGE);
        for (final boolean session : new boolean[] { true, false }) {
            final MockPageContext page = new MockPageContext();
            final MockHttpServletRequest request = (MockHttpServletRequest) page.getRequest();
            request.setSession(null);
            request.setContextPath("/app");
            request.setRequestURI("/app/list");
            request.setParameter("private", "hidden");
            request.setParameter(new ParamEncoder("data").encodeParameterName("custom"), "saved");
            if (session) {
                request.getSession().setAttribute(key, 3);
            }
            final TableTag table = table(page);
            table.setRequestURI("list");
            table.setKeepStatus(true);
            table.setClearStatus(true);
            table.setExcludedParams("*");
            table.setItems(List.of(new KnownValue()));
            table.doStartTag();
            Assertions.assertNull(request.getSession().getAttribute(key));
            Assertions.assertFalse(table.getBaseHref().toString().contains("hidden"));
            Assertions.assertTrue(table.getBaseHref().toString().contains("saved"));
        }
    }

    /**
     * Empty exportable table has no links or default class when disabled.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void emptyExportableTableHasNoLinksOrDefaultClassWhenDisabled() throws Exception {
        final MockPageContext page = new MockPageContext();
        final TableTag table = table(page);
        table.setItems(List.of());
        table.setExport(true);
        table.doStartTag();
        table.setProperty("css.table", "");
        table.setProperty("export.banner.placement", "both");
        table.setProperty("basic.empty.showtable", "true");
        table.setProperty("totaler", "");
        final TableModel model = table.getTableModel();
        Assertions.assertTrue(table.getTotals().isEmpty());
        table.doEndTag();
        final String html = page.getContentAsString();
        Assertions.assertFalse(html.contains("class=\"table\""), html);
        Assertions.assertFalse(html.contains("exportlinks"), html);
        Assertions.assertNull(model.getTotaler());
    }

    /**
     * Partial list retains full sort mode.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void partialListRetainsFullSortMode() throws Exception {
        final TableTag table = table(new MockPageContext());
        table.setPartialList(true);
        table.setSort("list");
        table.setSize(9);
        table.setItems(List.of(new KnownValue()));
        table.doStartTag();
        Assertions.assertTrue(table.getTableModel().isSortFullTable());
    }

    /**
     * Row links skip missing values and use column text by default.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void rowLinksSkipMissingValuesAndUseColumnTextByDefault() throws Exception {
        final MockPageContext page = new MockPageContext();
        final KnownValue bean = new KnownValue();
        bean.beeValue = null;
        page.getRequest().setAttribute("constant", "fixed");
        final TableTag table = table(page);
        table.setItems(List.of(bean));
        table.doStartTag();
        for (final String key : List.of("text", "missing", "fixed")) {
            final ColumnTag column = new ColumnTag();
            column.setParent(table);
            column.setPageContext(page);
            column.setClass("link");
            column.setProperty("ant");
            column.setHref("/details");
            column.setParamId(key);
            if ("missing".equals(key)) {
                column.setParamProperty("bee");
            } else if ("fixed".equals(key)) {
                column.setParamName("constant");
            }
            column.doStartTag();
            column.doEndTag();
        }
        page.removeAttribute(TableTag.PAGE_ATTRIBUTE_MEDIA);
        table.doAfterBody();
        table.doEndTag();
        final String html = page.getContentAsString();
        Assertions.assertTrue(html.contains("text=ant"), html);
        Assertions.assertTrue(html.contains("fixed=fixed"), html);
        Assertions.assertFalse(html.contains("missing="), html);
    }

    /**
     * Invalid export view fails with and without buffering.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void invalidExportViewFailsWithAndWithoutBuffering() throws Exception {
        final ExportView invalid = new ExportView() {
            @Override
            public void setParameters(final TableModel model, final boolean full, final boolean header,
                    final boolean decorated) {
            }

            @Override
            public String getMimeType() {
                return "text/plain";
            }
        };
        for (final boolean buffered : new boolean[] { true, false }) {
            final MockPageContext page = new MockPageContext();
            final TableTag table = table(page);
            table.setItems(List.of());
            table.doStartTag();
            final Map<String, Object> attributes = new HashMap<>();
            if (buffered) {
                attributes.put(TableTagParameters.BEAN_BUFFER, true);
            }
            page.getRequest().setAttribute(TableTag.FILTER_CONTENT_OVERRIDE_BODY, attributes);
            final JspTagException error = Assertions.assertThrows(JspTagException.class,
                    () -> table.writeExport(invalid));
            Assertions.assertTrue(error.getMessage().contains("TextExportView"));
        }
    }

    /**
     * Unbuffered filter streams csv to response.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void unbufferedFilterStreamsCsvToResponse() throws Exception {
        final MockPageContext page = new MockPageContext();
        final TableTag table = table(page);
        table.setItems(List.of(new KnownValue()));
        table.doStartTag();
        final HeaderCell header = new HeaderCell();
        header.setBeanPropertyName("ant");
        table.addColumn(header);
        table.doAfterBody();
        page.getRequest().setAttribute(TableTag.FILTER_CONTENT_OVERRIDE_BODY, new HashMap<>());
        final CsvView csv = new CsvView();
        csv.setParameters(table.getTableModel(), true, true, false);
        table.getTableModel().setMedia(MediaTypeEnum.CSV);
        table.writeExport(csv);
        Assertions.assertTrue(page.getContentAsString().contains("ant"));
    }

    /**
     * Unknown export format falls back to html and skips class metadata.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void unknownExportFormatFallsBackToHtmlAndSkipsClassMetadata() throws Exception {
        final MockPageContext page = new MockPageContext();
        final MockHttpServletRequest request = (MockHttpServletRequest) page.getRequest();
        request.setParameter(new ParamEncoder("data").encodeParameterName(TableTagParameters.PARAMETER_EXPORTTYPE),
                "-1");
        final TableTag table = table(page);
        table.setItems(List.of(Map.of("class", "internal", "label", "Visible")));
        table.doStartTag();
        Assertions.assertEquals(MediaTypeEnum.HTML, table.getTableModel().getMedia());
        table.doEndTag();
        final String html = page.getContentAsString();
        Assertions.assertTrue(html.contains("Visible"), html);
        Assertions.assertFalse(html.contains("internal"), html);
    }

    /**
     * Extra body cell does not change column definitions.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void extraBodyCellDoesNotChangeColumnDefinitions() throws Exception {
        final TableTag table = table(new MockPageContext());
        table.setItems(List.of("item"));
        table.doStartTag();
        final HeaderCell header = new HeaderCell();
        header.addHeaderClass("primary");
        header.addHeaderClass(" ");
        table.addColumn(header);
        table.addCell(new Cell("first"));
        table.addCell(new Cell("extra"));
        table.doAfterBody();
        Assertions.assertEquals(1, table.getTableModel().getNumberOfColumns());
        Assertions.assertEquals(2, table.getTableModel().getRowListFull().get(0).getCellList().size());
        Assertions.assertEquals("primary", header.getHeaderAttributes().get("class").toString());
    }

    /**
     * Export reports failure to clear jsp buffer.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void exportReportsFailureToClearJspBuffer() throws Exception {
        final MockPageContext page = new MockPageContext() {
            @Override
            public JspWriter getOut() {
                return new MockJspWriter(new StringWriter()) {
                    @Override
                    public void clearBuffer() throws IOException {
                        throw new IOException("Already flushed");
                    }
                };
            }
        };
        final TableTag table = table(page);
        table.setItems(List.of());
        table.doStartTag();
        Assertions.assertThrows(ExportException.class, () -> table.writeExport(new CsvView()));
    }

    /**
     * Export reports failure to write response.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void exportReportsFailureToWriteResponse() throws Exception {
        final IOException closed = new IOException("Closed");
        final MockPageContext page = new MockPageContext() {
            @Override
            public JspWriter getOut() {
                return new MockJspWriter(new StringWriter()) {
                    @Override
                    public void write(final String text) throws IOException {
                        throw closed;
                    }
                };
            }
        };
        final MockHttpServletRequest request = (MockHttpServletRequest) page.getRequest();
        request.setParameter(new ParamEncoder("data").encodeParameterName(TableTagParameters.PARAMETER_EXPORTTYPE),
                String.valueOf(MediaTypeEnum.CSV.getCode()));
        final TableTag table = table(page);
        table.setItems(List.of(new KnownValue()));
        table.doStartTag();
        final WrappedRuntimeException failure = Assertions.assertThrows(WrappedRuntimeException.class, table::doEndTag);
        Assertions.assertSame(closed, failure.getCause());
    }

    /**
     * The Class BrokenRow.
     */
    public static class BrokenRow {
        /**
         * Instantiates a new broken row.
         */
        public BrokenRow() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public String getValue() {
            throw new IllegalArgumentException("unavailable");
        }

        @Override
        public String toString() {
            return "Fallback row";
        }
    }

    /**
     * Failed automatic bean description renders row text.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void failedAutomaticBeanDescriptionRendersRowText() throws Exception {
        final MockPageContext page = new MockPageContext();
        final TableTag table = table(page);
        table.setItems(List.of(new BrokenRow()));
        table.doStartTag();
        table.doEndTag();
        Assertions.assertTrue(page.getContentAsString().contains("Fallback row"), page.getContentAsString());
    }

    /**
     * Export preserves explicit charset and handles unspecified response encoding.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void exportPreservesExplicitCharsetAndHandlesUnspecifiedResponseEncoding() throws Exception {
        for (final String encoding : new String[] { null, "ISO-8859-1" }) {
            final MockHttpServletResponse response = new MockHttpServletResponse() {
                @Override
                public String getCharacterEncoding() {
                    return encoding;
                }
            };
            final MockPageContext page = new MockPageContext(null, new MockHttpServletRequest(), response);
            final TableTag table = table(page);
            table.setItems(List.of());
            table.doStartTag();
            final CsvView csv = new CsvView() {
                @Override
                public String getMimeType() {
                    return "text/csv; charset=UTF-8";
                }
            };
            csv.setParameters(table.getTableModel(), true, false, false);
            table.writeExport(csv);
            Assertions.assertEquals("text/csv; charset=UTF-8", response.getContentType());
        }
    }

    /**
     * Href initialization before iteration preserves table parameters.
     */
    @Test
    void hrefInitializationBeforeIterationPreservesTableParameters() {
        final MockPageContext page = new MockPageContext();
        final TableTag table = table(page);
        final MockHttpServletRequest request = (MockHttpServletRequest) page.getRequest();
        request.setParameter("other", "ignored");
        final String key = new ParamEncoder("data").encodeParameterName("page");
        request.setParameter(key, "3");
        table.setExcludedParams("*");
        table.initHref(new DefaultRequestHelper(request, new MockHttpServletResponse()));
        Assertions.assertEquals(1, table.getBaseHref().getParameterMap().size());
        Assertions.assertArrayEquals(new String[] { "3" }, table.getBaseHref().getParameterMap().get(key));
    }

    /**
     * Length alone limits included rows without media attribute.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void lengthAloneLimitsIncludedRowsWithoutMediaAttribute() throws Exception {
        final MockPageContext page = new MockPageContext();
        final TableTag table = table(page);
        table.setItems(List.of(new KnownValue(), new KnownValue()));
        table.setLength(1);
        table.doStartTag();
        page.removeAttribute(TableTag.PAGE_ATTRIBUTE_MEDIA);
        final ColumnTag column = new ColumnTag();
        column.setPageContext(page);
        column.setParent(table);
        column.setProperty("ant");
        column.doStartTag();
        column.doEndTag();
        Assertions.assertTrue(table.isIncludedRow());
        table.doAfterBody();
        Assertions.assertFalse(table.isIncludedRow());
        Assertions.assertEquals(1, table.getTableModel().getNumberOfColumns());
    }
}
