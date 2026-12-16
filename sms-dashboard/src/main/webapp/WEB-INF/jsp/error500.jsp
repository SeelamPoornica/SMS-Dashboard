<%@ page contentType="text/html; charset=UTF-8" isErrorPage="true" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Something went wrong</title><link rel="stylesheet" href="${pageContext.request.contextPath}/css/app.css"></head>
<body><main><div class="panel narrow">
  <h1>Something went wrong</h1>
  <p>Check the Tomcat log. The usual cause is MySQL being down or wrong settings in db.properties.</p>
  <a href="${pageContext.request.contextPath}/dashboard">Go to dashboard</a>
</div></main></body>
</html>
