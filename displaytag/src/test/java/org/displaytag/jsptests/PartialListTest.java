/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.jsptests;

import com.meterware.httpunit.GetMethodWebRequest;
import com.meterware.httpunit.WebLink;
import com.meterware.httpunit.WebRequest;
import com.meterware.httpunit.WebResponse;
import com.meterware.httpunit.WebTable;

import org.displaytag.tags.TableTagParameters;
import org.displaytag.test.DisplaytagCase;
import org.displaytag.util.ParamEncoder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Basic tests for pagination.
 */
class PartialListTest extends DisplaytagCase {

    /**
     * Instantiates a new partial list test.
     */
    PartialListTest() {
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
        return "partialList.jsp";
    }

    /**
     * Verifies that the generated page contains the pagination links with the inupt parameter. Tests #917200 ("{}" in
     * parameters).
     *
     * @throws Exception
     *             any exception thrown during test.
     */
    @Override
    @Test
    public void doTest() throws Exception {

        final WebRequest request = new GetMethodWebRequest(this.getJspUrl(this.getJspName()));

        final ParamEncoder p2 = new ParamEncoder("table2");
        final ParamEncoder p3 = new ParamEncoder("table3");

        request.setParameter(p2.encodeParameterName(TableTagParameters.PARAMETER_PAGE), "2"); // table 2 start page 2
        request.setParameter(p3.encodeParameterName(TableTagParameters.PARAMETER_SORT), "0"); // table 3 sort 0
        request.setParameter(p3.encodeParameterName(TableTagParameters.PARAMETER_ORDER), "1"); // table 3 order desc

        final WebResponse response = this.runner.getResponse(request);

        if (this.log.isDebugEnabled()) {
            this.log.debug("RESPONSE: " + response.getText());
        }

        final WebLink[] links = response.getLinks();
        final WebTable[] tables = response.getTables();
        // ensure all our search bar links contain page 2 as the param since we only have 2 pages
        Assertions.assertEquals("2",
                links[0].getParameterValues(p2.encodeParameterName(TableTagParameters.PARAMETER_PAGE))[0]);
        Assertions.assertEquals("2",
                links[1].getParameterValues(p2.encodeParameterName(TableTagParameters.PARAMETER_PAGE))[0]);
        Assertions.assertEquals("2",
                links[2].getParameterValues(p2.encodeParameterName(TableTagParameters.PARAMETER_PAGE))[0]);
        Assertions.assertEquals(3, tables[0].getRowCount()); // title row + 2 data's
        Assertions.assertEquals("1", tables[0].getCellAsText(1, 0));
        Assertions.assertEquals("4", tables[0].getCellAsText(2, 0));

        // second table assertions
        // links should point to first page
        Assertions.assertEquals("1",
                links[4].getParameterValues(p2.encodeParameterName(TableTagParameters.PARAMETER_PAGE))[0]);
        Assertions.assertEquals("1",
                links[5].getParameterValues(p2.encodeParameterName(TableTagParameters.PARAMETER_PAGE))[0]);
        Assertions.assertEquals("1",
                links[6].getParameterValues(p2.encodeParameterName(TableTagParameters.PARAMETER_PAGE))[0]);
        Assertions.assertEquals(3, tables[1].getRowCount()); // title row + 2 data's
        Assertions.assertEquals("1", tables[1].getCellAsText(1, 0));
        Assertions.assertEquals("4", tables[1].getCellAsText(2, 0));

        // third table assertions
        Assertions.assertEquals(3, tables[2].getRowCount()); // title row + 2 data's
        Assertions.assertEquals("4", tables[2].getCellAsText(1, 0));
        Assertions.assertEquals("1", tables[2].getCellAsText(2, 0));
    }
}
