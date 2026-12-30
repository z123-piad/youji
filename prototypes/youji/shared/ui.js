/* 油迹原型 · 界面通用行为：状态栏、导航、弹层、提示、页面转场 */
(function () {
  'use strict';
  const YJ = window.YJ;
  const esc = YJ.esc;

  function injectChrome() {
    const sb = document.querySelector('[data-status-bar]');
    if (sb) {
      sb.innerHTML = '<span class="status-time">9:41</span><div class="status-icons">' +
        YJ.STATUS_ICONS.signal + YJ.STATUS_ICONS.wifi + YJ.STATUS_ICONS.battery + '</div>';
    }
    const nav = document.querySelector('[data-bottom-nav]');
    if (nav) {
      const active = nav.dataset.active || '';
      function item(key, label, iconName) {
        return '<a class="nav-item' + (key === active ? ' is-active' : '') + '" href="./' + key + '.html" data-nav="' + key + '">' +
          '<span class="nav-ico">' + YJ.icon(iconName, 20) + '</span><span>' + label + '</span></a>';
      }
      nav.innerHTML = '<div class="bottom-dock"><nav class="nav-pill" aria-label="主导航">' +
        item('home', '概览', 'home') + item('records', '记录', 'records') +
        '<a class="nav-fab ripple" href="./form.html" aria-label="记一笔补能">' + YJ.icon('plus', 25) + '</a>' +
        item('stats', '统计', 'stats') + item('profile', '我的', 'profile') +
        '</nav></div>';
    }
  }

  /* ---------- 顶栏与车辆切换 ---------- */
  function vehicleButton() {
    const meta = YJ.vehicle.meta();
    return '<button type="button" class="vehicle-switch" data-vehicle-switch aria-label="切换车辆类型，当前' + esc(meta.label) + '">' +
      YJ.icon(meta.icon, 14) + '<span>' + esc(meta.label) + '</span>' + YJ.icon('chevronDown', 13) + '</button>';
  }

  function topbar() {
    return '<div class="topbar">' +
      '<a class="brand" href="./home.html" aria-label="油迹首页">' +
      '<span class="brand-mark">' + YJ.icon('droplet', 15) + '</span>' +
      '<span class="brand-text"><span class="brand-name">油迹</span></span>' +
      '</a>' + vehicleButton() + '</div>';
  }

  function openVehiclePicker() {
    const current = YJ.vehicle.getType();
    const types = YJ.vehicle.types;
    openSheet({
      title: '选择车辆类型',
      subtitle: '切换后会显示对应车型的补能记录与统计口径，各车型数据分别保留。',
      actions: Object.keys(types).map(function (key) {
        const t = types[key];
        return {
          label: t.label + ' · ' + t.desc,
          icon: key === current ? 'check' : t.icon,
          primary: key === current,
          onClick: function () {
            if (key === current) return;
            YJ.vehicle.setType(key);
            window.location.reload();
          }
        };
      })
    });
  }

  document.addEventListener('click', function (e) {
    const btn = e.target.closest ? e.target.closest('[data-vehicle-switch]') : null;
    if (btn) { e.preventDefault(); openVehiclePicker(); }
  });

  /* ---------- 涟漪 ---------- */
  document.addEventListener('pointerdown', function (e) {
    const el = e.target.closest ? e.target.closest('.ripple') : null;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const d = Math.max(rect.width, rect.height);
    const wave = document.createElement('span');
    wave.className = 'ripple-wave';
    wave.style.width = d + 'px';
    wave.style.height = d + 'px';
    wave.style.left = (e.clientX - rect.left - d / 2) + 'px';
    wave.style.top = (e.clientY - rect.top - d / 2) + 'px';
    el.appendChild(wave);
    setTimeout(function () { wave.remove(); }, 600);
  });

  /* ---------- 页面转场 ---------- */
  function initTransitions() {
    document.addEventListener('click', function (e) {
      const a = e.target.closest ? e.target.closest('a[href]') : null;
      if (!a) return;
      if (e.defaultPrevented || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
      const href = a.getAttribute('href');
      if (!href || /^(https?:|mailto:|tel:|#|javascript:)/.test(href) || a.target === '_blank') return;
      if (!/\.html(\?|$)/.test(href)) return;
      e.preventDefault();
      if (document.body.classList.contains('is-leaving')) return;
      document.body.classList.add('is-leaving');
      setTimeout(function () { window.location.href = href; }, 135);
    });
  }

  /* ---------- Toast ---------- */
  function toast(message, tone) {
    const existing = document.querySelectorAll('.toast');
    existing.forEach(function (n) { n.remove(); });
    const el = document.createElement('div');
    el.className = 'toast';
    el.setAttribute('role', 'status');
    el.innerHTML = YJ.icon(tone === 'error' ? 'alert' : 'check', 16) + '<span>' + esc(message) + '</span>';
    document.body.appendChild(el);
    setTimeout(function () {
      el.classList.add('is-out');
      setTimeout(function () { el.remove(); }, 240);
    }, 2400);
  }

  /* ---------- 底部弹层 ---------- */
  function openSheet(opts) {
    const overlay = document.createElement('div');
    overlay.className = 'sheet-overlay';
    const sheet = document.createElement('div');
    sheet.className = 'sheet';
    sheet.setAttribute('role', 'dialog');
    sheet.setAttribute('aria-modal', 'true');
    let html = '<div class="sheet-grab"></div>';
    if (opts.title) html += '<h3>' + esc(opts.title) + '</h3>';
    if (opts.subtitle) html += '<p class="sheet-sub">' + esc(opts.subtitle) + '</p>';
    if (opts.actions && opts.actions.length) {
      html += '<div class="sheet-actions">' + opts.actions.map(function (a, i) {
        const cls = 'sheet-btn' + (a.danger ? ' sheet-btn--danger' : '') + (a.primary ? ' sheet-btn--primary' : '');
        return '<button type="button" class="' + cls + '" data-action="' + i + '">' + YJ.icon(a.icon || 'arrowRight', 18) + '<span>' + esc(a.label) + '</span></button>';
      }).join('') + '</div>';
    }
    if (opts.footer && opts.footer.length) {
      html += '<div class="sheet-foot">' + opts.footer.map(function (f, i) {
        const cls = 'btn ' + (f.primary ? 'btn--primary' : f.danger ? 'btn--danger' : 'btn--ghost');
        return '<button type="button" class="' + cls + '" data-foot="' + i + '">' + esc(f.label) + '</button>';
      }).join('') + '</div>';
    }
    sheet.innerHTML = html;
    overlay.appendChild(sheet);
    document.body.appendChild(overlay);

    let closed = false;
    function close() {
      if (closed) return;
      closed = true;
      overlay.remove();
      document.removeEventListener('keydown', onKey);
    }
    function onKey(e) { if (e.key === 'Escape') { close(); if (opts.onDismiss) opts.onDismiss(); } }
    document.addEventListener('keydown', onKey);
    overlay.addEventListener('click', function (e) {
      if (e.target === overlay) { close(); if (opts.onDismiss) opts.onDismiss(); }
    });
    sheet.querySelectorAll('[data-action]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        const idx = Number(btn.dataset.action);
        close();
        const action = opts.actions[idx];
        if (action && action.onClick) action.onClick();
      });
    });
    sheet.querySelectorAll('[data-foot]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        const idx = Number(btn.dataset.foot);
        close();
        const f = opts.footer[idx];
        if (f && f.onClick) f.onClick();
      });
    });
    return { close: close };
  }

  function confirm(opts) {
    return new Promise(function (resolve) {
      let settled = false;
      function finish(v) { if (settled) return; settled = true; resolve(v); }
      openSheet({
        title: opts.title,
        subtitle: opts.desc,
        footer: [
          { label: opts.cancelText || '取消', onClick: function () { finish(false); } },
          { label: opts.confirmText || '确认', danger: !!opts.danger, primary: !opts.danger, onClick: function () { finish(true); } }
        ],
        onDismiss: function () { finish(false); }
      });
    });
  }

  /* ---------- 发票大图 ---------- */
  function openLightbox(src, caption) {
    const el = document.createElement('div');
    el.className = 'lightbox is-open';
    el.setAttribute('role', 'dialog');
    el.setAttribute('aria-modal', 'true');
    el.innerHTML = '<button type="button" class="lightbox-close" aria-label="关闭发票大图">' + YJ.icon('close', 20) + '</button>' +
      '<img src="' + src + '" alt="发票原图">' +
      '<div class="lightbox-cap">' + esc(caption || '发票原图') + '</div>';
    document.body.appendChild(el);
    function close() { el.remove(); document.removeEventListener('keydown', onKey); }
    function onKey(e) { if (e.key === 'Escape') close(); }
    el.addEventListener('click', function (e) {
      if (e.target === el || (e.target.closest && e.target.closest('.lightbox-close'))) close();
    });
    document.addEventListener('keydown', onKey);
  }

  /* ---------- 数字滚动 ---------- */
  function animateNumber(el, target, decimals, suffix) {
    if (!el) return;
    const fmt = YJ.fmt;
    if (target === null || target === undefined || !isFinite(target)) {
      el.textContent = '--' + (suffix || '');
      return;
    }
    const reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduce) { el.textContent = fmt.num(target, decimals) + (suffix || ''); return; }
    const start = performance.now();
    const duration = 720;
    function tick(now) {
      const t = Math.min(1, (now - start) / duration);
      const e = 1 - Math.pow(1 - t, 3);
      el.textContent = fmt.num(target * e, decimals) + (suffix || '');
      if (t < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  }

  function goBack(fallback) {
    const ref = document.referrer || '';
    if (window.history.length > 1 && /\.html/.test(ref)) {
      window.history.back();
    } else {
      window.location.href = fallback || './home.html';
    }
  }

  function boot() {
    injectChrome();
    initTransitions();
    if (window.parent && window.parent !== window) {
      window.parent.postMessage({ source: 'youji', type: 'page', page: document.body.dataset.page || '' }, '*');
    }
  }

  window.YJ.ui = {
    topbar: topbar,
    vehicleButton: vehicleButton,
    openVehiclePicker: openVehiclePicker,
    toast: toast,
    openSheet: openSheet,
    confirm: confirm,
    openLightbox: openLightbox,
    animateNumber: animateNumber,
    goBack: goBack
  };
  window.YJ.toast = toast;

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot);
  else boot();
})();
