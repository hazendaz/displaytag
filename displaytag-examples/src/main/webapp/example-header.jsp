<jsp:root version="2.0" xmlns:jsp="http://java.sun.com/JSP/Page"
  xmlns:tags="urn:jsptagdir:/WEB-INF/tags/project" xmlns:display="urn:jsptld:http://displaytag.sf.net">
  <jsp:directive.page contentType="text/html; charset=UTF-8"/>
  <jsp:scriptlet>
    if (session.getAttribute("directory") == null) {
      session.setAttribute("directory", new org.displaytag.sample.TestList(10, false));
    }
  </jsp:scriptlet>
  <tags:page>
    <h1>Multiple header rows</h1>
    <p>
      The first row groups the four columns into two pairs. Click a column title in the
      second row to sort the directory, or export the table to see just the data columns.
    </p>
    <display:table name="sessionScope.directory" pagesize="5" sort="list" export="true">
      <display:header>
        <tr>
          <th colspan="2">Account</th>
          <th colspan="2">Contact details</th>
        </tr>
      </display:header>
      <display:column property="id" title="ID" sortable="true"/>
      <display:column property="status" title="Status" sortable="true"/>
      <display:column property="name" title="Name" sortable="true"/>
      <display:column property="email" title="Email" sortable="true"/>
    </display:table>
    <p>
      Supply one or more complete rows inside <code>display:header</code>.
      Displaytag adds them above the generated column titles in the same <code>thead</code>.
    </p>
    <tags:code><![CDATA[
<display:table name="sessionScope.directory" pagesize="5" sort="list" export="true">
  <display:header>
    <tr>
      <th colspan="2">Account</th>
      <th colspan="2">Contact details</th>
    </tr>
  </display:header>
  <display:column property="id" title="ID" sortable="true"/>
  <display:column property="status" title="Status" sortable="true"/>
  <display:column property="name" title="Name" sortable="true"/>
  <display:column property="email" title="Email" sortable="true"/>
</display:table>
    ]]></tags:code>
  </tags:page>
</jsp:root>
