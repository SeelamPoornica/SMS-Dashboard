<%@ include file="fragment/header.jsp" %>
<h1>Users and sender profiles</h1>

<form class="panel filters" method="post" action="${ctx}/admin/users">
  <input type="hidden" name="csrf" value="${csrf}">
  <label>Username <input name="username" maxlength="50" required></label>
  <label>Phone Number <input name="phone" maxlength="25" placeholder="10-digit mobile number"></label>
  <label>Password <input type="password" name="password" minlength="8" required autocomplete="new-password"></label>
  <label>Role 
    <select name="role">
      <option value="user">user</option>
      <option value="admin">admin</option>
    </select>
  </label>
  <label>Default header <input name="headerName" maxlength="32"></label>
  <label>Default template ID <input name="templateId" maxlength="64"></label>
  <div><button name="action" value="create">Create user</button></div>
</form>

<div class="scroll">
  <table>
    <thead>
      <tr>
        <th>Username</th>
        <th>Phone</th>
        <th>Role</th>
        <th>Header</th>
        <th>Template ID</th>
        <th>Direct Action</th>
        <th>Reset password</th>
        <th>Delete</th>
      </tr>
    </thead>
    <tbody>
      <c:forEach var="u" items="${users}">
        <tr>
          <td>${fn:escapeXml(u.username)}</td>
          <td>${fn:escapeXml(u.phone)}</td>
          <td>${fn:escapeXml(u.application)}</td>
          <td>${fn:escapeXml(u.headerName)}</td>
          <td>${fn:escapeXml(u.templateId)}</td>
          <td>
            <c:if test="${not empty u.phone}">
              <a class="button ghost btn-sm" href="${ctx}/compose?recipients=${fn:escapeXml(u.phone)}&amp;headerName=${fn:escapeXml(u.headerName)}&amp;templateId=${fn:escapeXml(u.templateId)}">Send SMS</a>
            </c:if>
          </td>
          <td>
            <form class="row" method="post" action="${ctx}/admin/users">
              <input type="hidden" name="csrf" value="${csrf}">
              <input type="hidden" name="username" value="${fn:escapeXml(u.username)}">
              <input type="password" name="password" minlength="8" required aria-label="New password" autocomplete="new-password">
              <button name="action" value="reset">Reset</button>
            </form>
          </td>
          <td>
            <c:if test="${u.username != user.username}">
              <form method="post" action="${ctx}/admin/users" data-confirm="Delete this user?">
                <input type="hidden" name="csrf" value="${csrf}">
                <input type="hidden" name="username" value="${fn:escapeXml(u.username)}">
                <button class="danger" name="action" value="delete">Delete</button>
              </form>
            </c:if>
          </td>
        </tr>
      </c:forEach>
    </tbody>
  </table>
</div>

<%@ include file="fragment/footer.jsp" %>

