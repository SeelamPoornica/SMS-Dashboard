<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/jsp/fragments/taglibs.jspf" %>
<c:set var="pageTitle" value="Dashboard"/>
<c:set var="activeNav" value="dashboard"/>
<%@ include file="/WEB-INF/jsp/fragments/top.jspf" %>
<c:set var="curStatus" value="${empty param.status ? 'ALL' : param.status}"/>

<div class="page-head">
  <h1>SMS Dashboard</h1>
  <a class="btn primary" href="${ctx}/compose">+ Compose SMS</a>
</div>

<div class="status-strip">
  <c:forEach var="e" items="${counts}">
    <a class="chip st-${fn:replace(e.key, ' ', '-')} ${curStatus == e.key ? 'active' : ''}" href="<c:out value='${ctx}${statusLinks[e.key]}'/>">
      <span><c:out value="${e.key}"/></span><b>${e.value}</b>
    </a>
  </c:forEach>
</div>

<form class="card filters" method="get" action="${ctx}/dashboard">
  <label>From <input type="datetime-local" name="fromTime" value="<c:out value='${param.fromTime}'/>"></label>
  <label>To <input type="datetime-local" name="toTime" value="<c:out value='${param.toTime}'/>"></label>
  <label>Status
    <select name="status">
      <option value="">All</option>
      <c:forEach var="e" items="${counts}">
        <c:if test="${e.key != 'ALL'}"><option value="<c:out value='${e.key}'/>" ${param.status == e.key ? 'selected' : ''}><c:out value="${e.key}"/></option></c:if>
      </c:forEach>
    </select>
  </label>
  <label>Center / Convenor
    <select name="center">
      <option value="">All</option>
      <c:forEach var="c" items="${centers}"><option value="<c:out value='${c}'/>" ${param.center == c ? 'selected' : ''}><c:out value="${c}"/></option></c:forEach>
    </select>
  </label>
  <label>Reply
    <select name="reply">
      <option value="">Any</option>
      <option value="replied" ${param.reply == 'replied' ? 'selected' : ''}>Replied</option>
      <option value="unreplied" ${param.reply == 'unreplied' ? 'selected' : ''}>Unreplied</option>
    </select>
  </label>
  <label>Rows
    <select name="size">
      <option value="10" ${param.size == '10' or empty param.size ? 'selected' : ''}>10</option>
      <option value="25" ${param.size == '25' ? 'selected' : ''}>25</option>
      <option value="50" ${param.size == '50' ? 'selected' : ''}>50</option>
    </select>
  </label>
  <label class="grow">Search
    <input type="search" name="q" placeholder="Phone, title, message or reply" value="<c:out value='${param.q}'/>">
  </label>
  <div class="actions">
    <button class="btn primary" type="submit">Apply</button>
    <a class="btn" href="${ctx}/dashboard">Reset</a>
    <a class="btn" href="<c:out value='${ctx}/dashboard?${qsPrefix}export=csv'/>">Export CSV</a>
  </div>
</form>

<div class="toolbar">
  <span class="muted">${total} message(s) match</span>
  <form method="post" action="${ctx}/dashboard" data-confirm="Retry ALL failed / unsent messages? Already-sent numbers are never resent."><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
    <input type="hidden" name="action" value="retryAll">
    <input type="hidden" name="back" value="<c:out value='${backQs}'/>">
    <button class="btn warn" type="submit">&#8635; Retry All Failed</button>
  </form>
</div>

