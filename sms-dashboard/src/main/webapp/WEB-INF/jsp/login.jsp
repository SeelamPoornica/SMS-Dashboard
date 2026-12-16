<%@ include file="fragment/header.jsp" %>
<form class="panel narrow" method="post" action="${ctx}/login">
  <h1>Sign in to SMS Dashboard</h1>
  <input type="hidden" name="csrf" value="${csrf}">
  <label>Username <input name="username" required autofocus autocomplete="username"></label>
  <label>Password <input type="password" name="password" required autocomplete="current-password"></label>
  <button>Sign in</button>
</form>
<%@ include file="fragment/footer.jsp" %>
