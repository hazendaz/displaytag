/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.localization;

import jakarta.servlet.jsp.PageContext;
import jakarta.servlet.jsp.jstl.core.Config;
import jakarta.servlet.jsp.jstl.fmt.LocalizationContext;

import java.util.ListResourceBundle;
import java.util.Locale;

import org.apache.taglibs.standard.tag.common.fmt.BundleSupport;
import org.displaytag.tags.ColumnTag;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockPageContext;

/**
 * The Class JstlResourceTest.
 */
class JstlResourceTest {

    /**
     * Instantiates a new jstl resource test.
     */
    JstlResourceTest() {
    }

    /**
     * Locale and bundle fallbacks.
     */
    @Test
    void localeAndBundleFallbacks() {
        final I18nJstlAdapter adapter = new I18nJstlAdapter();
        final MockPageContext page = new MockPageContext();
        final ColumnTag tag = new ColumnTag();
        Assertions.assertEquals(page.getRequest().getLocale(), adapter.resolveLocale(page));
        Config.set(page, Config.FMT_LOCALE, Locale.JAPAN, PageContext.PAGE_SCOPE);
        Assertions.assertEquals(Locale.JAPAN, adapter.resolveLocale(page));
        Assertions.assertNull(adapter.getResource("title", null, tag, page));
        final ListResourceBundle bundle = new ListResourceBundle() {
            @Override
            protected Object[][] getContents() {
                return new Object[][] { { "title", "Name" }, { "app.title", "Full name" } };
            }
        };
        page.setAttribute("caucho.bundle", new LocalizationContext(bundle, Locale.ENGLISH));
        Assertions.assertEquals("Name", adapter.getResource("title", null, tag, page));
        page.setAttribute("caucho.bundle.prefix", "app.");
        Assertions.assertEquals("Full name", adapter.getResource(null, "title", tag, page));
    }

    /**
     * Empty parent bundle and missing key leave the title unset.
     */
    @Test
    void emptyParentBundleAndMissingKeyLeaveTheTitleUnset() {
        final ColumnTag column = new ColumnTag();
        column.setParent(new BundleSupport() {
            @Override
            public LocalizationContext getLocalizationContext() {
                return new LocalizationContext();
            }
        });
        Assertions.assertNull(new I18nJstlAdapter().getResource(null, null, column, new MockPageContext()));
    }
}
