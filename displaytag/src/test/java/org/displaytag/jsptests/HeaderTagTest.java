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

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.displaytag.exception.TagStructureException;
import org.displaytag.properties.MediaTypeEnum;
import org.displaytag.tags.TableHeaderTag;
import org.displaytag.tags.TableTagParameters;
import org.displaytag.test.DisplaytagCase;
import org.displaytag.util.ParamEncoder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests custom HTML header rows.
 */
class HeaderTagTest extends DisplaytagCase {

    /**
     * Instantiates a new header tag test.
     */
    HeaderTagTest() {
    }

    @Override
    public String getJspName() {
        return "header.jsp";
    }

    @Override
    @Test
    public void doTest() throws Exception {
        final WebResponse response = this.runner
                .getResponse(new GetMethodWebRequest(this.getJspUrl(this.getJspName())));
        final String html = response.getText();
        final String header = StringUtils.substringBetween(html, "<thead>", "</thead>");
        Assertions.assertEquals(3, StringUtils.countMatches(header, "<tr>"));
        Assertions.assertTrue(header.contains("rowspan=\"2\""));
        Assertions.assertTrue(header.contains("colspan=\"2\""));
        Assertions.assertTrue(html.contains("Evaluations: 1"));

        final WebTable table = response.getTables()[0];
        Assertions.assertEquals(5, table.getRowCount());
        Assertions.assertEquals("Animals", table.getCellAsText(0, 1));
        Assertions.assertEquals("First", table.getCellAsText(1, 1));
        Assertions.assertEquals("ID", table.getCellAsText(2, 0));
        Assertions.assertEquals("B", table.getCellAsText(3, 0));
        final WebTable sorted = table.getTableCell(2, 0).getLinks()[0].click().getTables()[0];
        Assertions.assertEquals("Animals", sorted.getCellAsText(0, 1));
        Assertions.assertEquals("A", sorted.getCellAsText(3, 0));
    }

    /**
     * Respects header visibility and keeps tables independent.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void respectsHeaderVisibilityAndKeepsTablesIndependent() throws Exception {
        final WebResponse response = this.runner
                .getResponse(new GetMethodWebRequest(this.getJspUrl(this.getJspName())));
        final String html = response.getText();
        Assertions.assertEquals(3, StringUtils.countMatches(html, "<thead>"));
        Assertions.assertFalse(html.contains("Hidden group"));
        Assertions.assertFalse(html.contains("Hidden title"));
        final WebTable[] tables = response.getTables();
        Assertions.assertEquals("B", tables[1].getCellAsText(0, 0));
        Assertions.assertEquals("Outer group", tables[2].getCellAsText(0, 0));
        Assertions.assertEquals("Inner group", tables[2].getCellAsText(1, 0));
        Assertions.assertEquals("ID", tables[2].getCellAsText(2, 0));
        Assertions.assertEquals("Plain", tables[3].getCellAsText(0, 0));
    }

    /**
     * Exports only column titles and data.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void exportsOnlyColumnTitlesAndData() throws Exception {
        final WebRequest request = new GetMethodWebRequest(this.getJspUrl(this.getJspName()));
        request.setParameter(new ParamEncoder("table").encodeParameterName(TableTagParameters.PARAMETER_EXPORTTYPE),
                Integer.toString(MediaTypeEnum.CSV.getCode()));
        final String csv = this.runner.getResponse(request).getText();
        Assertions.assertEquals("ID,Ant,Bee\nB,ant,bee\nA,ant,bee\nC,ant,bee",
                Strings.CS.removeStart(csv, "\uFEFF").trim());
    }

    /**
     * Requires enclosing table.
     */
    @Test
    void requiresEnclosingTable() {
        Assertions.assertThrows(TagStructureException.class, new TableHeaderTag()::doStartTag);
    }
}
