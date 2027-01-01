/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.util;

import jakarta.servlet.jsp.PageContext;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;

import org.apache.commons.beanutils2.NestedNullException;
import org.displaytag.Messages;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockPageContext;

/**
 * The Class RequestFallbackTest.
 */
class RequestFallbackTest {

    /**
     * Instantiates a new request fallback test.
     */
    RequestFallbackTest() {
    }

    /**
     * Missing messages retain the key.
     */
    @Test
    void missingMessagesRetainTheKey() {
        Assertions.assertEquals("!unknown.key!", Messages.getString("unknown.key"));
        Assertions.assertEquals("!unknown.key!", Messages.getString("unknown.key", "value"));
    }

    /**
     * Invalid numeric parameters and indexes are treated as absent.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void invalidNumericParametersAndIndexesAreTreatedAsAbsent() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final DefaultRequestHelper helper = new DefaultRequestHelper(request, new MockHttpServletResponse());
        request.setParameter("page", "NaN");
        Assertions.assertNull(helper.getIntParameter("page"));
        final MockPageContext page = new MockPageContext();
        page.setAttribute("item", Map.of("price", 4));
        Assertions.assertEquals(4, LookupUtil.getBeanValue(page, "item.price", PageContext.PAGE_SCOPE));
        final Map<String, Object> nested = new java.util.HashMap<>() {
            @Override
            public Object get(final Object key) {
                throw new NestedNullException("Missing parent");
            }
        };
        Assertions.assertNull(LookupUtil.getBeanProperty(nested, "child.name"));
        Assertions.assertNull(LookupUtil.getBeanProperty(List.of(1), "[notANumber]"));
    }

    /**
     * Context loader can supply application only classes.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void contextLoaderCanSupplyApplicationOnlyClasses() throws Exception {
        final Thread thread = Thread.currentThread();
        final ClassLoader original = thread.getContextClassLoader();
        final ClassLoader application = new ClassLoader(original) {
        };
        final Object proxy = Proxy.newProxyInstance(application, new Class<?>[] { Runnable.class },
                (obj, method, args) -> null);
        try {
            thread.setContextClassLoader(application);
            Assertions.assertSame(proxy.getClass(), ReflectHelper.classForName(proxy.getClass().getName()));
        } finally {
            thread.setContextClassLoader(original);
        }
    }
}
