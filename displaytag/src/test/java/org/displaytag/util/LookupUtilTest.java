/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.util;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.displaytag.exception.ObjectLookupException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockPageContext;

/**
 * Tests for {@link LookupUtil}.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.displaytag.test.DebugLogging.class)
class LookupUtilTest {

    /**
     * Instantiates a new lookup util test.
     */
    LookupUtilTest() {
    }

    /**
     * Test get bean value simple and nested.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testGetBeanValueSimpleAndNested() throws Exception {
        final MockPageContext pageContext = new MockPageContext();
        pageContext.setAttribute("simple", "value");
        pageContext.setAttribute("bean", new ParentBean(new ChildBean("nested")));

        Assertions.assertEquals("value", LookupUtil.getBeanValue(pageContext, "simple", MockPageContext.PAGE_SCOPE));
        Assertions.assertEquals("nested",
                LookupUtil.getBeanValue(pageContext, "bean.child.value", MockPageContext.PAGE_SCOPE));
        Assertions.assertNull(LookupUtil.getBeanValue(pageContext, "missing.property", MockPageContext.PAGE_SCOPE));
    }

    /**
     * Test get bean property and get property for map and indexed values.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testGetBeanPropertyAndGetPropertyForMapAndIndexedValues() throws Exception {
        final ParentBean bean = new ParentBean(new ChildBean("x"));
        bean.setList(List.of("zero", "one", "two"));

        Assertions.assertEquals("x", LookupUtil.getBeanProperty(bean, "child.value"));
        Assertions.assertEquals("one", LookupUtil.getProperty(bean, "list[1]"));
        Assertions.assertEquals("one", LookupUtil.getIndexedProperty(List.of("zero", "one", "two"), "[1]"));
        Assertions.assertEquals("two", LookupUtil.getIndexedProperty(new String[] { "zero", "one", "two" }, "[2]"));
        Assertions.assertEquals("mapped", LookupUtil.getProperty(Map.of("k", "mapped"), "k"));
        Assertions.assertEquals("mappedValue", LookupUtil.getProperty(new MappedBean(), "mapped(m)"));
        final Map<String, Object> nullMap = new LinkedHashMap<>();
        nullMap.put("child", null);
        Assertions.assertNull(LookupUtil.getProperty(nullMap, "child.value"));
    }

    /**
     * Test lookup failures and null checks.
     */
    @Test
    void testLookupFailuresAndNullChecks() {
        Assertions.assertThrows(NullPointerException.class, () -> LookupUtil.getBeanProperty(null, "x"));
        Assertions.assertThrows(NullPointerException.class, () -> LookupUtil.getBeanProperty(new Object(), null));
        Assertions.assertThrows(IllegalArgumentException.class, () -> LookupUtil.getIndexedProperty(List.of("a"), "x"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> LookupUtil.getIndexedProperty(List.of("a"), "[x]"));
        Assertions.assertThrows(ObjectLookupException.class,
                () -> LookupUtil.getBeanProperty(new ParentBean(new ChildBean("x")), "missing"));
    }

    /**
     * The Class ParentBean.
     */
    public static class ParentBean {
        /** The child. */
        private final ChildBean child;
        /** The list. */
        private List<String> list;

        /**
         * Instantiates a new parent bean.
         *
         * @param child
         *            the child
         */
        ParentBean(final ChildBean child) {
            this.child = child;
        }

        /**
         * Gets the child.
         *
         * @return the child
         */
        public ChildBean getChild() {
            return this.child;
        }

        /**
         * Gets the list.
         *
         * @return the list
         */
        public List<String> getList() {
            return this.list;
        }

        /**
         * Sets the list.
         *
         * @param list
         *            the list
         */
        public void setList(final List<String> list) {
            this.list = list;
        }
    }

    /**
     * The Class MappedBean.
     */
    public static class MappedBean {
        /**
         * Instantiates a new mapped bean.
         */
        public MappedBean() {
        }

        /**
         * Get mapped.
         *
         * @param key
         *            the key
         *
         * @return the string
         */
        public String getMapped(final String key) {
            return "m".equals(key) ? "mappedValue" : null;
        }
    }

    /**
     * The Class ChildBean.
     */
    public static class ChildBean {
        /** The value. */
        private final String value;

        /**
         * Instantiates a new child bean.
         *
         * @param value
         *            the value
         */
        ChildBean(final String value) {
            this.value = value;
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public String getValue() {
            return this.value;
        }
    }

    /**
     * The Class Directory.
     */
    public static class Directory {
        /**
         * Instantiates a new directory.
         */
        public Directory() {
        }

        /**
         * Get entry.
         *
         * @param key
         *            the key
         *
         * @return the map
         */
        public Map<String, String> getEntry(final String key) {
            return Map.of("name", key);
        }

        /**
         * Gets the entries.
         *
         * @return the entries
         */
        public List<Map<String, String>> getEntries() {
            return List.of(Map.of("name", "first"));
        }
    }

    /**
     * Nested lookups preserve dots inside map keys.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void nestedLookupsPreserveDotsInsideMapKeys() throws Exception {
        final Directory directory = new Directory();
        Assertions.assertEquals("a.b", LookupUtil.getBeanProperty(directory, "entry(a.b).name"));
        Assertions.assertEquals("first", LookupUtil.getProperty(directory, "entries[0].name"));
        Assertions.assertEquals("key",
                LookupUtil.getProperty(new HashMap<>(Map.of("dir", directory)), "dir.entry(key).name"));
        Assertions.assertEquals("literal", LookupUtil.getProperty(Map.of("end)", "literal"), "end)"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> LookupUtil.getIndexedProperty(directory, "entries["));
        Assertions.assertThrows(NoSuchMethodException.class, () -> LookupUtil.getIndexedProperty(directory, "[0]"));
    }
}
