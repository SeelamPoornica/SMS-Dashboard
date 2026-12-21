<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/jsp/fragments/taglibs.jspf" %>
<c:set var="pageTitle" value="Users"/>
<c:set var="activeNav" value="users"/>
<%@ include file="/WEB-INF/jsp/fragments/top.jspf" %>

<div class="page-head"><h1>User Accounts</h1></div>

<form class="card form-grid" method="post" action="${ctx}/users" autocomplete="off"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
  <input type="hidden" name="action" value="create">
  <label>Username <input type="text" name="username" required minlength="3" maxlength="50"></label>
  <label>Password <input type="password" name="pwd" required minlength="8" maxlength="255" autocomplete="new-password"></label>
  <label>Phone <input type="text" name="phone" maxlength="25" placeholder="10 digits"></label>
  <label>Center / Convenor <input type="text" name="conv_name" maxlength="120"></label>
  <label>Role
    <select name="application"><option value="operator">operator</option><option value="admin">admin</option></select>
  </label>
  <label>Default template
    <select name="template_id" id="userTemplate">
      <option value="" data-header="">- none -</option>
      <c:forEach var="t" items="${templates}"><option value="<c:out value='${t.templateId}'/>" data-header="<c:out value='${t.headerName}'/>"><c:out value="${t.name}"/></option></c:forEach>
    </select>
  </label>
  <label>Default header <input type="text" name="header_name" id="u_header" maxlength="32"></label>
  <div class="actions span2"><button class="btn primary" type="submit">Create user</button></div>
</form>

<div class="table-wrap card">
<table class="grid">
  <thead><tr><th>Username</th><th>Role</th><th>Phone</th><th>Center</th><th>Header</th><th>Template ID</th><th>Status</th><th>Actions</th></tr></thead>
  <tbody>
  <c:forEach var="u" items="${users}">
    <tr>
      <td><c:out value="${u.username}"/></td>
      <td><c:out value="${u.application}"/></td>
      <td><c:out value="${u.phone}"/></td>
      <td><c:out value="${u.convName}"/></td>
      <td><c:out value="${u.headerName}"/></td>
      <td><c:out value="${u.templateId}"/></td>
      <td><span class="badge ${u.status == 'Y' ? 'st-sent' : 'st-not-sent'}">${u.status == 'Y' ? 'active' : 'disabled'}</span></td>
      <td class="row-actions">
        <c:url var="sendUrl" value="/compose">
          <c:param name="phone" value="${u.phone}"/><c:param name="center" value="${u.convName}"/>
          <c:param name="header" value="${u.headerName}"/><c:param name="templateId" value="${u.templateId}"/>
        </c:url>
        <a class="btn sm primary" href="<c:out value='${sendUrl}'/>">Send SMS</a>
        <form method="post" action="${ctx}/users" class="inline-form"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
          <input type="hidden" name="action" value="reset"><input type="hidden" name="username" value="<c:out value='${u.username}'/>">
          <input type="password" name="pwd" placeholder="new password" minlength="8" required autocomplete="new-password">
          <button class="btn sm" type="submit">Reset</button>
        </form>
        <c:if test="${u.username != sessionScope.user.username}">
          <form method="post" action="${ctx}/users" data-confirm="Delete this account?"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
            <input type="hidden" name="action" value="delete"><input type="hidden" name="username" value="<c:out value='${u.username}'/>">
            <button class="btn sm danger" type="submit">Delete</button>
          </form>
        </c:if>
      </td>
    </tr>
  </c:forEach>
  </tbody>
</table>
</div>
<%@ include file="/WEB-INF/jsp/fragments/bottom.jspf" %>
