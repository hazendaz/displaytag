/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.test;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;

import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.slf4j.LoggerFactory;

/** Exercise diagnostic rendering and restore the inherited log level after each test. */
public class DebugLogging implements BeforeEachCallback {
    /**
     * Instantiates a new debug logging.
     */
    public DebugLogging() {
    }

    @Override
    public void beforeEach(final ExtensionContext context) {
        final Logger logger = (Logger) LoggerFactory.getLogger("org.displaytag");
        final Level previous = logger.getLevel();
        context.getStore(ExtensionContext.Namespace.create(DebugLogging.class)).put(context.getUniqueId(),
                (AutoCloseable) () -> logger.setLevel(previous));
        logger.setLevel(Level.DEBUG);
    }
}
