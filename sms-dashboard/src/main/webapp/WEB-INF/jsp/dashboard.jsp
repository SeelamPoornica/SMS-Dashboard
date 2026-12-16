<%@ include file="fragment/header.jsp" %>
<c:set var="base" value="${ctx}/dashboard?${fn:escapeXml(qs)}"/>
<h1>Messages</h1>

<section class="cards" aria-label="Filter by status">
  <c:forEach var="e" items="${counts}">
    <c:url var="cardUrl" value="/dashboard"/>
    <a class="card s-${fn:replace(e.key, ' ', '-')} ${(param.status == e.key or (empty param.status and e.key == 'ALL')) ? 'on' : ''}"
       href="${cardUrl}?${fn:escapeXml(cardQs)}<c:if test="${e.key != 'ALL'}">&amp;status=${fn:replace(e.key, ' ', '+')}</c:if>">
      <b>${e.value}</b><span>${e.key}</span>
    </a>
  </c:forEach>
</section>

<form class="panel filters" method="get" action="${ctx}/dashboard">
  <label>From <input type="datetime-local" name="fromTime" value="${fn:escapeXml(fromTime)}"></label>
  <label>To <input type="datetime-local" name="toTime" value="${fn:escapeXml(toTime)}"></label>
  <label>Status
    <select name="status">
      <option value="">Any</option>
      <c:forEach var="s" items="${fn:split('not sent,inqueue,sent,linkfail1,linkfail2,failed,replied', ',')}">
        <option value="${s}" ${param.status == s ? 'selected' : ''}>${s}</option>
      </c:forEach>
    </select>
  </label>
  <label>Center or convenor
    <select name="center">
      <option value="">Any</option>
      <c:forEach var="x" items="${centers}">
        <option value="${fn:escapeXml(x)}" ${param.center == x ? 'selected' : ''}>${fn:escapeXml(x)}</option>
      </c:forEach>
    </select>
  </label>
  <label>Type
    <select name="type">
      <option value="">Any</option>
      <c:forEach var="x" items="${types}">
        <option value="${fn:escapeXml(x)}" ${param.type == x ? 'selected' : ''}>${fn:escapeXml(x)}</option>
      </c:forEach>
    </select>
  </label>
  <label>Search <input name="q" value="${fn:escapeXml(param.q)}" placeholder="Phone, title, message, reply"></label>
  <label>Rows
    <select name="pageSize">
      <c:forEach var="n" items="${fn:split('10,25,50,100', ',')}">
        <option ${pageSize == n ? 'selected' : ''}>${n}</option>
      </c:forEach>
    </select>
  </label>
  <label class="inline"><input type="checkbox" name="repliedOnly" value="1" ${param.repliedOnly == '1' ? 'checked' : ''}> Replied only</label>
  <div class="actions"><button>Apply filters</button> <a href="${ctx}/dashboard">Clear</a></div>
</form>

<div class="toolbar">
  <span>${total} message(s)</span>
  <a class="button ghost" href="${base}&amp;export=csv">Export CSV</a>
  <form method="post" action="${base}&amp;page=${page}" data-confirm="Retry every failed message that matches these filters?">
    <input type="hidden" name="csrf" value="${csrf}">
    <button name="action" value="retryAll">Retry all failed</button>
  </form>
</div>

<div class="scroll">
<table>
  <thead><tr><th>ID</th><th>Date and time</th><th>Recipient</th><th>Center / convenor</th><th>Type and title</th>
    <th>Status</th><th>Retries</th><th>Error</th><th>Reply</th><th>Actions</th></tr></thead>
  <tbody>
  <c:forEach var="m" items="${rows}">
    <tr>
      <td>${m.id}</td>
      <td>${m.dateTimeText}</td>
      <td>${fn:escapeXml(m.phone)}<small>${fn:escapeXml(m.empCode)}</small></td>
      <td>${fn:escapeXml(m.convName)}<small>${fn:escapeXml(m.convenor)}</small></td>
      <td title="${fn:escapeXml(m.message)}">${fn:escapeXml(m.title)}<small>${fn:escapeXml(m.msgType)}</small></td>
      <td><span class="badge s-${fn:replace(m.status, ' ', '-')}">${fn:escapeXml(m.status)}</span></td>
      <td>${m.retryCount}</td>
      <td class="wrap">${fn:escapeXml(m.lastError)}</td>
      <td class="wrap"><c:if test="${m.replied}">${fn:escapeXml(m.replyText)}<small>${m.repliedAtText}</small></c:if></td>
      <td>
        <a class="button ghost btn-sm" href="${ctx}/compose?recipients=${fn:escapeXml(m.phone)}&amp;headerName=${fn:escapeXml(m.headerName)}&amp;templateId=${fn:escapeXml(m.templateId)}&amp;msgType=${fn:escapeXml(m.msgType)}&amp;title=${fn:escapeXml(m.title)}">Message Again</a>
        <c:if test="${m.retryable}">
          <form method="post" action="${base}&amp;page=${page}">
            <input type="hidden" name="csrf" value="${csrf}">
            <input type="hidden" name="id" value="${m.id}">
            <button name="action" value="retry">Retry</button>
          </form>
        </c:if>
        <c:if test="${m.repliable}">
          <details>
            <summary>Record reply</summary>
            <form method="post" action="${base}&amp;page=${page}">
              <input type="hidden" name="csrf" value="${csrf}">
              <input type="hidden" name="id" value="${m.id}">
              <textarea name="replyText" rows="3" maxlength="2000" required aria-label="Reply text">${fn:escapeXml(m.replyText)}</textarea>
              <button name="action" value="reply">Save reply</button>
            </form>
          </details>
        </c:if>
      </td>
    </tr>
  </c:forEach>
  <c:if test="${empty rows}"><tr><td colspan="10">No messages match. Widen the date range or clear the filters.</td></tr></c:if>
  </tbody>
</table>
</div>

<nav class="pager" aria-label="Pages">
  <c:if test="${page > 1}"><a href="${base}&amp;page=${page - 1}">Prev</a></c:if>
  <c:forEach var="p" begin="${first}" end="${last}">
    <a href="${base}&amp;page=${p}" class="${p == page ? 'on' : ''}">${p}</a>
  </c:forEach>
  <c:if test="${page < pages}"><a href="${base}&amp;page=${page + 1}">Next</a></c:if>
  <span>Page ${page} of ${pages}</span>
</nav>

<%@ include file="fragment/footer.jsp" %>
