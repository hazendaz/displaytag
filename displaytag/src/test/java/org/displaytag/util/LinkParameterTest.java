/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.util;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class LinkParameterTest.
 */
class LinkParameterTest {

    /**
     * Instantiates a new link parameter test.
     */
    LinkParameterTest() {
    }

    /**
     * Ignores empty query segments and empty parameter maps.
     */
    @Test
    void ignoresEmptyQuerySegmentsAndEmptyParameterMaps() {
        final DefaultHref href = new DefaultHref("/items?");
        Assertions.assertEquals("/items", href.toString());
        href.setFullUrl("/items?a=1&&b=2");
        href.addParameterMap(null);
        Assertions.assertEquals(2, href.getParameterMap().size());
        Assertions.assertNotEquals(href, "/items");
        final DefaultHref plain = new DefaultHref("/items");
        Assertions.assertEquals(plain.hashCode(), new DefaultHref("/items").hashCode());
    }

    /**
     * Post parameters allow empty values.
     */
    @Test
    void postParametersAllowEmptyValues() {
        final DefaultHref parent = new DefaultHref("/items") {
            @Override
            public Map<String, String[]> getParameterMap() {
                final Map<String, String[]> parameters = super.getParameterMap();
                parameters.put("query", null);
                return parameters;
            }
        };
        final PostHref href = new PostHref(parent, "search");
        Assertions.assertTrue(href.toString().contains("v:''"), href.toString());
    }

    /**
     * Blank css tokens are ignored.
     */
    @Test
    void blankCssTokensAreIgnored() {
        final MultipleHtmlAttribute attributes = new MultipleHtmlAttribute(null);
        attributes.addAttributeValue("");
        Assertions.assertTrue(attributes.isEmpty());
        attributes.addAttributeValue("active");
        attributes.addAttributeValue("active");
        Assertions.assertEquals("active", attributes.toString());
        final MultipleHtmlAttribute copy = (MultipleHtmlAttribute) attributes.clone();
        Assertions.assertNotSame(attributes, copy);
        Assertions.assertEquals("active", copy.toString());
        Assertions.assertNull(HtmlTagUtil.abbreviateHtmlString(null, 10, false));
    }
}
