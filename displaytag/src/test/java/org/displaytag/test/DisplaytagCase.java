/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.test;

import com.meterware.httpunit.HttpUnitOptions;
import com.meterware.servletunit.ServletRunner;

import java.io.File;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Properties;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.Strings;
import org.apache.jasper.servlet.JasperInitializer;
import org.apache.tomcat.InstanceManager;
import org.apache.tomcat.SimpleInstanceManager;
import org.gaul.modernizer_maven_annotations.SuppressModernizer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Base TestCase class for tests.
 */
public abstract class DisplaytagCase {

    /**
     * Context mapped to the test application.
     */
    public static final String CONTEXT = "/context";

    /**
     * logger.
     */
    protected final Logger log = LoggerFactory.getLogger(this.getClass());

    /**
     * HttpUnit ServletRunner.
     */
    protected ServletRunner runner;

    /**
     * Temporary directory used by Jasper for generated JSP files.
     */
    @TempDir
    private Path scratchDirectory;

    /**
     * Instantiates a new displaytag case.
     */
    public DisplaytagCase() {
    }

    /**
     * Runs the test.
     *
     * @throws Exception
     *             any exception thrown during test.
     */
    public abstract void doTest() throws Exception;

    /**
     * Gets the jsp name.
     *
     * @return the jsp name
     */
    public abstract String getJspName();

    /**
     * Gets the jsp url.
     *
     * @param jsp
     *            the jsp
     *
     * @return the jsp url
     */
    protected String getJspUrl(final String jsp) {
        return "http://localhost" + DisplaytagCase.CONTEXT + "/jsps/" + jsp;
    }

    /**
     * Sets the up.
     *
     * @throws Exception
     *             any exception thrown during test.
     */
    @SuppressModernizer
    @BeforeEach
    public void setUp() throws Exception {
        // need to pass a web.xml file to setup servletunit working directory
        final ClassLoader classLoader = this.getClass().getClassLoader();
        final URL webXmlUrl = classLoader.getResource("WEB-INF/web.xml");
        final String path = URLDecoder.decode(webXmlUrl.getFile(), StandardCharsets.UTF_8);

        HttpUnitOptions.setDefaultCharacterSet(StandardCharsets.UTF_8.name());
        System.setProperty("file.encoding", StandardCharsets.UTF_8.name());

        // start servletRunner
        this.runner = new ServletRunner(new File(path), DisplaytagCase.CONTEXT);
        this.runner.getSession(true).getServletContext().setAttribute(InstanceManager.class.getName(),
                new SimpleInstanceManager());

        // Initializer Jasper
        final JasperInitializer jsp = new JasperInitializer();
        jsp.onStartup(null, this.runner.getSession(true).getServletContext());

        final Properties params = new Properties();
        params.put("javaEncoding", StandardCharsets.UTF_8.name());
        params.put("scratchdir", this.scratchDirectory.toAbsolutePath().toString());
        this.runner.registerServlet("*.jsp", "org.apache.jasper.servlet.JspServlet", params);

        this.log.debug("ServletRunner setup OK");
    }

    /**
     * Tear down.
     *
     * @throws Exception
     *             any exception thrown during cleanup.
     */
    @AfterEach
    public void tearDown() throws Exception {
        if (this.runner != null) {
            this.runner.shutDown();
        }
    }

    /**
     * Compare 2 arrays of string ignoring order.
     *
     * @param message
     *            message to output in case of failure
     * @param expected
     *            expected array
     * @param actual
     *            actual array
     */
    public void assertEqualsIgnoreOrder(final String message, final String[] expected, final String[] actual) {
        if (expected.length != actual.length) {
            Assertions.fail(message + " Wrong number of values, expected " + expected.length + " ("
                    + ArrayUtils.toString(expected) + "), actual " + actual.length + " (" + ArrayUtils.toString(actual)
                    + ")");
        }

        outer: for (final String exp : expected) {
            for (final String element : actual) {
                if (Strings.CS.equals(exp, element)) {
                    continue outer;
                }
            }
            Assertions.fail(message + " Expected value \"" + exp + "\" not found in actual array: "
                    + ArrayUtils.toString(actual));
        }
    }
}
