/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.decorator;

import jakarta.servlet.jsp.JspWriter;

import java.io.IOException;
import java.io.StringWriter;
import java.util.Locale;

import org.displaytag.exception.DecoratorInstantiationException;
import org.displaytag.model.Cell;
import org.displaytag.model.Column;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.Row;
import org.displaytag.model.TableModel;
import org.displaytag.properties.MediaTypeEnum;
import org.displaytag.properties.TableProperties;
import org.displaytag.render.TableWriterTemplate;
import org.displaytag.tags.ColumnTag;
import org.displaytag.test.KnownValueWithId;
import org.displaytag.util.HtmlAttributeMap;
import org.displaytag.util.MediaUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockJspWriter;
import org.springframework.mock.web.MockPageContext;

/**
 * The Class MediaDecorationTest.
 */
class MediaDecorationTest {

    /**
     * Instantiates a new media decoration test.
     */
    MediaDecorationTest() {
    }

    /**
     * Xml escaping is limited to markup.
     */
    @Test
    void xmlEscapingIsLimitedToMarkup() {
        final EscapeXmlColumnDecorator escape = new EscapeXmlColumnDecorator();
        Assertions.assertNull(escape.decorate(null, null, MediaTypeEnum.HTML));
        Assertions.assertEquals("&lt;&amp;", escape.decorate("<&", null, MediaTypeEnum.HTML));
        Assertions.assertEquals("&lt;&amp;", escape.decorate("<&", null, MediaTypeEnum.XML));
        Assertions.assertEquals("<&", escape.decorate("<&", null, MediaTypeEnum.CSV));
    }

    /**
     * Media selection can be cleared.
     */
    @Test
    void mediaSelectionCanBeCleared() {
        final ColumnTag column = new ColumnTag();
        MediaUtil.setMedia(null, "csv");
        Assertions.assertFalse(MediaUtil.availableForMedia(null, MediaTypeEnum.CSV));
        for (final String all : new String[] { " ", "ALL", null }) {
            MediaUtil.setMedia(column, "csv");
            Assertions.assertFalse(MediaUtil.availableForMedia(column, MediaTypeEnum.HTML));
            MediaUtil.setMedia(column, all);
            Assertions.assertTrue(MediaUtil.availableForMedia(column, MediaTypeEnum.HTML));
        }
    }

    /**
     * Links retain surrounding text.
     */
    @Test
    void linksRetainSurroundingText() {
        final AutolinkColumnDecorator link = new AutolinkColumnDecorator();
        Assertions.assertNull(link.decorate(null, null, MediaTypeEnum.HTML));
        Assertions.assertEquals("Email <a href=\"mailto:a@example.org\">a@example.org</a> now",
                link.decorate("Email a@example.org now", null, MediaTypeEnum.HTML));
    }

    /**
     * Repeated group values are suppressed.
     */
    @Test
    void repeatedGroupValuesAreSuppressed() {
        final TableDecorator decorator = new TableDecorator() {
        };
        Assertions.assertEquals("A", decorator.displayGroupedValue("A", TableWriterTemplate.GROUP_START, 0));
        Assertions.assertEquals("", decorator.displayGroupedValue("A", TableWriterTemplate.GROUP_NO_CHANGE, 0));
        Assertions.assertEquals("", decorator.displayGroupedValue("A", TableWriterTemplate.GROUP_END, 0));
    }

    /**
     * Totals apply formatting and render null as blank.
     */
    @Test
    void totalsApplyFormattingAndRenderNullAsBlank() {
        final MultilevelTotalTableDecorator decorator = new MultilevelTotalTableDecorator();
        final HeaderCell cell = new HeaderCell();
        cell.setHtmlAttributes(new HtmlAttributeMap());
        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        model.addColumnHeader(cell);
        decorator.init(null, model.getRowListFull(), model);
        Assertions.assertEquals(2, decorator.add(null, 2, null));
        final Column column = new Column(cell, new Cell("bad"), new Row("item", 0));
        Assertions.assertThrows(UnsupportedOperationException.class, () -> decorator.add(column, null, "bad"));
        Assertions.assertFalse(decorator.getTotalsTdOpen(cell, null).contains("null"));
        cell.setColumnDecorators(new DisplaytagColumnDecorator[] { (v, p, m) -> "USD " + v + ".00" });
        Assertions.assertEquals("USD 3.00", decorator.formatTotal(cell, 3));
        cell.setColumnDecorators(new DisplaytagColumnDecorator[] { (v, p, m) -> null });
        Assertions.assertEquals("", decorator.formatTotal(cell, 3));
    }

