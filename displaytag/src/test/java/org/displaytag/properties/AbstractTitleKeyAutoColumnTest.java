/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.properties;

import com.meterware.httpunit.GetMethodWebRequest;
import com.meterware.httpunit.WebRequest;
import com.meterware.httpunit.WebResponse;
import com.meterware.httpunit.WebTable;

import org.displaytag.localization.I18nResourceProvider;
import org.displaytag.localization.LocaleResolver;
import org.displaytag.test.DisplaytagCase;
import org.displaytag.test.KnownValue;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for "titlekey" column attribute.
 */
public abstract class AbstractTitleKeyAutoColumnTest extends DisplaytagCase {

    /**
     * Instantiates a new abstract title key auto column test.
     */
    public AbstractTitleKeyAutoColumnTest() {
    }

    /**
     * Gets the jsp name.
     *
     * @return the jsp name
     *
     * @see org.displaytag.test.DisplaytagCase#getJspName()
     */
    @Override
    public String getJspName() {
        return "titlekeyautocolumn.jsp";
    }

    /**
     * Returns the suffix expected in the specific resource bundle.
     *
     * @return expected suffix
     */
    protected abstract String getExpectedSuffix();

    /**
     * Returns the LocaleResolver instance to be used in this test.
     *
     * @return LocaleResolver
     */
    protected abstract LocaleResolver getResolver();

    /**
     * Returns the I18nResourceProvider instance to be used in this test.
     *
     * @return I18nResourceProvider
     */
    protected abstract I18nResourceProvider getI18nResourceProvider();

    /**
     * Test that headers are correctly removed.
     *
     * @throws Exception
     *             any exception thrown during test.
     */
    @Override
    @Test
    public void doTest() throws Exception {
        // test keep
        final WebRequest request = new GetMethodWebRequest(this.getJspUrl(this.getJspName()));

        TableProperties.setLocaleResolver(this.getResolver());
        TableProperties.setResourceProvider(this.getI18nResourceProvider());

        WebResponse response;
        try {
            response = this.runner.getResponse(request);
        } finally {
            // reset
            TableProperties.setLocaleResolver(null);
            TableProperties.setResourceProvider(null);
        }

        if (this.log.isDebugEnabled()) {
            this.log.debug(response.getText());
        }

        final WebTable[] tables = response.getTables();
        Assertions.assertEquals(1, tables.length, "Expected one table");

        // find the "camel" column
        int j;
        for (j = 0; j < tables[0].getColumnCount(); j++) {
            if (KnownValue.CAMEL.equals(tables[0].getCellAsText(1, j))) {
                break;
            }
        }

        // resource should be used also without the property attribute for the "camel" header
        Assertions.assertEquals("camel title" + this.getExpectedSuffix(), tables[0].getCellAsText(0, j),
                "Header from resource is not valid.");

    }
}
