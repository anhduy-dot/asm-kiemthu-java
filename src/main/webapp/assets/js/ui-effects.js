/* =====================================================================
   Hiệu ứng giao diện dùng chung (đi kèm assets/css/ui-effects.css)
   - Toast cho thông báo flash            - Hộp xác nhận cho form [data-confirm]
   - Nút "đang xử lý" + chặn bấm 2 lần     - Thanh tiến trình khi chuyển trang
   - Tooltip cho [data-tip]                - Đếm số cho [data-count]
   - Lời chào theo giờ cho [data-greeting], ngày hôm nay cho [data-today]
   Trang vẫn dùng bình thường nếu file này không tải được.
   ===================================================================== */
(function () {
  'use strict';
  var reduceMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var SKIP_KEY = 'ui-skip-enter';

  function el(tag, cls, text) {
    var e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text != null) e.textContent = text;
    return e;
  }
  function svg(paths) {
    return '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.4" '
      + 'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + paths + '</svg>';
  }
  var ICON = {
    success: svg('<path d="M20 6 9 17l-5-5"/>'),
    error: svg('<path d="M18 6 6 18"/><path d="M6 6l12 12"/>'),
    close: svg('<path d="M18 6 6 18"/><path d="M6 6l12 12"/>'),
    danger: '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/><path d="M10 11v6"/><path d="M14 11v6"/></svg>',
    ok: '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="m8 12 3 3 5-6"/></svg>',
    info: '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 8h.01"/><path d="M11 12h1v5h1"/></svg>'
  };

  /* ---------- Toast ---------- */
  var toastBox;
  function toast(message, type) {
    if (!toastBox) {
      toastBox = el('div');
      toastBox.id = 'ui-toasts';
      toastBox.setAttribute('aria-live', 'polite');
      document.body.appendChild(toastBox);
    }
    type = type === 'error' ? 'error' : 'success';
    var life = type === 'error' ? 7000 : 4500;
    var t = el('div', 'ui-toast ui-toast--' + type);
    t.setAttribute('role', type === 'error' ? 'alert' : 'status');
    t.style.setProperty('--ui-life', life + 'ms');
    var icon = el('span', 'ui-toast__icon'); icon.innerHTML = ICON[type];
    var msg = el('div', 'ui-toast__msg', message);          // textContent → an toàn XSS
    var close = el('button', 'ui-toast__close'); close.type = 'button';
    close.setAttribute('aria-label', 'Đóng thông báo'); close.setAttribute('data-static', '');
    close.innerHTML = ICON.close;
    var bar = el('span', 'ui-toast__bar');
    t.append(icon, msg, close, bar);
    toastBox.appendChild(t);

    var remaining = life, started = Date.now(), timer;
    function dismiss() {
      clearTimeout(timer);
      if (t.classList.contains('leaving')) return;
      t.classList.add('leaving');
      setTimeout(function () { t.remove(); }, reduceMotion ? 0 : 160);
    }
    function arm() { started = Date.now(); timer = setTimeout(dismiss, remaining); }
    t.addEventListener('mouseenter', function () { clearTimeout(timer); remaining -= Date.now() - started; });
    t.addEventListener('mouseleave', arm);
    close.addEventListener('click', dismiss);
    arm();
    return t;
  }
  window.uiToast = toast;

  function flashToToast() {
    document.querySelectorAll('[data-flash]').forEach(function (box) {
      var text = box.textContent.replace(/\s+/g, ' ').trim();
      if (text) toast(text, box.getAttribute('data-flash'));
      box.remove();
    });
  }

  /* ---------- Hộp xác nhận ---------- */
  function confirmDialog(opts) {
    return new Promise(function (resolve) {
      var variant = opts.variant || 'primary';
      var lastFocus = document.activeElement;
      var modal = el('div', 'ui-modal ui-modal--' + variant);
      modal.setAttribute('role', 'alertdialog');
      modal.setAttribute('aria-modal', 'true');
      var backdrop = el('div', 'ui-modal__backdrop');
      var card = el('div', 'ui-modal__card');
      var icon = el('div', 'ui-modal__icon');
      icon.innerHTML = variant === 'danger' ? ICON.danger : variant === 'success' ? ICON.ok : ICON.info;
      var title = el('div', 'ui-modal__title', opts.title || 'Xác nhận');
      title.id = 'ui-modal-title-' + Date.now();
      modal.setAttribute('aria-labelledby', title.id);
      var msg = el('div', 'ui-modal__msg', opts.message || '');
      var actions = el('div', 'ui-modal__actions');
      var cancel = el('button', 'ui-modal__btn ui-modal__btn--cancel', opts.cancel || 'Hủy'); cancel.type = 'button';
      var ok = el('button', 'ui-modal__btn ui-modal__btn--ok', opts.ok || 'Đồng ý'); ok.type = 'button';
      actions.append(cancel, ok);
      card.append(icon, title, msg, actions);
      modal.append(backdrop, card);
      document.body.appendChild(modal);
      requestAnimationFrame(function () { requestAnimationFrame(function () { modal.classList.add('open'); }); });
      ok.focus();

      function done(result) {
        document.removeEventListener('keydown', onKey, true);
        modal.classList.add('closing');
        modal.classList.remove('open');
        setTimeout(function () {
          modal.remove();
          if (lastFocus && lastFocus.focus && !result) lastFocus.focus();
        }, reduceMotion ? 0 : 160);
        resolve(result);
      }
      function onKey(e) {
        if (e.key === 'Escape') { e.preventDefault(); done(false); }
        else if (e.key === 'Tab') {             // giữ focus trong hộp thoại
          e.preventDefault();
          (document.activeElement === ok ? cancel : ok).focus();
        }
      }
      document.addEventListener('keydown', onKey, true);
      backdrop.addEventListener('click', function () { done(false); });
      cancel.addEventListener('click', function () { done(false); });
      ok.addEventListener('click', function () { done(true); });
    });
  }
  window.uiConfirm = confirmDialog;

  /* ---------- Submit: xác nhận → nút đang xử lý → chặn bấm 2 lần ---------- */
  function markBusy(form, submitter) {
    form.setAttribute('data-submitting', '');
    var btn = submitter || form.querySelector('button[type=submit], button:not([type])');
    if (btn && btn.tagName === 'BUTTON' && !btn.querySelector('.ui-spinner')) {
      btn.classList.add('ui-busy');
      btn.setAttribute('aria-busy', 'true');
      var sp = el('span', 'ui-spinner'); sp.setAttribute('aria-hidden', 'true');
      if (getComputedStyle(btn).display.indexOf('flex') === -1) sp.style.marginRight = '6px';
      sp.style.verticalAlign = '-2px';
      btn.insertBefore(sp, btn.firstChild);
    }
    // Thao tác trong app (thêm/sửa/duyệt...) → trang tải lại không chạy lại hiệu ứng vào.
    // Form đăng nhập nằm ngoài <main> nên trang Tổng quan sau khi đăng nhập vẫn có hiệu ứng.
    if (form.method.toLowerCase() === 'post' && form.closest('main')) {
      try { sessionStorage.setItem(SKIP_KEY, '1'); } catch (e) { /* bỏ qua */ }
    }
    progressStart();
  }

  document.addEventListener('submit', function (e) {
    var form = e.target;
    if (e.defaultPrevented) return;
    if (form.hasAttribute('data-submitting')) { e.preventDefault(); return; }   // chặn bấm 2 lần
    var submitter = e.submitter;
    var message = form.getAttribute('data-confirm');
    if (message && !form.hasAttribute('data-confirmed')) {
      e.preventDefault();
      confirmDialog({
        message: message,
        title: form.getAttribute('data-confirm-title'),
        ok: form.getAttribute('data-confirm-ok'),
        variant: form.getAttribute('data-confirm-variant')
      }).then(function (yes) {
        if (!yes) return;
        form.setAttribute('data-confirmed', '');
        if (form.requestSubmit) form.requestSubmit(submitter && submitter.form === form ? submitter : undefined);
        else { markBusy(form, submitter); form.submit(); }
        form.removeAttribute('data-confirmed');
      });
      return;
    }
    markBusy(form, submitter);
  });

  // Quay lại trang bằng nút Back (bfcache) → bỏ trạng thái "đang xử lý"
  window.addEventListener('pageshow', function (e) {
    if (!e.persisted) return;
    document.querySelectorAll('form[data-submitting]').forEach(function (f) { f.removeAttribute('data-submitting'); });
    document.querySelectorAll('.ui-busy').forEach(function (b) {
      b.classList.remove('ui-busy'); b.removeAttribute('aria-busy');
      var sp = b.querySelector('.ui-spinner'); if (sp) sp.remove();
    });
    progressDone();
  });

  /* ---------- Thanh tiến trình khi chuyển trang ---------- */
  var bar;
  function progressStart() {
    if (reduceMotion) return;
    if (!bar) { bar = el('div'); bar.id = 'ui-progress'; document.body.appendChild(bar); }
    bar.classList.remove('run');
    void bar.offsetWidth;          // reset transition
    bar.classList.add('run');
  }
  function progressDone() { if (bar) bar.classList.remove('run'); }
  document.addEventListener('click', function (e) {
    var a = e.target.closest && e.target.closest('a[href]');
    if (!a || e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    if (a.target && a.target !== '_self') return;
    if (a.hasAttribute('download') || a.origin !== location.origin) return;
    if (a.pathname === location.pathname && a.search === location.search && a.hash) return;
    progressStart();
  });

  /* ---------- Tooltip ---------- */
  var tip;
  function showTip(target) {
    var text = target.getAttribute('data-tip');
    if (!text) return;
    if (!tip) { tip = el('div'); tip.id = 'ui-tip'; tip.setAttribute('role', 'tooltip'); document.body.appendChild(tip); }
    tip.textContent = text;
    var r = target.getBoundingClientRect();
    var tw = tip.offsetWidth, th = tip.offsetHeight;
    var x = Math.min(Math.max(8, r.left + r.width / 2 - tw / 2), window.innerWidth - tw - 8);
    var y = r.top - th - 8;
    if (y < 8) y = r.bottom + 8;
    tip.style.left = x + 'px'; tip.style.top = y + 'px';
    tip.classList.add('show');
  }
  function hideTip() { if (tip) tip.classList.remove('show'); }
  document.addEventListener('mouseover', function (e) {
    var t = e.target.closest && e.target.closest('[data-tip]');
    if (t) showTip(t); else hideTip();
  });
  document.addEventListener('focusin', function (e) {
    if (e.target.hasAttribute && e.target.hasAttribute('data-tip')) showTip(e.target);
  });
  document.addEventListener('focusout', hideTip);
  window.addEventListener('scroll', hideTip, true);

  /* ---------- Đếm số ---------- */
  function countUp(node) {
    var target = parseFloat(node.getAttribute('data-count'));
    if (!isFinite(target) || target <= 0 || reduceMotion || document.documentElement.classList.contains('ui-no-enter')) return;
    var duration = 900, delay = 200, start = null;
    var fmt = new Intl.NumberFormat('vi-VN');
    node.textContent = '0';
    function frame(ts) {
      if (start === null) start = ts + delay;
      var p = Math.min(1, Math.max(0, (ts - start) / duration));
      var eased = 1 - Math.pow(1 - p, 3);                     // ease-out, không vượt quá
      node.textContent = fmt.format(Math.round(target * eased));
      if (p < 1) requestAnimationFrame(frame);
    }
    requestAnimationFrame(frame);
  }

  /* ---------- Lời chào + ngày ---------- */
  function greet() {
    var h = new Date().getHours();
    var text = h < 11 ? 'Chào buổi sáng' : h < 14 ? 'Chào buổi trưa' : h < 18 ? 'Chào buổi chiều' : 'Chào buổi tối';
    document.querySelectorAll('[data-greeting]').forEach(function (n) { n.textContent = text; });
    var today = new Date().toLocaleDateString('vi-VN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
    document.querySelectorAll('[data-today]').forEach(function (n) {
      n.textContent = today.charAt(0).toUpperCase() + today.slice(1);
    });
  }

  function init() {
    flashToToast();
    document.querySelectorAll('[data-count]').forEach(countUp);
    greet();
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
