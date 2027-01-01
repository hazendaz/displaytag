/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.exception;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.displaytag.decorator.DefaultDecoratorFactory;
import org.displaytag.model.RowSorter;
import org.displaytag.properties.TableProperties;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/**
 * Additional coverage tests for exception classes.
 */
class ExceptionCoverageTest {

    /**
     * Instantiates a new exception coverage test.
     */
    ExceptionCoverageTest() {
    }

    /**
     * Test jsp and runtime concrete exceptions.
     */
    @Test
    void testJspAndRuntimeConcreteExceptions() {
        final Throwable cause = new IllegalArgumentException("boom");

        final DecoratorException decoratorException = new DecoratorException(ExceptionCoverageTest.class, "decorator");
        final DecoratorInstantiationException instantiationException = new DecoratorInstantiationException(
                DefaultDecoratorFactory.class, "decorator", cause);
        final MissingAttributeException missingAttributeException = new MissingAttributeException(
                ExceptionCoverageTest.class, new String[] { "a", "b" });
        final ObjectLookupException lookupException = new ObjectLookupException(ExceptionCoverageTest.class, this, "x",
                cause);
        final RuntimeLookupException runtimeLookupException = new RuntimeLookupException(RowSorter.class, "x",
                lookupException);
        final TagStructureException tagStructureException = new TagStructureException(ExceptionCoverageTest.class,
                "column", "table");
        final WrappedRuntimeException wrappedRuntimeException = new WrappedRuntimeException(ExceptionCoverageTest.class,
                cause);
        final TablePropertiesLoadException tablePropertiesLoadException = new TablePropertiesLoadException(
                ExceptionCoverageTest.class, "displaytag.properties", cause);
        final FactoryInstantiationException factoryInstantiationException = new FactoryInstantiationException(
                TableProperties.class, "factory.decorator", "x.Factory", cause);

        Assertions.assertEquals(SeverityEnum.ERROR, decoratorException.getSeverity());
        Assertions.assertEquals(SeverityEnum.ERROR, instantiationException.getSeverity());
        Assertions.assertEquals(SeverityEnum.ERROR, missingAttributeException.getSeverity());
        Assertions.assertEquals(SeverityEnum.WARN, lookupException.getSeverity());
        Assertions.assertEquals(SeverityEnum.ERROR, tagStructureException.getSeverity());
        Assertions.assertEquals(SeverityEnum.WARN, wrappedRuntimeException.getSeverity());
        Assertions.assertEquals(SeverityEnum.ERROR, tablePropertiesLoadException.getSeverity());
        Assertions.assertEquals(SeverityEnum.FATAL, factoryInstantiationException.getSeverity());
        Assertions.assertArrayEquals(new String[] { "a", "b" }, missingAttributeException.getAttributeNames());
        Assertions.assertTrue(runtimeLookupException.getMessage().contains("x"));
        Assertions.assertEquals("debug", SeverityEnum.DEBUG.getSeverity());
    }

    /**
     * Exceptions log their severity during construction.
     */
    @Test
    void exceptionsLogTheirSeverityDuringConstruction() {
        final Logger logger = (Logger) LoggerFactory.getLogger(ExceptionCoverageTest.class);
        final Level original = logger.getLevel();
        final ListAppender<ILoggingEvent> events = new ListAppender<>();
        events.start();
        logger.addAppender(events);
        logger.setLevel(Level.DEBUG);
        try {
            for (final SeverityEnum severity : new SeverityEnum[] { SeverityEnum.DEBUG, SeverityEnum.INFO,
                    SeverityEnum.WARN, SeverityEnum.ERROR }) {
                events.list.clear();
                final RuntimeException cause = new RuntimeException("cause");
                // The superclass calls getSeverity before subclass fields can be assigned.
                final BaseNestableRuntimeException plain = new BaseNestableRuntimeException(getClass(), "plain") {
                    @Override
                    public SeverityEnum getSeverity() {
                        return severity;
                    }
                };
                final BaseNestableRuntimeException nested = new BaseNestableRuntimeException(getClass(), "nested",
                        cause) {
                    @Override
                    public SeverityEnum getSeverity() {
                        return severity;
                    }
                };
                final BaseNestableJspTagException tag = new BaseNestableJspTagException(getClass(), "tag") {
                    @Override
                    public SeverityEnum getSeverity() {
                        return severity;
                    }
                };
                final BaseNestableJspTagException nestedTag = new BaseNestableJspTagException(getClass(), "nestedTag",
                        cause) {
                    @Override
                    public SeverityEnum getSeverity() {
                        return severity;
                    }
                };
                Assertions.assertNull(plain.getCause());
                Assertions.assertNull(tag.getCause());
                Assertions.assertSame(cause, nested.getCause());
                Assertions.assertSame(cause, nestedTag.getCause());
                Assertions.assertTrue(nested.toString().contains("nested"));
                Assertions.assertTrue(nested.toString().contains("cause"));
                Assertions.assertEquals(4, events.list.size());
                for (final ILoggingEvent event : events.list) {
                    Assertions.assertEquals(Level.toLevel(severity.getSeverity()), event.getLevel());
                }
            }
        } finally {
            logger.detachAppender(events);
            logger.setLevel(original);
            events.stop();
        }
    }

    /**
     * Missing bean and cause still produce useful diagnostics.
     */
    @Test
    void missingBeanAndCauseStillProduceUsefulDiagnostics() {
        final ObjectLookupException lookup = new ObjectLookupException(getClass(), null, "amount", null);
        Assertions.assertTrue(lookup.getMessage().contains("amount"));
        Assertions.assertTrue(lookup.getMessage().contains("null"));
        final DecoratorInstantiationException decorator = new DecoratorInstantiationException(
                DefaultDecoratorFactory.class, "CurrencyDecorator", null);
        Assertions.assertTrue(decorator.getMessage().contains("CurrencyDecorator"));
        Assertions.assertNull(decorator.getCause());
    }
}
