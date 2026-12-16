(function () {
  "use strict";
  document.querySelectorAll("form[data-confirm]").forEach(function (form) {
    form.addEventListener("submit", function (e) {
      if (!window.confirm(form.dataset.confirm)) e.preventDefault();
    });
  });

  var form = document.getElementById("compose");
  if (!form) return;
  var el = function (id) { return document.getElementById(id); };
  var GSM = "@£$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?¡ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà";
  var EXTENDED = "^{}\\[~]|€";

  function countSms() {
    var text = el("message").value, units = 0, unicode = false;
    for (var i = 0; i < text.length; i++) {
      var ch = text.charAt(i);
      if (EXTENDED.indexOf(ch) >= 0) units += 2;
      else if (GSM.indexOf(ch) >= 0) units += 1;
      else unicode = true;
    }
    if (unicode) units = text.length;
    var single = unicode ? 70 : 160, multi = unicode ? 67 : 153;
    var parts = units === 0 ? 0 : units <= single ? 1 : Math.ceil(units / multi);
    el("smsCount").textContent = units + " characters, " + parts + " SMS part(s)" + (unicode ? " (Unicode)" : "");
  }

  function countRecipients() {
    var seen = new Set(), bad = 0;
    el("recipients").value.split(/[,;\r\n]+/).forEach(function (part) {
      var p = part.replace(/[\s-]/g, "");
      if (!p) return;
      if (/^\d{10}$/.test(p)) seen.add(p); else bad++;
    });
    el("recipientCount").textContent = seen.size + " recipient(s)" + (bad ? ", " + bad + " invalid" : "");
  }

  function applyTemplate(fillBody) {
    var option = el("template").selectedOptions[0];
    var chosen = option.value !== "0";
    el("headerName").readOnly = chosen;
    el("templateId").readOnly = chosen;
    if (!chosen) return;
    el("headerName").value = option.dataset.header;
    el("templateId").value = option.dataset.template;
    if (fillBody) el("message").value = option.dataset.body;
    countSms();
  }

  el("message").addEventListener("input", countSms);
  el("recipients").addEventListener("input", countRecipients);
  el("template").addEventListener("change", function () { applyTemplate(true); });
  applyTemplate(el("message").value === "");
  countSms();
  countRecipients();
})();
