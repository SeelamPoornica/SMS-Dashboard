<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/jsp/fragments/taglibs.jspf" %>
<c:set var="pageTitle" value="DLT Templates"/>
<c:set var="activeNav" value="templates"/>
<%@ include file="/WEB-INF/jsp/fragments/top.jspf" %>

<div class="page-head"><h1>DLT Templates</h1></div>

<form class="card form-grid" method="post" action="${ctx}/templates"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
  <input type="hidden" name="action" value="create">
  <label>Name <input type="text" name="name" required maxlength="120"></label>
  <label>Sender header <input type="text" name="header_name" required maxlength="32" placeholder="e.g. SHARSMS"></label>
  <label>Template ID <input type="text" name="template_id" required maxlength="64"></label>
  <label class="inline"><input type="checkbox" name="active" checked> Active</label>
  <label class="span2">Body <textarea name="body" rows="3" maxlength="1000"></textarea></label>
  <div class="actions span2"><button class="btn primary" type="submit">Add template</button></div>
</form>

<div class="table-wrap card">
<table class="grid">
  <thead><tr><th>ID</th><th>Name</th><th>Header</th><th>Template ID</th><th>Body</th><th>Status</th><th>Actions</th></tr></thead>
  <tbody>
  <c:forEach var="t" items="${templates}">
    <tr>
      <td>${t.id}</td>
      <td><c:out value="${t.name}"/></td>
      <td><c:out value="${t.headerName}"/></td>
      <td><c:out value="${t.templateId}"/></td>
      <td class="content"><div class="clamp"><c:out value="${t.body}"/></div></td>
      <td><span class="badge ${t.active ? 'st-sent' : 'st-not-sent'}">${t.active ? 'active' : 'inactive'}</span></td>
      <td class="row-actions">
        <c:url var="useUrl" value="/compose"><c:param name="templateId" value="${t.templateId}"/></c:url>
        <a class="btn sm" href="<c:out value='${useUrl}'/>">Use</a>
        <form method="post" action="${ctx}/templates"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
          <input type="hidden" name="action" value="toggle"><input type="hidden" name="id" value="${t.id}">
          <input type="hidden" name="active" value="${t.active ? '0' : '1'}">
          <button class="btn sm" type="submit">${t.active ? 'Deactivate' : 'Activate'}</button>
        </form>
        <form method="post" action="${ctx}/templates" data-confirm="Delete this template?"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
          <input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${t.id}">
          <button class="btn sm danger" type="submit">Delete</button>
        </form>
      </td>
    </tr>
  </c:forEach>
  <c:if test="${empty templates}"><tr><td colspan="7" class="empty">No templates yet.</td></tr></c:if>
  </tbody>
</table>
</div>
<%@ include file="/WEB-INF/jsp/fragments/bottom.jspf" %>
