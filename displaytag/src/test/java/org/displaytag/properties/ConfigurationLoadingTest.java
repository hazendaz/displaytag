/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2027 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.properties;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;

import jakarta.servlet.jsp.PageContext;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.ResourceBundle;

import org.displaytag.exception.TablePropertiesLoadException;
import org.displaytag.localization.I18nJstlAdapter;
import org.displaytag.localization.I18nResourceProvider;
import org.displaytag.localization.LocaleResolver;
import org.displaytag.test.DebugLogging;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockPageContext;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * The Class ConfigurationLoadingTest.
 */
class ConfigurationLoadingTest {

    /** The resources. */
    @TempDir
    Path resources;

    /**
     * Instantiates a new configuration loading test.
     */
    ConfigurationLoadingTest() {
    }

    // Each web application has its own configuration and static resolver cache.
    /**
     * The Class ApplicationLoader.
     */
    private static class ApplicationLoader extends URLClassLoader {
        /**
         * Instantiates a new application loader.
         *
         * @param resources
         *            the resources
         *
         * @throws IOException
         *             the io exception
         */
        ApplicationLoader(final Path resources) throws IOException {
            super(new URL[] { resources.toUri().toURL(),
                    TableProperties.class.getProtectionDomain().getCodeSource().getLocation() },
                    TableProperties.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(final String name, final boolean resolve) throws ClassNotFoundException {
            if (TableProperties.class.getName().equals(name)) {
                final Class<?> loaded = findLoadedClass(name);
                return loaded == null ? findClass(name) : loaded;
            }
            return super.loadClass(name, resolve);
        }

        @Override
        public URL getResource(final String name) {
            if (name.startsWith("displaytag") && name.endsWith(".properties")) {
                return findResource(name);
            }
            return super.getResource(name);
        }

        @Override
        public void close() throws IOException {
            ResourceBundle.clearCache(this);
            super.close();
        }

        /**
         * Configuration.
         *
         * @return the class
         *
         * @throws ClassNotFoundException
         *             the class not found exception
         */
        Class<?> configuration() throws ClassNotFoundException {
            return loadClass(TableProperties.class.getName());
        }

        /**
         * Properties.
         *
         * @return the object
         *
         * @throws ReflectiveOperationException
         *             the reflective operation exception
         */
        Object properties() throws ReflectiveOperationException {
            return configuration().getMethod("getInstance", PageContext.class).invoke(null, (Object) null);
        }
    }

    /**
     * Application resolver overrides default and invalid resolver falls back.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void applicationResolverOverridesDefaultAndInvalidResolverFallsBack() throws Exception {
        for (final String name : new String[] { I18nJstlAdapter.class.getName(), "missing.Resolver" }) {
            Files.writeString(resources.resolve("displaytag.properties"), "locale.resolver=" + name);
            try (ApplicationLoader loader = new ApplicationLoader(resources)) {
                final LocaleResolver resolver = (LocaleResolver) loader.configuration()
                        .getMethod("getLocaleResolverInstance").invoke(null);
                if (name.equals(I18nJstlAdapter.class.getName())) {
                    Assertions.assertInstanceOf(I18nJstlAdapter.class, resolver);
                } else {
                    final MockPageContext page = new MockPageContext();
                    Assertions.assertEquals(page.getRequest().getLocale(), resolver.resolveLocale(page));
                }
            }
        }
    }

    /**
     * Missing optional bundle leaves built in settings available.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    @ExtendWith(DebugLogging.class)
    void missingOptionalBundleLeavesBuiltInSettingsAvailable() throws Exception {
        final Thread thread = Thread.currentThread();
        final ClassLoader original = thread.getContextClassLoader();
        try (ApplicationLoader loader = new ApplicationLoader(resources)) {
            thread.setContextClassLoader(loader);
            final Object properties = loader.properties();
            Assertions.assertEquals("table", loader.configuration().getMethod("getCssTable").invoke(properties));
        } finally {
            thread.setContextClassLoader(original);
        }
    }

    /**
     * Missing or unreadable built in configuration fails with cause.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void missingOrUnreadableBuiltInConfigurationFailsWithCause() throws Exception {
        for (final boolean missing : new boolean[] { true, false }) {
            try (ApplicationLoader loader = new ApplicationLoader(resources) {
                @Override
                public InputStream getResourceAsStream(final String name) {
                    if (!"org/displaytag/properties/displaytag.properties".equals(name)) {
                        return super.getResourceAsStream(name);
                    }
                    return missing ? null : new InputStream() {
                        @Override
                        public int read() throws IOException {
                            throw new IOException("Read failed");
                        }
                    };
                }
            }) {
                final InvocationTargetException error = Assertions.assertThrows(InvocationTargetException.class,
                        loader::properties);
                final TablePropertiesLoadException cause = Assertions
                        .assertInstanceOf(TablePropertiesLoadException.class, error.getCause());
                if (missing) {
                    Assertions.assertNull(cause.getCause());
                } else {
                    Assertions.assertInstanceOf(IOException.class, cause.getCause());
                }
            }
        }
    }

    /**
     * Quiet application without overrides resolves request locale and default provider.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void quietApplicationWithoutOverridesResolvesRequestLocaleAndDefaultProvider() throws Exception {
        final Thread thread = Thread.currentThread();
        final ClassLoader original = thread.getContextClassLoader();
        final Logger logger = (Logger) LoggerFactory.getLogger(TableProperties.class);
        final Level level = logger.getLevel();
        try (ApplicationLoader loader = new ApplicationLoader(resources)) {
            logger.setLevel(Level.WARN);
            thread.setContextClassLoader(loader);
            final Class<?> config = loader.configuration();
            final LocaleResolver resolver = (LocaleResolver) config.getMethod("getLocaleResolverInstance").invoke(null);
            final MockPageContext page = new MockPageContext();
            Assertions.assertEquals(page.getRequest().getLocale(), resolver.resolveLocale(page));
            final Object properties = loader.properties();
            Assertions.assertInstanceOf(I18nJstlAdapter.class,
                    config.getMethod("geResourceProvider").invoke(properties));
            ReflectionTestUtils.setField(config, "resourceProvider", null);
            ReflectionTestUtils.setField(properties, "properties", new Properties());
            final I18nResourceProvider fallback = (I18nResourceProvider) config.getMethod("geResourceProvider")
                    .invoke(properties);
            Assertions.assertNull(fallback.getResource("title", "name", null, page));
        } finally {
            logger.setLevel(level);
            thread.setContextClassLoader(original);
        }
    }
}
