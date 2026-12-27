/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.jsptests;

import com.meterware.httpunit.GetMethodWebRequest;
import com.meterware.httpunit.TableCell;
import com.meterware.httpunit.WebRequest;
import com.meterware.httpunit.WebResponse;
import com.meterware.httpunit.WebTable;

import org.displaytag.test.DisplaytagCase;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Tests for DISPL-49 - style of column cannot be dynamically changed.
 */
class Displ049Test extends DisplaytagCase {

    /**
     * Instantiates a new displ049 test.
     */
    Displ049Test() {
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
        return "DISPL-049.jsp";
    }

    /**
     * Check variable style and class attributes.
     *
     * @throws Exception
     *             any exception thrown during test.
     */
    // TODO JWL 2/26/2023 Disabled test as it fails with tomcat 8+
    @Override
    @Disabled
    @Test
    public void doTest() throws Exception {
        final WebRequest request = new GetMethodWebRequest(this.getJspUrl(this.getJspName()));
        final WebResponse response = this.runner.getResponse(request);

        if (this.log.isDebugEnabled()) {
            this.log.debug(response.getText());
        }

        final WebTable[] tables = response.getTables();
        Assertions.assertEquals(1, tables.length, "Wrong number of tables in result.");
        Assertions.assertEquals(3, tables[0].getRowCount(), "Wrong number of rows in result.");

        if (this.log.isDebugEnabled()) {
            this.log.debug(response.getText());
        }

        final TableCell row1Cell = tables[0].getTableCell(1, 0);
        Assertions.assertEquals("style-1", row1Cell.getAttribute("style"), "Wrong style attribute.");
        Assertions.assertEquals("class-1", row1Cell.getClassName(), "Wrong class attribute.");

        final TableCell row2Cell = tables[0].getTableCell(2, 0);
        Assertions.assertEquals("style-2", row2Cell.getAttribute("style"), "Wrong style attribute.");
        Assertions.assertEquals("class-2", row2Cell.getClassName(), "Wrong class attribute.");
    }
}
