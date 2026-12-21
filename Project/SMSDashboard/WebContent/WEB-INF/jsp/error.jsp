<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ include file="/WEB-INF/jsp/fragments/taglibs.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Error | SMS Dashboard</title><link rel="stylesheet" href="${ctx}/css/style.css"></head>
<body class="login-page">
<div class="login-card">
  <h1>Something went wrong</h1>
  <p class="muted">The request could not be completed. Check the Tomcat console log for details (database running? db.properties correct?).</p>
  <a class="btn primary block" href="${ctx}/dashboard">Back to dashboard</a>
</div>
</body></html>
