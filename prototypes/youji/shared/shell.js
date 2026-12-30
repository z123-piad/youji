/* 油迹原型 · 桌面展示外壳逻辑 */
(function () {
  'use strict';
  const PAGES = {
    home: { url: './home.html', label: '概览', sub: '能耗仪表与最近补能', desc: '平均油耗/电耗仪表盘与最近补能卡片' },
    records: { url: './records.html', label: '记录', sub: '加油充电与筛选', desc: '搜索、月份筛选与完整的补能流水' },
    form: { url: './form.html', label: '记一笔', sub: '加油充电与发票', desc: '混动可切换加油或充电，支持表单校验与发票上传' },
    detail: { url: './detail.html?id=r11', label: '详情', sub: '费用里程与发票', desc: '费用里程明细与发票大图查看' },
    stats: { url: './stats.html', label: '统计', sub: '趋势与油站偏好', desc: '加权指标、月度趋势与油站偏好' },
    profile: { url: './profile.html', label: '我的', sub: '车型、更新与主题', desc: '车辆类型切换、应用在线更新入口与主题设置' }
  };
  const frame = document.getElementById('appFrame');
  const list = document.getElementById('screenList');
  const themeBox = document.getElementById('shellTheme');
  let current = 'home';

  function arrowSvg() {
    return '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M7 17 17 7M7 7h10v10"/></svg>';
  }

  function renderList() {
    list.innerHTML = Object.keys(PAGES).map(function (key) {
      const p = PAGES[key];
      return '<button type="button" class="screen-btn' + (key === current ? ' is-active' : '') + '" data-page="' + key + '">' +
        '<span class="screen-dot"></span>' +
        '<span class="screen-copy"><strong>' + p.label + '</strong><span>' + p.sub + '</span></span>' +
        arrowSvg() + '</button>';
    }).join('');
    list.querySelectorAll('[data-page]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        const key = btn.dataset.page;
        if (key === current) return;
        navigate(PAGES[key].url, key);
      });
    });
  }

  function navigate(url, key) {
    current = key;
    renderList();
    frame.style.opacity = '0';
    setTimeout(function () { frame.src = url; }, 140);
  }

  frame.addEventListener('load', function () {
    frame.style.opacity = '1';
  });

  function getPref() {
    try { return localStorage.getItem('youji_theme') || 'paper'; } catch (e) { return 'paper'; }
  }
  function applyThemeButtons(pref) {
    themeBox.querySelectorAll('[data-theme]').forEach(function (b) {
      b.classList.toggle('is-active', b.dataset.theme === pref);
    });
  }
  function setShellTheme(pref) {
    try { localStorage.setItem('youji_theme', pref); } catch (e) { /* ignore */ }
    applyThemeButtons(pref);
    if (frame.contentWindow) {
      frame.contentWindow.postMessage({ source: 'youji-shell', type: 'theme', theme: pref }, '*');
    }
  }
  themeBox.querySelectorAll('[data-theme]').forEach(function (btn) {
    btn.addEventListener('click', function () { setShellTheme(btn.dataset.theme); });
  });
  window.addEventListener('storage', function (e) {
    if (e.key === 'youji_theme') applyThemeButtons(getPref());
  });

  window.addEventListener('message', function (e) {
    const data = e.data || {};
    if (data.source !== 'youji') return;
    if (data.type === 'page' && PAGES[data.page]) {
      if (data.page !== current) {
        current = data.page;
        renderList();
      }
    }
    if (data.type === 'theme-changed' && data.pref) {
      applyThemeButtons(data.pref);
    }
  });

  renderList();
  applyThemeButtons(getPref());
})();