<div class="table-wrap card">
<table class="grid">
  <thead>
    <tr><th>ID</th><th>Date / Time</th><th>Recipient</th><th>Center</th><th>Type &amp; Content</th><th>Status</th><th>Retries</th><th>Error</th><th>Reply</th><th>Actions</th></tr>
  </thead>
  <tbody>
  <c:forEach var="r" items="${rows}">
    <tr>
      <td>#${r.id}</td>
      <td class="nowrap"><fmt:formatDate value="${r.dateTime}" pattern="dd MMM yyyy"/><br><small class="muted"><fmt:formatDate value="${r.dateTime}" pattern="HH:mm:ss"/></small></td>
      <td class="nowrap"><c:out value="${r.phone}"/>
        <c:if test="${r.bulk}"><br><small class="muted"><c:out value="${bulkSummary[r.id]}"/></small></c:if></td>
      <td><c:out value="${r.convName}"/></td>
      <td class="content">
        <span class="tag ${r.bulk ? 'bulk' : 'single'}"><c:out value="${r.msgType}"/></span>
        <b><c:out value="${r.title}"/></b>
        <div class="clamp" title="<c:out value='${r.messageBody}'/>"><c:out value="${r.messageBody}"/></div>
        <small class="muted"><c:out value="${r.headerName}"/> &middot; <c:out value="${r.templateId}"/></small>
      </td>
      <td><span class="badge st-${fn:replace(r.status, ' ', '-')}"><c:out value="${r.status}"/></span></td>
      <td class="center">${r.retryCount}</td>
      <td class="err-text"><c:out value="${r.lastError}"/></td>
      <td class="reply">
        <c:choose>
          <c:when test="${r.replied}">
            <span class="badge st-replied">replied</span>
            <div><c:out value="${r.replyText}"/></div>
            <small class="muted"><fmt:formatDate value="${r.repliedAt}" pattern="dd MMM HH:mm"/></small>
          </c:when>
          <c:otherwise><span class="muted">&mdash;</span></c:otherwise>
        </c:choose>
      </td>
      <td class="row-actions">
        <c:if test="${r.failed}">
          <form method="post" action="${ctx}/dashboard"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
            <input type="hidden" name="action" value="retry"><input type="hidden" name="id" value="${r.id}">
            <input type="hidden" name="back" value="<c:out value='${backQs}'/>">
            <button class="btn sm warn" type="submit">Retry</button>
          </form>
        </c:if>
        <button class="btn sm" type="button" data-reply-id="${r.id}" data-reply-phone="<c:out value='${r.phone}'/>" data-reply-text="<c:out value='${r.replyText}'/>">Log Reply</button>
        <c:choose>
          <c:when test="${r.bulk}">
            <c:url var="reuseUrl" value="/compose"><c:param name="reuseId" value="${r.id}"/></c:url>
          </c:when>
          <c:otherwise>
            <c:url var="reuseUrl" value="/compose">
              <c:param name="phone" value="${r.phone}"/><c:param name="center" value="${r.convName}"/>
              <c:param name="header" value="${r.headerName}"/><c:param name="templateId" value="${r.templateId}"/>
              <c:param name="message" value="${r.messageBody}"/><c:param name="title" value="${r.title}"/>
            </c:url>
          </c:otherwise>
        </c:choose>
        <a class="btn sm" href="<c:out value='${reuseUrl}'/>">Reuse</a>
      </td>
    </tr>
  </c:forEach>
  <c:if test="${empty rows}"><tr><td colspan="10" class="empty">No messages found for the selected filters.</td></tr></c:if>
  </tbody>
</table>
</div>

<div class="pager">
  <c:if test="${pageNo > 1}"><a class="btn sm" href="<c:out value='${ctx}/dashboard?${qsPrefix}page=${pageNo - 1}'/>">&lsaquo; Prev</a></c:if>
  <span>Page ${pageNo} of ${pages}</span>
  <c:if test="${pageNo < pages}"><a class="btn sm" href="<c:out value='${ctx}/dashboard?${qsPrefix}page=${pageNo + 1}'/>">Next &rsaquo;</a></c:if>
</div>

<dialog id="replyModal">
  <form method="post" action="${ctx}/dashboard"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
    <h2>Log Reply <small id="replyTitle" class="muted"></small></h2>
    <input type="hidden" name="action" value="logReply">
    <input type="hidden" name="id" value="">
    <input type="hidden" name="back" value="<c:out value='${backQs}'/>">
    <label>Reply text
      <textarea name="replyText" rows="4" required maxlength="1000"></textarea>
    </label>
    <div class="actions">
      <button class="btn primary" type="submit">Save reply</button>
      <button class="btn" type="button" data-close>Cancel</button>
    </div>
  </form>
</dialog>
<%@ include file="/WEB-INF/jsp/fragments/bottom.jspf" %>