    /**
     * Decorator factory resolves scoped instances and rejects wrong type.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void decoratorFactoryResolvesScopedInstancesAndRejectsWrongType() throws Exception {
        final MockPageContext page = new MockPageContext();
        final DefaultDecoratorFactory factory = new DefaultDecoratorFactory();
        page.setAttribute("escape", EscapeXmlColumnDecorator.INSTANCE);
        page.setAttribute("invalid", 42);
        Assertions.assertNull(factory.loadColumnDecorator(page, "  "));
        Assertions.assertSame(EscapeXmlColumnDecorator.INSTANCE, factory.loadColumnDecorator(page, "escape"));
        Assertions.assertThrows(DecoratorInstantiationException.class,
                () -> factory.loadColumnDecorator(page, "invalid"));
    }

    /**
     * Unknown decorator classes identify missing implementation.
     */
    @Test
    void unknownDecoratorClassesIdentifyMissingImplementation() {
        final DefaultDecoratorFactory factory = new DefaultDecoratorFactory();
        final MockPageContext page = new MockPageContext();
        final DecoratorInstantiationException table = Assertions.assertThrows(DecoratorInstantiationException.class,
                () -> factory.loadTableDecorator(page, "missing.Table"));
        final DecoratorInstantiationException column = Assertions.assertThrows(DecoratorInstantiationException.class,
                () -> factory.loadColumnDecorator(page, "missing.Column"));
        Assertions.assertInstanceOf(ClassNotFoundException.class, table.getCause());
        Assertions.assertInstanceOf(ClassNotFoundException.class, column.getCause());
    }

    /**
     * Decorator resolves current row and ignores missing properties.
     */
    @Test
    void decoratorResolvesCurrentRowAndIgnoresMissingProperties() {
        final TableDecorator decorator = new TableDecorator() {
        };
        final KnownValueWithId row = new KnownValueWithId("old");
        row.setId("new");
        decorator.init(new MockPageContext(), row);
        decorator.initRow(row, 0, 0);
        Assertions.assertSame(row, decorator.getDecoratedObject());
        Assertions.assertEquals("new", decorator.evaluate("id"));
        Assertions.assertNull(decorator.evaluate("missing"));
        Assertions.assertFalse(decorator.searchGetterFor("missing.nested"));
    }

    /**
     * Currency formatter retains pattern and unformattable values.
     */
    @Test
    void currencyFormatterRetainsPatternAndUnformattableValues() {
        final String pattern = "{0,number,#.00}";
        final MessageFormatColumnDecorator decorator = new MessageFormatColumnDecorator(pattern, Locale.US);
        Assertions.assertEquals(pattern, decorator.getPattern());
        Assertions.assertEquals("2.50", decorator.decorate(2.5, null, MediaTypeEnum.HTML));
        Assertions.assertEquals("N/A", decorator.decorate("N/A", null, MediaTypeEnum.HTML));
    }

    /**
     * Checkbox cleanup still runs when hidden field cannot be written.
     */
    @Test
    void checkboxCleanupStillRunsWhenHiddenFieldCannotBeWritten() {
        final MockPageContext page = new MockPageContext() {
            @Override
            public JspWriter getOut() {
                return new MockJspWriter(new StringWriter()) {
                    @Override
                    public void write(final String value) throws IOException {
                        throw new IOException("Closed");
                    }
                };
            }
        };
        ((MockHttpServletRequest) page.getRequest()).setParameter("_chk", "previous");
        final CheckboxTableDecorator decorator = new CheckboxTableDecorator();
        decorator.init(page, "data", null);
        decorator.finish();
        Assertions.assertNull(decorator.getPageContext());
        Assertions.assertNull(decorator.getDecoratedObject());
    }

    /**
     * The Class WriteOnlyDecorator.
     */
    public static class WriteOnlyDecorator extends TableDecorator {
        /**
         * Instantiates a new write only decorator.
         */
        public WriteOnlyDecorator() {
        }

        /**
         * Set indexed.
         *
         * @param index
         *            the index
         * @param value
         *            the value
         */
        public void setIndexed(final int index, final String value) {
        }

        /**
         * Set mapped.
         *
         * @param key
         *            the key
         * @param value
         *            the value
         */
        public void setMapped(final String key, final String value) {
        }
    }

    /**
     * Write only properties are not readable columns.
     */
    @Test
    void writeOnlyPropertiesAreNotReadableColumns() {
        final WriteOnlyDecorator decorator = new WriteOnlyDecorator();
        Assertions.assertFalse(decorator.hasGetterFor("indexed"));
        Assertions.assertFalse(decorator.hasGetterFor("mapped"));
    }
}
