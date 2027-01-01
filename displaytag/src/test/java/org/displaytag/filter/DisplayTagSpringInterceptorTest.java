/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.filter;

import java.util.Map;

import org.displaytag.tags.TableTag;
import org.displaytag.tags.TableTagParameters;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.mvc.Controller;

/**
 * The Class DisplayTagSpringInterceptorTest.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.displaytag.test.DebugLogging.class)
class DisplayTagSpringInterceptorTest {

    /**
     * Instantiates a new display tag spring interceptor test.
     */
    DisplayTagSpringInterceptorTest() {
    }

    /**
     * Test no export parameter passes through and lifecycle methods are no ops.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testNoExportParameterPassesThroughAndLifecycleMethodsAreNoOps() throws Exception {
        final DisplayTagSpringInterceptor interceptor = new DisplayTagSpringInterceptor();
        interceptor.setBuffer(false);

        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();

        Assertions.assertTrue(interceptor.preHandle(request, response, new Object()));
        interceptor.postHandle(request, response, new Object(), null);
        interceptor.afterCompletion(request, response, new Object(), null);
    }

    /**
     * Export writes controller response and stops dispatch.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void exportWritesControllerResponseAndStopsDispatch() throws Exception {
        for (final boolean buffer : new boolean[] { true, false }) {
            final DisplayTagSpringInterceptor interceptor = new DisplayTagSpringInterceptor();
            interceptor.setBuffer(buffer);
            final MockHttpServletRequest request = new MockHttpServletRequest();
            request.setParameter(TableTagParameters.PARAMETER_EXPORTING, "1");
            final MockHttpServletResponse response = new MockHttpServletResponse();
            final Controller handler = (req, res) -> {
                final Map<?, ?> attributes = (Map<?, ?>) req.getAttribute(TableTag.FILTER_CONTENT_OVERRIDE_BODY);
                Assertions.assertEquals(buffer, attributes.containsKey(TableTagParameters.BEAN_BUFFER));
                res.setContentType("text/plain");
                res.getWriter().write("No data");
                return null;
            };
            Assertions.assertFalse(interceptor.preHandle(request, response, handler));
            Assertions.assertEquals("No data", response.getContentAsString());
        }
    }
}
