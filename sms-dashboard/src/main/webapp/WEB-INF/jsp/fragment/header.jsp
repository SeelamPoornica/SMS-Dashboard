<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>SMS Dashboard</title>
  <link rel="stylesheet" href="${ctx}/css/app.css">
</head>
<body>
<c:if test="${not empty user}">
  <header class="top">
    <strong>SMS Dashboard</strong>
    <nav>
      <a href="${ctx}/dashboard">Messages</a>
      <a href="${ctx}/compose">Compose</a>
      <c:if test="${user.admin}">
        <a href="${ctx}/admin/templates">Templates</a>
        <a href="${ctx}/admin/users">Users</a>
      </c:if>
    </nav>
    <form method="post" action="${ctx}/logout">
      <input type="hidden" name="csrf" value="${csrf}">
      <span>${fn:escapeXml(user.username)}</span>
      <button class="ghost">Sign out</button>
    </form>
  </header>
</c:if>
<main>
<c:if test="${not empty flash}">
  <p class="notice" role="status">${fn:escapeXml(flash)}</p>
  <c:remove var="flash" scope="session"/>
</c:if>
<c:if test="${not empty error}"><p class="notice bad" role="alert">${fn:escapeXml(error)}</p></c:if>
