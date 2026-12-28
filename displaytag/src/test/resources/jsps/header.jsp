<jsp:root version="1.2" xmlns:jsp="http://java.sun.com/JSP/Page"
    xmlns:display="urn:jsptld:http://displaytag.sf.net">
    <jsp:directive.page contentType="text/html; charset=UTF-8"/>
    <html xmlns="http://www.w3.org/1999/xhtml" lang="en">
        <head><title>Custom table headers</title></head>
        <body>
            <jsp:scriptlet><![CDATA[
                request.setAttribute("items", java.util.Arrays.asList(
                    new org.displaytag.test.KnownValueWithId("B"),
                    new org.displaytag.test.KnownValueWithId("A"),
                    new org.displaytag.test.KnownValueWithId("C")));
                request.setAttribute("emptyItems", java.util.Collections.emptyList());
                int evaluations = 0;
            ]]></jsp:scriptlet>
            <display:table name="requestScope.items" id="table" export="true" pagesize="2" sort="list">
                <display:header>
                    <jsp:scriptlet>evaluations++;</jsp:scriptlet>
                    <tr><th rowspan="2">Record</th><th colspan="2">Animals</th></tr>
                    <tr><th>First</th><th>Second</th></tr>
                </display:header>
                <display:column property="id" title="ID" sortable="true"/>
                <display:column property="ant" title="Ant"/>
                <display:column property="bee" title="Bee"/>
                <display:setProperty name="paging.banner.placement" value="bottom"/>
                <display:setProperty name="export.csv.include_header" value="true"/>
            </display:table>
            <p>Evaluations: <jsp:expression>evaluations</jsp:expression></p>
            <display:table name="requestScope.items" id="hidden">
                <display:header><tr><th>Hidden group</th></tr></display:header>
                <display:column property="id" title="Hidden title"/>
                <display:setProperty name="basic.show.header" value="false"/>
            </display:table>
            <display:table name="requestScope.emptyItems" id="emptyTable">
                <display:header><tr><th>Outer group</th></tr></display:header>
                <display:header><tr><th>Inner group</th></tr></display:header>
                <display:column property="id" title="ID"/>
                <display:setProperty name="basic.empty.showtable" value="true"/>
            </display:table>
            <display:table name="requestScope.items" id="plain">
                <display:column property="id" title="Plain"/>
            </display:table>
        </body>
    </html>
</jsp:root>
