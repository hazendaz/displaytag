/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.filter;

import jakarta.servlet.WriteListener;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.displaytag.tags.TableTag;
import org.displaytag.tags.TableTagParameters;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterConfig;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.mvc.Controller;

/**
 * The Class ExportResponseTest.
 */
class ExportResponseTest {

    /**
     * Instantiates a new export response test.
     */
    ExportResponseTest() {
    }

    /**
     * Cache headers are suppressed for all header methods.
     */
    @Test
    void cacheHeadersAreSuppressedForAllHeaderMethods() {
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final BufferedResponseWrapper13Impl wrapper = new BufferedResponseWrapper13Impl(response);
        for (final String name : new String[] { "Expires", "X-Date" }) {
            wrapper.setDateHeader(name, 1000);
            wrapper.addDateHeader(name, 2000);
        }
        for (final String name : new String[] { "Pragma", "X-Count" }) {
            wrapper.setIntHeader(name, 1);
            wrapper.addIntHeader(name, 2);
        }
        wrapper.setHeader("CACHE-Control", "public");
        wrapper.addHeader("cache-control", "private");
        wrapper.setHeader("X-Test", "a");
        wrapper.addHeader("X-Test", "b");
        Assertions.assertEquals(2, response.getHeaders("X-Date").size());
        Assertions.assertEquals(2, response.getHeaders("X-Count").size());
        Assertions.assertEquals(2, response.getHeaders("X-Test").size());
        for (final String name : BufferedResponseWrapper.FILTERED_HEADERS) {
            Assertions.assertFalse(response.containsHeader(name));
        }
    }

