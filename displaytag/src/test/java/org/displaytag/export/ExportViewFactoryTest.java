/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.export;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;

import java.lang.reflect.Field;

import org.displaytag.exception.WrappedRuntimeException;
import org.displaytag.model.HeaderCell;
import org.displaytag.model.TableModel;
import org.displaytag.properties.MediaTypeEnum;
import org.displaytag.properties.TableProperties;
import org.displaytag.test.DebugLogging;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;

/**
 * Tests for {@link ExportViewFactory}.
 */
class ExportViewFactoryTest {

    /**
     * Instantiates a new export view factory test.
     */
    ExportViewFactoryTest() {
    }

    /**
     * Test register and get view paths.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testRegisterAndGetViewPaths() throws Exception {
        resetSingleton();
        final ExportViewFactory factory = ExportViewFactory.getInstance();

        factory.registerExportView("missing-view", "invalid.missing.ClassName");
        factory.registerExportView("private-view", PrivateCtorExportView.class.getName());
        factory.registerExportView("abstract-view", AbstractTestExportView.class.getName());
        factory.registerExportView("ok-view", TestExportView.class.getName());

        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        final ExportView view = factory.getView(MediaTypeEnum.fromName("ok-view"), model, true, false, true);
        Assertions.assertTrue(view instanceof TestExportView);
        Assertions.assertEquals("test/type", view.getMimeType());
    }

    /**
     * Test get view wraps instantiation failure.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testGetViewWrapsInstantiationFailure() throws Exception {
        resetSingleton();
        final Logger logger = (Logger) LoggerFactory.getLogger(ExportViewFactory.class);
        final Level original = logger.getLevel();
        final ExportViewFactory factory;
        try {
            logger.setLevel(Level.WARN);
            factory = ExportViewFactory.getInstance();
        } finally {
            logger.setLevel(original);
        }

        FlakyExportView.failOnConstruct = false;
        factory.registerExportView("flaky-view", FlakyExportView.class.getName());
        FlakyExportView.failOnConstruct = true;

        final TableModel model = new TableModel(TableProperties.getInstance(null), "", null);
        Assertions.assertThrows(WrappedRuntimeException.class,
                () -> factory.getView(MediaTypeEnum.fromName("flaky-view"), model, true, true, true));
        FlakyExportView.failOnConstruct = false;
    }

    /**
     * Reset singleton.
     *
     * @throws Exception
     *             the exception
     */
    private static void resetSingleton() throws Exception {
        final Field field = ExportViewFactory.class.getDeclaredField("instance");
        field.setAccessible(true);
        field.set(null, null);
    }

    /**
     * The Class TestExportView.
     */
    public static class TestExportView extends BaseExportView {
        /**
         * Instantiates a new test export view.
         */
        public TestExportView() {
        }

        @Override
        public String getMimeType() {
            return "test/type";
        }

        @Override
        protected String getCellEnd() {
            return ",";
        }

        @Override
        protected boolean getAlwaysAppendCellEnd() {
            return true;
        }

        @Override
        protected boolean getAlwaysAppendRowEnd() {
            return true;
        }

        @Override
        protected String escapeColumnValue(final Object value) {
            return String.valueOf(value);
        }
    }

    /**
     * The Class FlakyExportView.
     */
    public static class FlakyExportView extends BaseExportView {
        /** The fail on construct. */
        private static boolean failOnConstruct;

        /**
         * Instantiates a new flaky export view.
         */
        public FlakyExportView() {
            if (failOnConstruct) {
                throw new IllegalStateException("boom");
            }
        }

        @Override
        public String getMimeType() {
            return "flaky/type";
        }

        @Override
        protected String getCellEnd() {
            return ",";
        }

        @Override
        protected boolean getAlwaysAppendCellEnd() {
            return true;
        }

        @Override
        protected boolean getAlwaysAppendRowEnd() {
            return true;
        }

        @Override
        protected String escapeColumnValue(final Object value) {
            return String.valueOf(value);
        }
    }

    /**
     * The Class PrivateCtorExportView.
     */
    public static class PrivateCtorExportView extends BaseExportView {
        /**
         * Instantiates a new private ctor export view.
         */
        private PrivateCtorExportView() {
        }

        @Override
        public String getMimeType() {
            return "private/type";
        }

        @Override
        protected String getCellEnd() {
            return ",";
        }

        @Override
        protected boolean getAlwaysAppendCellEnd() {
            return true;
        }

        @Override
        protected boolean getAlwaysAppendRowEnd() {
            return true;
        }

        @Override
        protected String escapeColumnValue(final Object value) {
            return String.valueOf(value);
        }
    }

    /**
     * The Class AbstractTestExportView.
     */
    public abstract static class AbstractTestExportView extends BaseExportView {

        /**
         * Instantiates a new abstract test export view.
         */
        public AbstractTestExportView() {
        }
    }

    /**
     * Missing optional dependency does not prevent other registrations.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    @ExtendWith(DebugLogging.class)
    void missingOptionalDependencyDoesNotPreventOtherRegistrations() throws Exception {
        resetSingleton();
        final ExportViewFactory factory = ExportViewFactory.getInstance();
        final int before = MediaTypeEnum.getSize();
        factory.registerExportView("missing-library", UnavailableExport.class.getName());
        Assertions.assertNull(MediaTypeEnum.fromName("missing-library"));
        Assertions.assertEquals(before, MediaTypeEnum.getSize());
        Assertions.assertSame(MediaTypeEnum.CSV, MediaTypeEnum.fromIntegerCode(MediaTypeEnum.CSV.getCode()));
    }

    /**
     * The Class UnavailableExport.
     */
    public static class UnavailableExport extends TestExportView {
        static {
            requireOptionalLibrary();
        }

        /**
         * Instantiates a new unavailable export.
         */
        public UnavailableExport() {
        }

        /**
         * Require optional library.
         */
        private static void requireOptionalLibrary() {
            throw new NoClassDefFoundError("Optional export library unavailable");
        }
    }

    /**
     * Base view falls back to property name and omits row suffix.
     */
    @Test
    void baseViewFallsBackToPropertyNameAndOmitsRowSuffix() {
        final TableModel model = new TableModel(TableProperties.getInstance(null), "UTF-8", null);
        final HeaderCell header = new HeaderCell() {
            @Override
            public String getTitle() {
                return null;
            }
        };
        header.setBeanPropertyName("price");
        model.addColumnHeader(header);
        final TestExportView view = new TestExportView();
        view.setParameters(model, true, true, false);
        Assertions.assertEquals("Price,", view.doHeaders());
        Assertions.assertFalse(view.outputPage());
    }
}
