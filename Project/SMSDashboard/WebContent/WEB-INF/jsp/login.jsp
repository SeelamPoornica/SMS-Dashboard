<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/jsp/fragments/taglibs.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Login | SMS Dashboard</title>
<link rel="icon" href="${ctx}/images/logo.svg" type="image/svg+xml">
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body class="login-page">
<form class="login-card" method="post" action="${ctx}/login" autocomplete="on"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
  <img src="${ctx}/images/logo.svg" alt="" width="48" height="48">
  <h1>SMS Dashboard</h1>
  <p class="muted">Sign in to compose, dispatch and monitor SMS traffic.</p>
  <c:if test="${not empty error}"><div class="alert err"><c:out value="${error}"/></div></c:if>
  <label>Username
    <input type="text" name="username" value="<c:out value='${username}'/>" required autofocus maxlength="50">
  </label>
  <label>Password
    <input type="password" name="pwd" required maxlength="255">
  </label>
  <button class="btn primary block" type="submit">Sign in</button>
  <p class="muted small">Demo: admin / admin123 &nbsp;&middot;&nbsp; operator / operator123</p>
</form>
</body>
</html>