    /**
     * Only first output after export header reaches client.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void onlyFirstOutputAfterExportHeaderReachesClient() throws Exception {
        for (final boolean binary : new boolean[] { true, false }) {
            final MockHttpServletResponse response = new MockHttpServletResponse();
            final BufferedResponseWrapper13Impl wrapper = new BufferedResponseWrapper13Impl(response);
            wrapper.setContentType(null);
            wrapper.setCharacterEncoding((String) null);
            wrapper.getWriter().write("before");
            wrapper.getOutputStream().write(1);
            wrapper.flushBuffer();
            wrapper.addHeader(TableTagParameters.PARAMETER_EXPORTING, "1");
            if (binary) {
                wrapper.getOutputStream().write(65);
                wrapper.getOutputStream().write(66);
            } else {
                wrapper.getWriter().write("A");
                wrapper.getWriter().write("B");
            }
            ExportDelegate.writeExport(response, new MockHttpServletRequest(), wrapper);
            Assertions.assertEquals("A", response.getContentAsString());
        }
    }

    /**
     * Filter honors buffer configuration and passes through normal requests.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    @org.junit.jupiter.api.extension.ExtendWith(org.displaytag.test.DebugLogging.class)
    void filterHonorsBufferConfigurationAndPassesThroughNormalRequests() throws Exception {
        for (final String setting : new String[] { "TRUE", "false" }) {
            final ResponseOverrideFilter filter = new ResponseOverrideFilter();
            final MockFilterConfig config = new MockFilterConfig();
            config.addInitParameter("buffer", setting);
            filter.init(config);
            final MockHttpServletRequest request = new MockHttpServletRequest();
            final MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> Assertions.assertSame(response, res));
            request.setParameter(TableTagParameters.PARAMETER_EXPORTING, "1");
            filter.doFilter(request, response, (req, res) -> {
                final Map<?, ?> bean = (Map<?, ?>) req.getAttribute(TableTag.FILTER_CONTENT_OVERRIDE_BODY);
                Assertions.assertEquals(Boolean.parseBoolean(setting),
                        bean.containsKey(TableTagParameters.BEAN_BUFFER));
                res.setContentType("text/plain");
                res.getWriter().write("fallback");
            });
            Assertions.assertEquals("fallback", response.getContentAsString());
            filter.destroy();
        }
    }

    /**
     * Export without file name preserves explicit charset.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void exportWithoutFileNamePreservesExplicitCharset() throws Exception {
        for (final boolean committed : new boolean[] { true, false }) {
            final MockHttpServletResponse response = new MockHttpServletResponse();
            response.setCommitted(committed);
            final MockHttpServletRequest request = new MockHttpServletRequest();
            final BufferedResponseWrapper13Impl wrapper = new BufferedResponseWrapper13Impl(response);
            wrapper.setContentType("text/html");
            if (!committed) {
                wrapper.setCharacterEncoding("UTF-8");
            }
            request.setAttribute(TableTag.FILTER_CONTENT_OVERRIDE_BODY, Map.of(TableTagParameters.BEAN_BODY, "abc",
                    TableTagParameters.BEAN_CONTENTTYPE, "text/csv; charset=UTF-8"));
            ExportDelegate.writeExport(response, request, wrapper);
            Assertions.assertEquals("abc", response.getContentAsString());
            Assertions.assertFalse(response.containsHeader("Content-Disposition"));
        }
    }

    /**
     * Download uses wrapper charset for byte length and attachment name.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void downloadUsesWrapperCharsetForByteLengthAndAttachmentName() throws Exception {
        for (final String type : new String[] { null, "text/html; charset=UTF-8" }) {
            final MockHttpServletResponse response = new MockHttpServletResponse();
            final MockHttpServletRequest request = new MockHttpServletRequest();
            final BufferedResponseWrapper13Impl wrapper = new BufferedResponseWrapper13Impl(response) {
                @Override
                public String getContentType() {
                    return type;
                }
            };
            wrapper.setCharacterEncoding("ISO-8859-1");
            request.setAttribute(TableTag.FILTER_CONTENT_OVERRIDE_BODY, Map.of(TableTagParameters.BEAN_BODY, "café",
                    TableTagParameters.BEAN_CONTENTTYPE, "text/csv", TableTagParameters.BEAN_FILENAME, "items.csv"));
            ExportDelegate.writeExport(response, request, wrapper);
            Assertions.assertEquals("attachment; filename=\"items.csv\"", response.getHeader("Content-Disposition"));
            Assertions.assertEquals("café", response.getContentAsString());
            Assertions.assertEquals(type == null ? 4 : "café".getBytes(StandardCharsets.UTF_8).length,
                    response.getContentLength());
        }
    }

    /**
     * Buffered stream remains synchronous and resettable.
     */
    @Test
    void bufferedStreamRemainsSynchronousAndResettable() {
        final SimpleServletOutputStream stream = new SimpleServletOutputStream();
        stream.setWriteListener(new WriteListener() {
            @Override
            public void onWritePossible() {
                Assertions.fail("Unexpected asynchronous write");
            }

            @Override
            public void onError(final Throwable cause) {
                Assertions.fail(cause);
            }
        });
        Assertions.assertFalse(stream.isReady());
        stream.write('A');
        Assertions.assertEquals("A", stream.toString());
        stream.reset();
        Assertions.assertEquals("", stream.toString());
    }

    /**
     * Spring interceptor returns buffered attachment instead of page.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void springInterceptorReturnsBufferedAttachmentInsteadOfPage() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();
        request.setParameter(TableTagParameters.PARAMETER_EXPORTING, "1");
        final Controller handler = (req, res) -> {
            res.setContentType("text/html");
            res.getWriter().write("Page");
            req.setAttribute(TableTag.FILTER_CONTENT_OVERRIDE_BODY, Map.of(TableTagParameters.BEAN_BODY, "Export",
                    TableTagParameters.BEAN_FILENAME, "list.csv", TableTagParameters.BEAN_CONTENTTYPE, "text/csv"));
            return null;
        };
        Assertions.assertFalse(new DisplayTagSpringInterceptor().preHandle(request, response, handler));
        Assertions.assertEquals("Export", response.getContentAsString());
        Assertions.assertEquals("attachment; filename=\"list.csv\"", response.getHeader("Content-Disposition"));
    }
}
