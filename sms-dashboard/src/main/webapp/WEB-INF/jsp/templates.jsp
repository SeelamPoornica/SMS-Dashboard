<%@ include file="fragment/header.jsp" %>
<h1>DLT templates</h1>
<form class="panel filters" method="post" action="${ctx}/admin/templates">
  <input type="hidden" name="csrf" value="${csrf}">
  <label>Name <input name="name" maxlength="120" required></label>
  <label>Header <input name="headerName" maxlength="32" required></label>
  <label>DLT template ID <input name="templateId" maxlength="64" required></label>
  <label class="wide">Body <textarea name="body" rows="3" maxlength="1000"></textarea></label>
  <div><button name="action" value="create">Create template</button></div>
</form>
<div class="scroll"><table>
  <thead><tr><th>Name</th><th>Header</th><th>Template ID</th><th>Body</th><th>State</th><th>Actions</th></tr></thead>
  <tbody>
  <c:forEach var="t" items="${templates}">
    <tr>
      <td>${fn:escapeXml(t.name)}</td><td>${fn:escapeXml(t.headerName)}</td><td>${fn:escapeXml(t.templateId)}</td>
      <td class="wrap">${fn:escapeXml(t.body)}</td><td>${t.active ? 'Active' : 'Inactive'}</td>
      <td>
        <form method="post" action="${ctx}/admin/templates">
          <input type="hidden" name="csrf" value="${csrf}"><input type="hidden" name="id" value="${t.id}">
          <button name="action" value="toggle">${t.active ? 'Deactivate' : 'Activate'}</button>
        </form>
        <form method="post" action="${ctx}/admin/templates" data-confirm="Delete this template?">
          <input type="hidden" name="csrf" value="${csrf}"><input type="hidden" name="id" value="${t.id}">
          <button class="danger" name="action" value="delete">Delete</button>
        </form>
      </td>
    </tr>
  </c:forEach>
  </tbody>
</table></div>
<%@ include file="fragment/footer.jsp" %>
