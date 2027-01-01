/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.export;

import java.io.IOException;

import org.displaytag.model.HeaderCell;
import org.displaytag.model.TableModel;
import org.displaytag.properties.TableProperties;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class ExportHeaderTest.
 */
class ExportHeaderTest {

    /**
     * Instantiates a new export header test.
     */
    ExportHeaderTest() {
    }

    /**
     * Xml headers use bean name and escape explicit title.
     */
    @Test
    void xmlHeadersUseBeanNameAndEscapeExplicitTitle() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        final HeaderCell name = new HeaderCell();
        name.setBeanPropertyName("name");
        model.addColumnHeader(name);
        final HeaderCell amount = new HeaderCell();
        amount.setTitle("Net & tax");
        model.addColumnHeader(amount);
        final XmlView view = new XmlView();
        view.setParameters(model, true, true, false);
        Assertions.assertEquals("<row>\n<column>Name</column>\n<column>Net &amp; tax</column>\n</row>\n",
                view.doHeaders());
    }

    /**
     * Custom view may omit labels and delimiters.
     */
    @Test
    void customViewMayOmitLabelsAndDelimiters() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        model.addColumnHeader(new HeaderCell());
        final CsvView view = new CsvView() {
            @Override
            protected String getCellEnd() {
                return null;
            }

            @Override
            protected String getRowEnd() {
                return null;
            }

            @Override
            protected String escapeColumnValue(final Object value) {
                return null;
            }
        };
        view.setParameters(model, true, true, false);
        Assertions.assertEquals("", view.doHeaders());
    }

    /**
     * Missing stylesheet reports resource path.
     */
    @Test
    void missingStylesheetReportsResourcePath() {
        final TableProperties properties = TableProperties.getInstance(null);
        properties.setProperty(FopExportView.DEFAULT_STYLESHEET, "/missing.xsl");
        properties.setProperty(FopExportView.SPECIFIC_STYLESHEET, "");
        final FopExportView view = new FopExportView();
        view.setParameters(new TableModel(properties, "", null), true, true, false);
        final IOException error = Assertions.assertThrows(IOException.class, view::getStyleSheet);
        Assertions.assertTrue(error.getMessage().contains("/missing.xsl"));
    }
}
