/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.export;

import jakarta.servlet.jsp.JspException;

import java.io.ByteArrayOutputStream;

import org.displaytag.exception.SeverityEnum;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.Row;
import org.displaytag.model.TableModel;
import org.displaytag.properties.TableProperties;
import org.displaytag.util.HtmlAttributeMap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

/**
 * The Class PdfViewTest.
 */
class PdfViewTest {

    /**
     * Instantiates a new pdf view test.
     */
    PdfViewTest() {
    }

    /**
     * Test do export generates pdf.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testDoExportGeneratesPdf() throws Exception {
        final PdfView view = new PdfView();
        final TableModel model = createModel();
        view.setParameters(model, true, true, true);

        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        view.doExport(out);

        Assertions.assertEquals("application/pdf", view.getMimeType());
        try (PdfReader reader = new PdfReader(out.toByteArray())) {
            Assertions.assertEquals(1, reader.getNumberOfPages());
            final String text = new PdfTextExtractor(reader).getTextFromPage(1);
            Assertions.assertTrue(text.contains("Visible title"));
            Assertions.assertTrue(text.contains("Second"));
            Assertions.assertTrue(text.contains("left"));
            Assertions.assertTrue(text.contains("right"));
        }
    }

    /**
     * Test do export wraps failures.
     */
    @Test
    void testDoExportWrapsFailures() {
        final PdfView view = new PdfView() {
            @Override
            protected void generatePDFTable() throws JspException {
                throw new JspException("boom");
            }
        };

        view.setParameters(createModel(), true, true, true);

        final PdfView.PdfGenerationException ex = Assertions.assertThrows(PdfView.PdfGenerationException.class,
                () -> view.doExport(new ByteArrayOutputStream()));
        Assertions.assertEquals(SeverityEnum.ERROR, ex.getSeverity());
    }

    /**
     * Create model.
     *
     * @return the table model
     */
    private static TableModel createModel() {
        final TableProperties properties = TableProperties.getInstance(null);
        final TableModel model = new TableModel(properties, "pdf", null);
        model.setRowListPage(model.getRowListFull());

        final HeaderCell first = new HeaderCell();
        first.setTitle("Visible title");
        first.setBeanPropertyName("first");
        first.setHtmlAttributes(new HtmlAttributeMap());
        model.addColumnHeader(first);

        final HeaderCell second = new HeaderCell();
        second.setTitle(null);
        second.setBeanPropertyName("second");
        second.setHtmlAttributes(new HtmlAttributeMap());
        model.addColumnHeader(second);

        model.addRow(new Row(new PdfBean("left", "right"), 0));
        return model;
    }

    /**
     * The Class PdfBean.
     */
    public static class PdfBean {
        /** The first. */
        private final String first;
        /** The second. */
        private final String second;

        /**
         * Instantiates a new pdf bean.
         *
         * @param first
         *            the first
         * @param second
         *            the second
         */
        PdfBean(final String first, final String second) {
            this.first = first;
            this.second = second;
        }

        /**
         * Gets the first.
         *
         * @return the first
         */
        public String getFirst() {
            return this.first;
        }

        /**
         * Gets the second.
         *
         * @return the second
         */
        public String getSecond() {
            return this.second;
        }
    }
}
