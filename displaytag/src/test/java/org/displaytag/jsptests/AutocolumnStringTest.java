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
 * Tests for basic displaytag functionalities.
 */
class AutocolumnStringTest extends DisplaytagCase {

    /**
     * Instantiates a new autocolumn string test.
     */
    AutocolumnStringTest() {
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
        return "autocolumns-string.jsp";
    }

    /**
     * Verifies that the generated page contains a table with the expected number of columns.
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

        Assertions.assertEquals(1, tables.length, "Wrong number of tables.");

        Assertions.assertEquals(1, tables[0].getColumnCount(), "Bad number of generated columns.");
        Assertions.assertEquals(4, tables[0].getRowCount(), "Bad number of generated rows.");

        Assertions.assertEquals("string1", tables[0].getCellAsText(1, 0));
        Assertions.assertEquals("string2", tables[0].getCellAsText(2, 0));
        Assertions.assertEquals("string3", tables[0].getCellAsText(3, 0));
    }
}
