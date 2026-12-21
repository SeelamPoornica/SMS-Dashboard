<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/jsp/fragments/taglibs.jspf" %>
<c:set var="pageTitle" value="Compose SMS"/>
<c:set var="activeNav" value="compose"/>
<%@ include file="/WEB-INF/jsp/fragments/top.jspf" %>

<div class="page-head"><h1>Compose SMS</h1></div>
<c:if test="${not empty errors}">
  <div class="alert err"><ul><c:forEach var="e" items="${errors}"><li><c:out value="${e}"/></li></c:forEach></ul></div>
</c:if>

<form class="card form-grid" method="post" action="${ctx}/compose" id="composeForm"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
  <fieldset class="span2">
    <legend>Mode</legend>
    <label class="inline"><input type="radio" name="mode" value="single" ${form.mode != 'bulk' ? 'checked' : ''}> Single</label>
    <label class="inline"><input type="radio" name="mode" value="bulk" ${form.mode == 'bulk' ? 'checked' : ''}> Bulk</label>
  </fieldset>

  <label class="span2">Recipient phone number(s)
    <textarea name="phones" id="phones" rows="3" required placeholder="Single: 10-digit number. Bulk: separate by comma, space or new line."><c:out value="${form.phones}"/></textarea>
    <small class="muted" id="phoneCount">0 recipient(s)</small>
  </label>

  <label>Center / Convenor
    <input type="text" name="conv_name" maxlength="120" value="<c:out value='${form.conv_name}'/>">
  </label>
  <label>DLT template
    <select id="templateSelect">
      <option value="">- custom / none -</option>
      <c:forEach var="t" items="${templates}">
        <option value="<c:out value='${t.templateId}'/>" data-header="<c:out value='${t.headerName}'/>" data-body="<c:out value='${t.body}'/>" ${form.template_id == t.templateId ? 'selected' : ''}><c:out value="${t.name}"/></option>
      </c:forEach>
    </select>
  </label>
  <label>Sender header (DLT)
    <input type="text" name="header_name" id="header_name" required maxlength="32" value="<c:out value='${form.header_name}'/>">
  </label>
  <label>DLT template ID
    <input type="text" name="template_id" id="template_id" required maxlength="64" value="<c:out value='${form.template_id}'/>">
  </label>
  <label class="span2">Title
    <input type="text" name="title" maxlength="200" value="<c:out value='${form.title}'/>">
  </label>
  <label class="span2">Message
    <textarea name="message" id="message" rows="5" required maxlength="1000"><c:out value="${form.message}"/></textarea>
    <small class="muted"><span id="charCount">0</span> / 1000 characters</small>
  </label>
  <label>Meeting date <input type="text" name="date_meet" maxlength="40" placeholder="optional" value="<c:out value='${form.date_meet}'/>"></label>
  <label>Meeting time <input type="text" name="time_meet" maxlength="40" placeholder="optional" value="<c:out value='${form.time_meet}'/>"></label>
  <label class="span2">Venue <input type="text" name="venue_meet" maxlength="150" placeholder="optional" value="<c:out value='${form.venue_meet}'/>"></label>

  <fieldset class="span2">
    <legend>Dispatch</legend>
    <label class="inline"><input type="radio" name="dispatch" value="now" ${empty form.dispatch or form.dispatch == 'now' ? 'checked' : ''}> Send immediately</label>
    <label class="inline"><input type="radio" name="dispatch" value="queue" ${form.dispatch == 'queue' ? 'checked' : ''}> Queue (background worker)</label>
    <label class="inline"><input type="radio" name="dispatch" value="draft" ${form.dispatch == 'draft' ? 'checked' : ''}> Save as 'not sent'</label>
  </fieldset>

  <div class="actions span2">
    <button class="btn primary" type="submit">Submit</button>
    <a class="btn" href="${ctx}/dashboard">Cancel</a>
  </div>
</form>
<%@ include file="/WEB-INF/jsp/fragments/bottom.jspf" %>
