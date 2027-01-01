/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.tags;

import jakarta.servlet.jsp.tagext.Tag;

import java.util.Comparator;
import java.util.List;

import org.displaytag.exception.InvalidTagAttributeValueException;
import org.displaytag.exception.MissingAttributeException;
import org.displaytag.exception.TagStructureException;
import org.displaytag.properties.MediaTypeEnum;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockPageContext;

/**
 * The Class TagValidationTest.
 */
class TagValidationTest {

    /**
     * Instantiates a new tag validation test.
     */
    TagValidationTest() {
    }

    /**
     * Child tags require table.
     */
    @Test
    void childTagsRequireTable() {
        Assertions.assertThrows(TagStructureException.class, new ColumnTag()::doStartTag);
        for (final Tag tag : List.of(new CaptionTag(), new TableFooterTag())) {
            Assertions.assertThrows(TagStructureException.class, tag::doStartTag);
            Assertions.assertThrows(TagStructureException.class, tag::doEndTag);
        }
    }

    /**
     * Csv only content is skipped in html.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void csvOnlyContentIsSkippedInHtml() throws Exception {
        final MockPageContext page = new MockPageContext();
        page.setAttribute(TableTag.PAGE_ATTRIBUTE_MEDIA, MediaTypeEnum.HTML);
        final CaptionTag caption = new CaptionTag();
        final TableFooterTag footer = new TableFooterTag();
        caption.setMedia("csv");
        footer.setMedia("csv");
        for (final Tag tag : List.of(caption, footer)) {
            tag.setParent(new TableTag());
            tag.setPageContext(page);
            Assertions.assertEquals(Tag.SKIP_BODY, tag.doStartTag());
            Assertions.assertEquals(Tag.SKIP_BODY, tag.doEndTag());
            tag.release();
        }
        Assertions.assertNull(caption.getSupportedMedia());
        Assertions.assertNull(footer.getSupportedMedia());
    }

    /**
     * Invalid sort order is rejected.
     */
    @Test
    void invalidSortOrderIsRejected() {
        Assertions.assertThrows(InvalidTagAttributeValueException.class,
                () -> new TableTag().setDefaultorder("unknown"));
        Assertions.assertThrows(InvalidTagAttributeValueException.class,
                () -> new ColumnTag().setDefaultorder("unknown"));
    }

    /**
     * The Class AbstractComparator.
     */
    public abstract static class AbstractComparator implements Comparator<Object> {
        /**
         * Instantiates a new abstract comparator.
         */
        public AbstractComparator() {
        }
    }

    /**
     * Comparator with a constructor inaccessible to the tag.
     */
    public static class PrivateComparator extends AbstractComparator {
        /**
         * Instantiates a new private comparator.
         */
        private PrivateComparator() {
        }

        @Override
        public int compare(final Object left, final Object right) {
            return 0;
        }
    }

    /**
     * The Class BrokenComparator.
     */
    public static class BrokenComparator extends AbstractComparator {
        /**
         * Instantiates a new broken comparator.
         */
        public BrokenComparator() {
            throw new IllegalStateException();
        }

        @Override
        public int compare(final Object left, final Object right) {
            return 0;
        }
    }

    /**
     * Comparator configuration reports construction failures.
     */
    @Test
    void comparatorConfigurationReportsConstructionFailures() {
        final ColumnTag column = new ColumnTag();
        column.setComparator(Comparator.naturalOrder());
        Assertions.assertThrows(IllegalArgumentException.class, () -> column.setComparator(42));
        assertComparatorFailure(column, PrivateComparator.class.getName(), IllegalAccessException.class);
        assertComparatorFailure(column, "missing.Comparator", ClassNotFoundException.class);
        assertComparatorFailure(column, Comparator.class.getName(), NoSuchMethodException.class);
        assertComparatorFailure(column, AbstractComparator.class.getName(), InstantiationException.class);
        assertComparatorFailure(column, BrokenComparator.class.getName(),
                java.lang.reflect.InvocationTargetException.class);
    }

    /**
     * Assert comparator failure.
     *
     * @param column
     *            the column
     * @param name
     *            the name
     * @param cause
     *            the cause
     */
    private static void assertComparatorFailure(final ColumnTag column, final String name, final Class<?> cause) {
        final RuntimeException failure = Assertions.assertThrows(RuntimeException.class,
                () -> column.setComparator(name));
        Assertions.assertInstanceOf(cause, failure.getCause());
        Assertions.assertTrue(failure.getMessage().contains(name));
    }

    /**
     * Property requires table and value.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void propertyRequiresTableAndValue() throws Exception {
        final SetPropertyTag property = new SetPropertyTag();
        property.setName("paging.banner.full");
        Assertions.assertThrows(TagStructureException.class, property::doStartTag);
        final MockPageContext page = new MockPageContext();
        final TableTag table = new TableTag();
        table.setPageContext(page);
        table.setItems(List.of("item"));
        table.doStartTag();
        property.setParent(table);
        property.setPageContext(page);
        property.doStartTag();
        Assertions.assertThrows(MissingAttributeException.class, property::doEndTag);
    }

    /**
     * Empty caption and footer without media do not set content.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void emptyCaptionAndFooterWithoutMediaDoNotSetContent() throws Exception {
        final MockPageContext page = new MockPageContext();
        final TableTag table = new TableTag();
        table.setPageContext(page);
        table.setItems(List.of("item"));
        table.doStartTag();
        page.removeAttribute(TableTag.PAGE_ATTRIBUTE_MEDIA);
        for (final Tag tag : List.of(new CaptionTag(), new TableFooterTag())) {
            tag.setPageContext(page);
            tag.setParent(table);
            tag.doStartTag();
            Assertions.assertEquals(Tag.EVAL_PAGE, tag.doEndTag());
        }
        Assertions.assertNull(table.getTableModel().getCaption());
        Assertions.assertNull(table.getTableModel().getFooter());
    }

    /**
     * Missing ids cannot be scripting variables.
     */
    @Test
    void missingIdsCannotBeScriptingVariables() {
        Assertions.assertFalse(TableTagExtraInfo.isJavaId(null));
        Assertions.assertFalse(TableTagExtraInfo.isJavaId(""));
    }
}
