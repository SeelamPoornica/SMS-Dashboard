<%@ include file="fragment/header.jsp" %>
<h1>Compose SMS</h1>

<form class="panel compose" id="compose" method="post" action="${ctx}/compose">
  <input type="hidden" name="csrf" value="${csrf}">
  
  <fieldset class="wide">
    <legend>Dispatch Mode</legend>
    <label class="inline">
      <input type="radio" name="mode" value="single" checked onclick="switchMode('single')"> Single Recipient (10 digits)
    </label>
    <label class="inline">
      <input type="radio" name="mode" value="bulk" onclick="switchMode('bulk')"> Bulk Campaign
    </label>
  </fieldset>

  <div id="singleBox" class="wide">
    <label>Recipient Phone (10 digits)
      <input type="tel" name="singleRecipient" id="singleRecipient" pattern="[0-9]{10}" maxlength="10" placeholder="e.g. 9876543210" value="${fn:escapeXml(param.recipients)}">
    </label>
  </div>

  <div id="bulkBox" class="wide" style="display:none;">
    <label>Recipients List (10-digit numbers separated by commas or new lines)
      <textarea name="bulkRecipients" id="bulkRecipients" rows="4" placeholder="e.g. 9876543210, 9123456789">${fn:escapeXml(param.recipients)}</textarea>
    </label>
  </div>

  <label>DLT Template Preset
    <select name="template" id="template" onchange="applyTemplate(this)">
      <option value="0">Manual / Custom ID</option>
      <c:forEach var="t" items="${templates}">
        <option value="${t.id}" data-header="${fn:escapeXml(t.headerName)}" data-template="${fn:escapeXml(t.templateId)}" data-body="${fn:escapeXml(t.body)}"
                ${(empty param.template ? user.templateId == t.templateId : param.template == t.id) ? 'selected' : ''}>
          ${fn:escapeXml(t.name)}
        </option>
      </c:forEach>
    </select>
  </label>
  
  <label>Header / Sender ID 
    <input name="headerName" id="headerName" maxlength="32" required value="${fn:escapeXml(empty param.headerName ? user.headerName : param.headerName)}">
  </label>
  
  <label>DLT Template ID 
    <input name="templateId" id="templateId" maxlength="64" required value="${fn:escapeXml(empty param.templateId ? user.templateId : param.templateId)}">
  </label>
  
  <label class="wide">Message
    <textarea name="message" id="message" rows="5" maxlength="1000" required>${fn:escapeXml(param.message)}</textarea>
  </label>

  <label>Message type <input name="msgType" maxlength="50" value="${fn:escapeXml(param.msgType)}"></label>
  <label>Title <input name="title" maxlength="200" value="${fn:escapeXml(param.title)}"></label>
  <label>Title label <input name="titleLabel" maxlength="150" value="${fn:escapeXml(param.titleLabel)}"></label>
  <label>Center <input name="convName" maxlength="120" value="${fn:escapeXml(param.convName)}"></label>
  <label>Convenor <input name="convenor" maxlength="120" value="${fn:escapeXml(param.convenor)}"></label>
  <label>Employee code <input name="empCode" maxlength="50" value="${fn:escapeXml(param.empCode)}"></label>
  <label>Meeting date <input type="date" name="dateMeet" value="${fn:escapeXml(param.dateMeet)}"></label>
  <label>Meeting time <input type="time" name="timeMeet" value="${fn:escapeXml(param.timeMeet)}"></label>
  <label>Venue <input name="venueMeet" maxlength="150" value="${fn:escapeXml(param.venueMeet)}"></label>

  <fieldset class="wide">
    <legend>Delivery Options</legend>
    <label class="inline">
      <input type="radio" name="delivery" value="now" ${param.delivery == 'now' ? 'checked' : ''}> ⚡ Send Immediately
    </label>
    <label class="inline">
      <input type="radio" name="delivery" value="queue" ${param.delivery != 'now' ? 'checked' : ''}> 🕒 Queue in Background
    </label>
  </fieldset>
  
  <div class="wide">
    <button class="btn-primary">Send SMS</button>
  </div>
</form>

<script>
function switchMode(m) {
  document.getElementById('singleBox').style.display = m === 'single' ? 'block' : 'none';
  document.getElementById('bulkBox').style.display = m === 'bulk' ? 'block' : 'none';
}

function applyTemplate(s) {
  var o = s.options[s.selectedIndex];
  if (o.value !== "0") {
    document.getElementById('headerName').value = o.getAttribute('data-header') || '';
    document.getElementById('templateId').value = o.getAttribute('data-template') || '';
    document.getElementById('message').value = o.getAttribute('data-body') || '';
  }
}
</script>

<%@ include file="fragment/footer.jsp" %>
