document.addEventListener('DOMContentLoaded', function () {
  // auto-hide success flash
  document.querySelectorAll('.alert[data-autohide]').forEach(function (el) {
    setTimeout(function () { el.classList.add('hide'); }, 6000);
  });

  // confirm dialogs for destructive / bulk forms
  document.querySelectorAll('form[data-confirm]').forEach(function (f) {
    f.addEventListener('submit', function (e) { if (!confirm(f.dataset.confirm)) e.preventDefault(); });
  });

  // dashboard: Log Reply modal
  var modal = document.getElementById('replyModal');
  if (modal) {
    document.querySelectorAll('[data-reply-id]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        modal.querySelector('input[name=id]').value = btn.dataset.replyId;
        modal.querySelector('#replyTitle').textContent = '#' + btn.dataset.replyId + ' \u00b7 ' + btn.dataset.replyPhone;
        modal.querySelector('textarea').value = btn.dataset.replyText || '';
        modal.showModal();
      });
    });
    modal.querySelectorAll('[data-close]').forEach(function (b) { b.addEventListener('click', function () { modal.close(); }); });
  }

  // compose: template picker, recipient counter, character counter
  var sel = document.getElementById('templateSelect');
  var msg = document.getElementById('message');
  var phones = document.getElementById('phones');
  if (sel) {
    sel.addEventListener('change', function () {
      var opt = sel.options[sel.selectedIndex];
      document.getElementById('template_id').value = sel.value;
      if (sel.value) {
        document.getElementById('header_name').value = opt.dataset.header || '';
        if (opt.dataset.body) msg.value = opt.dataset.body;
        updateCounts();
      }
    });
    document.getElementById('template_id').addEventListener('input', function () {
      sel.value = ''; // custom template id typed
    });
  }
  function updateCounts() {
    if (msg) document.getElementById('charCount').textContent = msg.value.length;
    if (phones) {
      var bulk = document.querySelector('input[name=mode][value=bulk]').checked;
      var parts = bulk ? phones.value.split(/[\s,;]+/).filter(Boolean) : (phones.value.replace(/\D/g, '') ? [1] : []);
      var n = bulk ? new Set(parts.map(function (p) { return p.replace(/\D/g, ''); }).filter(Boolean)).size : parts.length;
      document.getElementById('phoneCount').textContent = n + ' recipient(s)';
    }
  }
  if (msg) msg.addEventListener('input', updateCounts);
  if (phones) {
    phones.addEventListener('input', updateCounts);
    document.querySelectorAll('input[name=mode]').forEach(function (r) { r.addEventListener('change', updateCounts); });
  }
  updateCounts();

  // users: choosing a default template fills the header
  var ut = document.getElementById('userTemplate');
  if (ut) {
    ut.addEventListener('change', function () {
      document.getElementById('u_header').value = ut.options[ut.selectedIndex].dataset.header || '';
    });
  }
});
