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

import org.displaytag.test.DisplaytagCase;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for SetProperty tag.
 */
class SetPropertyTagTest extends DisplaytagCase {

    /**
     * Instantiates a new set property tag test.
     */
    SetPropertyTagTest() {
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
        return "setproperty.jsp";
    }

    /**
     * Check that the "show header" property only affects the correct tables in the page.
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
            this.log.debug("RESPONSE: " + response.getText());
        }

        final WebTable[] tables = response.getTables();

        Assertions.assertEquals(3, tables.length, "Expected 3 table in result.");

        Assertions.assertEquals(1, tables[0].getRowCount(), "First table should contain one row only");
        Assertions.assertEquals(2, tables[1].getRowCount(), "Second table should contain header plus one row");
        Assertions.assertEquals(1, tables[2].getRowCount(), "Third table should contain one row only");
    }
}
