/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.jsptests;

import com.meterware.httpunit.GetMethodWebRequest;
import com.meterware.httpunit.WebRequest;
import com.meterware.httpunit.WebResponse;
import com.meterware.httpunit.WebTable;

import java.text.SimpleDateFormat;
import java.util.Locale;

import org.displaytag.test.DisplaytagCase;
import org.displaytag.test.KnownTypes;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Test for DISPL-252 - Multiple (chained) column decorators.
 */
class Displ252Test extends DisplaytagCase {

    /**
     * Instantiates a new displ252 test.
     */
    Displ252Test() {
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
        return "DISPL-252.jsp";
    }

    /**
     * Decorated object based on a pageContext attribute.
     *
     * @throws Exception
     *             any exception thrown during test.
     */
    @Override
    @Test
    public void doTest() throws Exception {
        final WebRequest request = new GetMethodWebRequest(this.getJspUrl(this.getJspName()));

        final WebResponse response = this.runner.getResponse(request);

        if (this.log.isDebugEnabled()) {
            this.log.debug(response.getText());
        }

        final WebTable[] tables = response.getTables();
        Assertions.assertEquals(1, tables.length, "Wrong number of tables.");

        Assertions.assertEquals(
                "decorated: " + new SimpleDateFormat("EEEE", Locale.ENGLISH).format(new KnownTypes().getTime()),
                tables[0].getCellAsText(1, 0), "Value not decorated as expected");

    }
}
