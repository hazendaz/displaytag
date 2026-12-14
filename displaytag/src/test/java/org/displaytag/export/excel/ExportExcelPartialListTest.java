/*
 * SPDX-License-Identifier: MIT
 * See LICENSE file for details.
 *
 * Copyright 2002-2026 Fabrizio Giustina, the Displaytag team
 */
package org.displaytag.export.excel;

import com.meterware.httpunit.GetMethodWebRequest;
import com.meterware.httpunit.HttpUnitOptions;
import com.meterware.httpunit.WebRequest;
import com.meterware.httpunit.WebResponse;
import com.meterware.servletunit.ServletRunner;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import org.apache.jasper.servlet.JasperInitializer;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.tomcat.InstanceManager;
import org.apache.tomcat.SimpleInstanceManager;
import org.displaytag.export.ExportViewFactory;
import org.displaytag.properties.MediaTypeEnum;
import org.displaytag.properties.TableProperties;
import org.displaytag.tags.TableTagParameters;
import org.displaytag.util.ParamEncoder;
import org.gaul.modernizer_maven_annotations.SuppressModernizer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Test that even if we use partial lists for external sorting and paging still all the records get exported.
 */
class ExportExcelPartialListTest {

    /**
     * logger.
     */
    protected final Logger log = LoggerFactory.getLogger(this.getClass());

    /**
     * HttpUnit ServletRunner.
     */
    protected ServletRunner runner;

    /**
     * Context mapped to the test application.
     */
    public static final String CONTEXT = "/context";

    /**
     * Instantiates a new export excel partial list test.
     */
    ExportExcelPartialListTest() {
    }

    /**
     * Gets the jsp url.
     *
     * @param jsp
     *            the jsp
     *
     * @return the jsp url
     */
    protected String getJspUrl(final String jsp) {
        return "http://localhost" + ExportExcelPartialListTest.CONTEXT + "/jsps/" + jsp;
    }

    /**
     * Sets the up.
     *
     * @throws Exception
     *             e
     */
    @SuppressModernizer
    @BeforeEach
    void setUp() throws Exception {
        // need to pass a web.xml file to setup servletunit working directory
        final ClassLoader classLoader = this.getClass().getClassLoader();
        final URL webXmlUrl = classLoader.getResource("WEB-INF/web.xml");
        final String path = URLDecoder.decode(webXmlUrl.getFile(), StandardCharsets.UTF_8);

        HttpUnitOptions.setDefaultCharacterSet(StandardCharsets.UTF_8.name());
        System.setProperty("file.encoding", StandardCharsets.UTF_8.name());

        // start servletRunner
        this.runner = new ServletRunner(new File(path), ExportExcelPartialListTest.CONTEXT);
        this.runner.getSession(true).getServletContext().setAttribute(InstanceManager.class.getName(),
                new SimpleInstanceManager());

        // Initializer Jasper
        final JasperInitializer jsp = new JasperInitializer();
        jsp.onStartup(null, this.runner.getSession(true).getServletContext());

        final Properties params = new Properties();
        params.put("javaEncoding", StandardCharsets.UTF_8.name());
        params.put("scratchdir", "target");
        this.runner.registerServlet("*.jsp", "org.apache.jasper.servlet.JspServlet", params);

        this.log.debug("ServletRunner setup OK");

    }

    /**
     * Tear down.
     *
     * @throws Exception
     *             e
     */
    @AfterEach
    void tearDown() throws Exception {
        // shutdown servlet engine
        TableProperties.clearProperties();
        this.runner.shutDown();
    }

    /**
     * Test for content disposition and filename. jspName jsp name, with full path
     *
     * @throws Exception
     *             any exception thrown during test.
     */
    @Test
    void doDefaultTest() throws Exception {
        final byte[] res = this.runPage("exportExcelPartialList.jsp");
        final Path f = Files.createTempFile("exporttest", ".xls");
        try (OutputStream fw = Files.newOutputStream(f)) {
            fw.write(res);
        }

        final InputStream istr = Files.newInputStream(f);
        final Workbook wb = new HSSFWorkbook(istr);

        final Sheet sh = wb.getSheetAt(0);
        Assertions.assertNotNull(sh.getRow(4), "Not all rows have been exported");
        Assertions.assertEquals("bee", sh.getRow(4).getCell(0).getStringCellValue());
        wb.close();
    }

    /**
     * Run page.
     *
     * @param jspPage
     *            the jsp page
     *
     * @return the byte[]
     *
     * @throws Exception
     *             the exception
     */
    public byte[] runPage(final String jspPage) throws Exception {

        final ParamEncoder encoder = new ParamEncoder("table");
        final String mediaParameter = encoder.encodeParameterName(TableTagParameters.PARAMETER_EXPORTTYPE);
        final WebRequest request = new GetMethodWebRequest(this.getJspUrl(jspPage));

        // this will force media type initialization
        final ExportViewFactory evf = ExportViewFactory.getInstance();
        evf.registerExportView("excel", "org.displaytag.export.excel.ExcelHssfView");
        final MediaTypeEnum excelMedia = MediaTypeEnum.EXCEL;
        Assertions.assertNotNull(excelMedia, "Excel export view not correctly registered.");
        request.setParameter(mediaParameter, Integer.toString(excelMedia.getCode()));

        final WebResponse response = this.runner.getResponse(request);

        // we are really testing an xml output?
        Assertions.assertEquals("application/vnd.ms-excel", response.getContentType(),
                "Expected a different content type.");

        final InputStream stream = response.getInputStream();
        final byte[] result = new byte[9000];
        stream.read(result);
        return result;
    }

}
