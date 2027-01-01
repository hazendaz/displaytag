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
import org.displaytag.exception.TagStructureException;
import org.displaytag.properties.MediaTypeEnum;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockPageContext;

class TagValidationTest {

    @Test
    void childTagsRequireTable() {
        Assertions.assertThrows(TagStructureException.class, new ColumnTag()::doStartTag);
        for (final Tag tag : List.of(new CaptionTag(), new TableFooterTag())) {
            Assertions.assertThrows(TagStructureException.class, tag::doStartTag);
            Assertions.assertThrows(TagStructureException.class, tag::doEndTag);
        }
    }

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

    @Test
    void invalidSortOrderIsRejected() {
        Assertions.assertThrows(InvalidTagAttributeValueException.class,
                () -> new TableTag().setDefaultorder("unknown"));
        Assertions.assertThrows(InvalidTagAttributeValueException.class,
                () -> new ColumnTag().setDefaultorder("unknown"));
    }

    public abstract static class AbstractComparator implements Comparator<Object> {
        public AbstractComparator() {
        }
    }

    public static class BrokenComparator extends AbstractComparator {
        public BrokenComparator() {
            throw new IllegalStateException();
        }

        @Override
        public int compare(final Object left, final Object right) {
            return 0;
        }
    }

    @Test
    void comparatorConfigurationReportsConstructionFailures() {
        final ColumnTag column = new ColumnTag();
        column.setComparator(Comparator.naturalOrder());
        Assertions.assertThrows(IllegalArgumentException.class, () -> column.setComparator(42));
        assertComparatorFailure(column, "missing.Comparator", ClassNotFoundException.class);
        assertComparatorFailure(column, Comparator.class.getName(), NoSuchMethodException.class);
        assertComparatorFailure(column, AbstractComparator.class.getName(), InstantiationException.class);
        assertComparatorFailure(column, BrokenComparator.class.getName(),
                java.lang.reflect.InvocationTargetException.class);
    }

    private static void assertComparatorFailure(final ColumnTag column, final String name, final Class<?> cause) {
        final RuntimeException failure = Assertions.assertThrows(RuntimeException.class,
                () -> column.setComparator(name));
        Assertions.assertInstanceOf(cause, failure.getCause());
        Assertions.assertTrue(failure.getMessage().contains(name));
    }
}
