/* 油迹原型 · 图标、主题、车辆类型、数据、能耗计算与格式化 */
(function () {
  'use strict';

  const ICONS = {
    home: '<path d="M12 14l4-4"/><path d="M3.34 19a10 10 0 1 1 17.32 0"/>',
    gauge: '<path d="M12 14l4-4"/><path d="M3.34 19a10 10 0 1 1 17.32 0"/>',
    records: '<path d="M8 6h13M8 12h13M8 18h13"/><path d="M3 6h.01M3 12h.01M3 18h.01"/>',
    stats: '<path d="M3 3v18h18"/><path d="M8 17v-5M13 17V8M18 17v-8"/>',
    profile: '<path d="M19 21a7 7 0 0 0-14 0"/><circle cx="12" cy="8" r="4"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    arrowLeft: '<path d="m12 19-7-7 7-7M19 12H5"/>',
    arrowRight: '<path d="M5 12h14m-7-7 7 7-7 7"/>',
    arrowUpRight: '<path d="M7 17 17 7M7 7h10v10"/>',
    chevronRight: '<path d="m9 18 6-6-6-6"/>',
    chevronDown: '<path d="m6 9 6 6 6-6"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>',
    calendar: '<rect x="3" y="4" width="18" height="17" rx="3"/><path d="M8 2v4M16 2v4M3 10h18"/>',
    mapPin: '<path d="M20 10c0 6-8 12-8 12S4 16 4 10a8 8 0 1 1 16 0Z"/><circle cx="12" cy="10" r="2.5"/>',
    fuel: '<path d="M4 21V5a2 2 0 0 1 2-2h6a2 2 0 0 1 2 2v16M2 21h14M14 8h2a2 2 0 0 1 2 2v6a2 2 0 0 0 4 0V9l-3-3M6 8h6"/>',
    droplet: '<path d="M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5S12 5 12 4c0 1-2 3.5-4 5.5S5 13 5 15a7 7 0 0 0 7 7Z"/>',
    receipt: '<path d="M5 3h14v18l-2.5-1.5L14 21l-2-1.5L10 21l-2.5-1.5L5 21Z"/><path d="M9 8h6M9 12h6"/>',
    camera: '<path d="M14.5 4h-5L8 6H4a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-4Z"/><circle cx="12" cy="13" r="3.5"/>',
    image: '<rect x="3" y="3" width="18" height="18" rx="3"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/>',
    trash: '<path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6M10 11v5M14 11v5"/>',
    pencil: '<path d="M12 20h9"/><path d="M16.5 3.5a2.12 2.12 0 0 1 3 3L8 18l-4 1 1-4Z"/>',
    more: '<circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/>',
    check: '<path d="m5 12 5 5L20 7"/>',
    close: '<path d="M18 6 6 18M6 6l12 12"/>',
    lock: '<rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
    shield: '<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10Z"/><path d="m9 12 2 2 4-4"/>',
    cloudOff: '<path d="m2 2 20 20"/><path d="M5.8 5.8A7 7 0 0 0 6 19h11a5 5 0 0 0 1.7-.3M9 5.4A7 7 0 0 1 19 11h1a4 4 0 0 1 2.5 7.1"/>',
    cloud: '<path d="M17.5 19H7a5 5 0 0 1-.9-9.9A7 7 0 0 1 19 11a4 4 0 0 1-1.5 8Z"/>',
    sparkles: '<path d="m12 3 1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9Z"/><path d="M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8Z"/>',
    info: '<circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/>',
    alert: '<circle cx="12" cy="12" r="10"/><path d="M12 8v4M12 16h.01"/>',
    trendDown: '<path d="m22 17-8.5-8.5-5 5L2 7"/><path d="M16 17h6v-6"/>',
    trendUp: '<path d="m22 7-8.5 8.5-5-5L2 17"/><path d="M12 7h6v6"/>',
    route: '<circle cx="6" cy="19" r="3"/><path d="M9 19h8.5a3.5 3.5 0 0 0 0-7h-11a3.5 3.5 0 0 1 0-7H15"/><circle cx="18" cy="5" r="3"/>',
    wallet: '<path d="M19 7V5a2 2 0 0 0-2-2H5a2 2 0 0 0 0 4h14a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5"/><path d="M16 13h.01"/>',
    zoom: '<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5M11 8v6M8 11h6"/>',
    refresh: '<path d="M21 12a9 9 0 1 1-2.6-6.4"/><path d="M21 3v6h-6"/>',
    sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>',
    moon: '<path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8Z"/>',
    zap: '<path d="M13 2 3 14h9l-1 8 10-12h-9l1-8Z"/>',
    leaf: '<path d="M11 20A7 7 0 0 1 4 13c0-5 4-9 15-9 0 11-4 16-8 16Z"/><path d="M4 21c3-6 7-10 12-13"/>',
    plug: '<path d="M12 22v-5M9 8V2M15 8V2M6 8h12v4a6 6 0 0 1-12 0V8Z"/>',
    download: '<path d="M12 3v12m0 0 4-4m-4 4-4-4M4 21h16"/>',
    battery: '<rect x="2" y="7" width="18" height="10" rx="2"/><path d="M22 11v2M6 11v2M10 11v2"/>'
  };

  const STATUS_ICONS = {
    signal: '<svg width="15" height="11" viewBox="0 0 15 11" aria-hidden="true"><rect x="0" y="7" width="2.5" height="4" rx=".6" fill="currentColor"/><rect x="4" y="5" width="2.5" height="6" rx=".6" fill="currentColor"/><rect x="8" y="2.5" width="2.5" height="8.5" rx=".6" fill="currentColor"/><rect x="12" y="0" width="2.5" height="11" rx=".6" fill="currentColor"/></svg>',
    wifi: '<svg width="14" height="11" viewBox="0 0 14 11" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" aria-hidden="true"><path d="M1 3.6a9 9 0 0 1 12 0"/><path d="M3.4 6a5.4 5.4 0 0 1 7.2 0"/><circle cx="7" cy="9" r="1" fill="currentColor" stroke="none"/></svg>',
    battery: '<svg width="22" height="11" viewBox="0 0 22 11" fill="none" stroke="currentColor" stroke-width="1.2" aria-hidden="true"><rect x=".6" y=".6" width="18" height="9.8" rx="2.6"/><rect x="2.4" y="2.4" width="13" height="6.2" rx="1.3" fill="currentColor" stroke="none"/><path d="M20.5 4v3" stroke-linecap="round" stroke-width="2"/></svg>'
  };

  function icon(name, size, cls) {
    size = size || 20;
    const body = ICONS[name] || ICONS.info;
    return '<svg class="ico ' + (cls || '') + '" width="' + size + '" height="' + size +
      '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
      body + '</svg>';
  }

  function pad(n) { return String(n).padStart(2, '0'); }
  function xmlEscape(s) {
    return String(s == null ? '' : s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }
  function roundTo(v, digits) { const f = Math.pow(10, digits); return Math.round((v + Number.EPSILON) * f) / f; }

  /* ---------- 主题 ---------- */
  const THEME_KEY = 'youji_theme';
  const mediaQuery = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;

  function getThemePref() {
    try { return localStorage.getItem(THEME_KEY) || 'paper'; } catch (e) { return 'paper'; }
  }
  function resolveTheme(pref) {
    if (pref === 'system') return mediaQuery && mediaQuery.matches ? 'dark' : 'light';
    return pref === 'night' ? 'dark' : 'light';
  }
  function applyTheme(pref) {
    const p = pref || getThemePref();
    const r = resolveTheme(p);
    document.documentElement.setAttribute('data-theme', r);
    return r;
  }
  function setThemePref(pref) {
    try { localStorage.setItem(THEME_KEY, pref); } catch (e) { /* 原型忽略存储异常 */ }
    const resolved = applyTheme(pref);
    window.dispatchEvent(new CustomEvent('youji:themechange', { detail: { pref: pref, resolved: resolved } }));
    if (window.parent && window.parent !== window) {
      window.parent.postMessage({ source: 'youji', type: 'theme-changed', pref: pref }, '*');
    }
  }
  if (mediaQuery) {
    const onSchemeChange = function () { if (getThemePref() === 'system') applyTheme('system'); };
    if (mediaQuery.addEventListener) mediaQuery.addEventListener('change', onSchemeChange);
  }
  window.addEventListener('storage', function (e) {
    if (e.key === THEME_KEY) applyTheme(getThemePref());
  });
  window.addEventListener('message', function (e) {
    const data = e.data || {};
    if (data.source === 'youji-shell' && data.type === 'theme') setThemePref(data.theme);
  });
  applyTheme(getThemePref());

  /* ---------- 车辆类型 ---------- */
  const VEHICLE_KEY = 'youji_vehicle_type';
  const VEHICLE_TYPES = {
    fuel: { key: 'fuel', label: '纯油', desc: '只记录加油', icon: 'fuel', hint: '油耗 · 油费' },
    hybrid: { key: 'hybrid', label: '混动', desc: '加油与充电都记录', icon: 'leaf', hint: '油耗 · 电耗 · 费用' },
    ev: { key: 'ev', label: '纯电', desc: '只记录充电', icon: 'zap', hint: '电耗 · 电费' }
  };
  const CHARGE_MODES = {
    fast: { key: 'fast', label: '快充' },
    slow: { key: 'slow', label: '慢充' },
    home: { key: 'home', label: '家充' }
  };

  function getVehicleType() {
    try {
      const v = localStorage.getItem(VEHICLE_KEY);
      return VEHICLE_TYPES[v] ? v : 'fuel';
    } catch (e) { return 'fuel'; }
  }
  function setVehicleType(type) {
    if (!VEHICLE_TYPES[type]) return;
    try { localStorage.setItem(VEHICLE_KEY, type); } catch (e) { /* ignore */ }
  }
  function vehicleMeta(type) { return VEHICLE_TYPES[type || getVehicleType()] || VEHICLE_TYPES.fuel; }

  /* ---------- 能量类型辅助 ---------- */
  const energy = {
    typeOf: function (record) { return record && record.energyType === 'electric' ? 'electric' : 'fuel'; },
    amountOf: function (record) {
      if (energy.typeOf(record) === 'electric') return Number(record.energyKwh || 0);
      return Number(record.volume || 0);
    },
    unit: function (type) { return type === 'electric' ? 'kWh' : 'L'; },
    consumptionUnit: function (type) { return type === 'electric' ? 'kWh/100km' : 'L/100km'; },
    label: function (type) { return type === 'electric' ? '充电' : '加油'; },
    shortLabel: function (type) { return type === 'electric' ? '电' : '油'; },
    icon: function (type) { return type === 'electric' ? 'zap' : 'fuel'; },
    priceUnit: function (type) { return type === 'electric' ? '元/kWh' : '元/L'; },
    modeLabel: function (mode) { return (CHARGE_MODES[mode] || CHARGE_MODES.fast).label; },
    amountText: function (record) {
      const t = energy.typeOf(record);
      const v = energy.amountOf(record);
      return nf(2, 2).format(v) + ' ' + energy.unit(t);
    }
  };

  /* ---------- 示例发票 SVG ---------- */
  function invoiceNoFor(record, index) {
    const no = record && record.id ? String(record.id).replace(/\D/g, '') : String(index || 1);
    return 'YJ' + (20260000 + (Number(no) || 1) * 173 + 31);
  }

  function invoiceSvg(record, no) {
    const type = energy.typeOf(record);
    const electric = type === 'electric';
    const d = new Date(record.fueledAt || Date.now());
    const dateStr = d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
    const station = xmlEscape(record.station || (electric ? '充电站' : '加油站'));
    const amountEnergy = energy.amountOf(record);
    const energyStr = amountEnergy.toFixed(2);
    const price = record.unitPrice != null ? Number(record.unitPrice).toFixed(2) : '--';
    const amount = record.totalAmount != null ? Number(record.totalAmount).toFixed(2) : '--';
    const odo = record.odometer != null ? Number(record.odometer).toLocaleString('en-US', { maximumFractionDigits: 1 }) : '--';
    const noStr = xmlEscape(no || invoiceNoFor(record, 1));
    let bars = '';
    let x = 76;
    for (let i = 0; x < 648; i++) {
      const w = [2, 4, 1, 5, 3][i % 5];
      bars += '<rect x="' + x + '" y="842" width="' + w + '" height="46" fill="#151816"/>';
      x += w + [3, 2, 4, 2][i % 4];
    }
    const rows = electric
      ? [
          ['充电站点', station],
          ['充电方式', energy.modeLabel(record.chargeMode)],
          ['充电时间', dateStr],
          ['充电量', energyStr + ' kWh'],
          ['电价', '¥ ' + price + ' / kWh'],
          ['里程表读数', odo + ' km']
        ]
      : [
          ['加油站点', station],
          ['油品', '95# 车用汽油'],
          ['加油时间', dateStr],
          ['加油量', energyStr + ' L'],
          ['单价', '¥ ' + price + ' / L'],
          ['里程表读数', odo + ' km']
        ];
    let rowsSvg = '';
    rows.forEach(function (row, i) {
      const y = 300 + i * 56;
      rowsSvg += '<text x="78" y="' + y + '" font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="20" fill="#7A817C">' + row[0] + '</text>' +
        '<text x="642" y="' + y + '" text-anchor="end" font-family="Instrument Sans, Microsoft YaHei, sans-serif" font-size="22" font-weight="600" fill="#151816">' + xmlEscape(row[1]) + '</text>' +
        '<line x1="78" y1="' + (y + 20) + '" x2="642" y2="' + (y + 20) + '" stroke="#ECEAE3" stroke-width="1.4"/>';
    });
    return '<svg xmlns="http://www.w3.org/2000/svg" width="720" height="960" viewBox="0 0 720 960">' +
      '<rect width="720" height="960" fill="#E8E6E0"/>' +
      '<rect x="34" y="26" width="652" height="908" rx="8" fill="#FFFEFB"/>' +
      '<text x="78" y="86" font-family="Arial, sans-serif" font-size="15" font-weight="700" letter-spacing="3.5" fill="#7A817C">YOUJI · ENERGY RECEIPT</text>' +
      '<text x="78" y="132" font-family="Microsoft YaHei, PingFang SC, sans-serif" font-size="32" font-weight="700" fill="#151816">' + (electric ? '充电服务电子发票' : '成品油销售电子发票') + '</text>' +
      '<circle cx="612" cy="96" r="25" fill="none" stroke="#1F5A47" stroke-width="2"/>' +
      (electric
        ? '<path d="M614 79 601 99h10l-1 15 13-20h-10l1-15Z" fill="#1F5A47"/>'
        : '<path d="M612 80c-6 8-11 12-11 18a11 11 0 0 0 22 0c0-6-5-10-11-18Z" fill="#1F5A47"/>') +
      '<line x1="78" y1="164" x2="642" y2="164" stroke="#151816" stroke-width="2"/>' +
      '<text x="78" y="204" font-family="Microsoft YaHei, sans-serif" font-size="18" fill="#7A817C">发票号码</text>' +
      '<text x="642" y="204" text-anchor="end" font-family="Instrument Sans, monospace" font-size="19" font-weight="600" fill="#151816">' + noStr + '</text>' +
      rowsSvg +
      '<rect x="78" y="646" width="564" height="126" rx="12" fill="#F4F5F1" stroke="#E3E5E0"/>' +
      '<text x="104" y="694" font-family="Microsoft YaHei, sans-serif" font-size="19" fill="#7A817C">价税合计</text>' +
      '<text x="104" y="738" font-family="Microsoft YaHei, sans-serif" font-size="16" fill="#7A817C">' + (electric ? '本次充电总金额' : '本次加油总金额') + '</text>' +
      '<text x="616" y="730" text-anchor="end" font-family="Instrument Sans, Microsoft YaHei, sans-serif" font-size="52" font-weight="600" fill="#1F5A47">¥ ' + xmlEscape(amount) + '</text>' +
      bars +
      '<text x="78" y="914" font-family="Microsoft YaHei, sans-serif" font-size="16" fill="#7A817C">示例电子票据 · 仅用于「油迹」原型演示</text>' +
      '</svg>';
  }

  function invoiceDataUrl(record, no) {
    return 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(invoiceSvg(record, no));
  }

  /* ---------- 示例数据 ---------- */
  function iso(y, m, d, h, min) { return new Date(y, m - 1, d, h, min, 0, 0).toISOString(); }

  function makeSeedRecord(opts) {
    const date = opts.date;
    const fueledAt = iso(date[0], date[1], date[2], date[3], date[4]);
    const electric = opts.energyType === 'electric';
    const rec = {
      id: opts.idPrefix + (opts.index + 1),
      fueledAt: fueledAt,
      station: opts.station,
      odometer: opts.odometer,
      energyType: electric ? 'electric' : 'fuel',
      volume: electric ? 0 : opts.amount,
      energyKwh: electric ? opts.amount : 0,
      unitPrice: opts.price,
      totalAmount: roundTo(opts.amount * opts.price, 2),
      chargeMode: electric ? (opts.mode || 'fast') : null,
      note: opts.note,
      invoice: null,
      createdAt: new Date(new Date(fueledAt).getTime() - 60000).toISOString(),
      updatedAt: new Date(fueledAt).getTime()
    };
    if (opts.hasInvoice) rec.invoice = invoiceDataUrl(rec, invoiceNoFor(rec, opts.index + 1));
    return rec;
  }

  const FUEL_SPEC = [
    [23840, 42.50, 7.86, '中国石化 · 滨江路站', '首次记录，加满 95#', false],
    [24368, 41.71, 7.92, '中国石油 · 望江东路站', '通勤一周后加满', true],
    [24844, 34.99, 8.05, '中国石化 · 滨江路站', '周末近郊往返', false],
    [25456, 49.69, 7.88, '壳牌 · 绕城东站', '早高峰通勤较多', true],
    [26001, 39.13, 7.76, '中国石油 · 望江东路站', '高速返程后加满', false],
    [26489, 37.19, 7.68, '中国海油 · 高新大道站', '加满 95#，油价比上次低', true],
    [27085, 42.08, 7.82, '中国石化 · 滨江路站', '夜间加油，路况顺畅', false],
    [27537, 35.62, 7.95, '中国石油 · 望江东路站', '市区办事，短途较多', true],
    [28075, 38.95, 8.02, '壳牌 · 绕城东站', '长途前检查胎压并加满', false],
    [28581, 37.75, 7.84, '中国石化 · 滨江路站', '通勤两周', true],
    [29055, 33.09, 7.72, '中国石油 · 望江东路站', '本周油耗不错，继续保持', true]
  ];
  const FUEL_DATES = [
    [2026, 8, 5, 18, 20], [2026, 8, 20, 8, 10], [2026, 9, 3, 19, 5],
    [2026, 9, 18, 7, 50], [2026, 10, 2, 18, 40], [2026, 10, 16, 9, 15],
    [2026, 10, 30, 20, 10], [2026, 11, 14, 8, 5], [2026, 11, 28, 18, 35],
    [2026, 12, 13, 9, 25], [2026, 12, 27, 17, 50]
  ];

  function seedFuelRecords() {
    return FUEL_SPEC.map(function (spec, i) {
      return makeSeedRecord({
        idPrefix: 'r', index: i, date: FUEL_DATES[i], station: spec[3],
        odometer: spec[0], energyType: 'fuel', amount: spec[1], price: spec[2],
        note: spec[4], hasInvoice: spec[5]
      });
    });
  }

  const EV_SPEC = [
    [12480, 58.00, 1.15, '特来电 · 滨江充电站', 'fast', '首次记录，补至 80%', false],
    [12980, 14.2, 1.28, '星星充电 · 万象城站', 'fast', '商场快充，补至 80%', true],
    [13510, 13.6, 1.18, '家充 · 地下车位', 'home', '夜间谷电，慢充一整晚', false],
    [14020, 15.1, 1.35, '国家电网 · 城东快充站', 'fast', '高速出行前快充', true],
    [14560, 13.9, 1.22, '小桔充电 · 高新站', 'fast', '通勤补能', false],
    [15100, 14.8, 1.16, '家充 · 地下车位', 'home', '夜间家充，谷电', false],
    [15620, 13.2, 1.42, '特来电 · 滨江充电站', 'fast', '路况顺畅，电耗较低', true],
    [16180, 15.6, 1.25, '星星充电 · 万象城站', 'slow', '周末市区，空调常开', false],
    [16740, 13.8, 1.19, '家充 · 地下车位', 'home', '日常通勤', false],
    [17300, 14.4, 1.30, '国家电网 · 城东快充站', 'fast', '长途返程后补能', true]
  ];
  const EV_DATES = [
    [2026, 9, 6, 19, 10], [2026, 9, 21, 12, 30], [2026, 10, 5, 23, 15],
    [2026, 10, 19, 10, 20], [2026, 11, 2, 18, 50], [2026, 11, 16, 23, 20],
    [2026, 11, 30, 12, 10], [2026, 12, 10, 16, 40], [2026, 12, 20, 23, 5],
    [2026, 12, 28, 11, 15]
  ];

  function seedEvRecords() {
    let prev = EV_SPEC[0][0];
    return EV_SPEC.map(function (spec, i) {
      const distance = i === 0 ? 0 : spec[0] - prev;
      const kwh = i === 0 ? spec[1] : roundTo(distance * spec[1] / 100, 2);
      prev = spec[0];
      return makeSeedRecord({
        idPrefix: 'ev', index: i, date: EV_DATES[i], station: spec[3],
        odometer: spec[0], energyType: 'electric', amount: kwh, price: spec[2],
        mode: spec[4], note: spec[5], hasInvoice: spec[6]
      });
    });
  }

  const HYBRID_SPEC = [
    [31200, 'fuel', 40.00, 7.82, '中国石化 · 滨江路站', null, '首次记录，加满 95#', false],
    [31780, 'fuel', 6.59, 7.95, '中国石油 · 望江东路站', null, '通勤一周后加满', true],
    [32260, 'electric', 17.2, 1.18, '家充 · 地下车位', 'home', '夜间家充，谷电', false],
    [32840, 'electric', 16.6, 1.25, '特来电 · 滨江充电站', 'fast', '商场快充，补至 80%', true],
    [33390, 'fuel', 6.33, 8.02, '中国石化 · 滨江路站', null, '周末近郊往返', false],
    [33960, 'electric', 16.7, 1.20, '家充 · 地下车位', 'home', '夜间谷电', false],
    [34480, 'fuel', 6.23, 7.86, '中国石油 · 望江东路站', null, '高速返程后加满', true],
    [35080, 'electric', 16.9, 1.32, '星星充电 · 万象城站', 'fast', '周末补能', false],
    [35610, 'fuel', 6.34, 7.72, '中国石化 · 滨江路站', null, '通勤两周', false],
    [36210, 'electric', 16.6, 1.15, '家充 · 地下车位', 'home', '本周电耗稳定', true]
  ];
  const HYBRID_DATES = [
    [2026, 9, 2, 18, 30], [2026, 9, 16, 8, 15], [2026, 9, 30, 23, 10],
    [2026, 10, 14, 12, 25], [2026, 10, 28, 18, 45], [2026, 11, 11, 23, 20],
    [2026, 11, 25, 8, 10], [2026, 12, 7, 13, 5], [2026, 12, 18, 18, 40],
    [2026, 12, 28, 22, 50]
  ];

  function seedHybridRecords() {
    let prev = HYBRID_SPEC[0][0];
    return HYBRID_SPEC.map(function (spec, i) {
      const distance = i === 0 ? 0 : spec[0] - prev;
      const amount = i === 0 ? spec[2] : roundTo(distance * spec[2] / 100, 2);
      prev = spec[0];
      return makeSeedRecord({
        idPrefix: 'hy', index: i, date: HYBRID_DATES[i], station: spec[4],
        odometer: spec[0], energyType: spec[1], amount: amount, price: spec[3],
        mode: spec[5], note: spec[6], hasInvoice: spec[7]
      });
    });
  }

  function seedForType(type) {
    if (type === 'ev') return seedEvRecords();
    if (type === 'hybrid') return seedHybridRecords();
    return seedFuelRecords();
  }

  /* ---------- 数据存储 ---------- */
  const STORE_KEY = 'youji_prototype_records_v1';
  const memoryByType = {};

  function storageKey(type) {
    const t = type || getVehicleType();
    return t === 'fuel' ? STORE_KEY : STORE_KEY + '_' + t;
  }
  function saveRaw(records, type) {
    const t = type || getVehicleType();
    memoryByType[t] = records;
    try {
      localStorage.setItem(storageKey(t), JSON.stringify(records));
      return true;
    } catch (e) {
      return false;
    }
  }
  function loadRaw() {
    const type = getVehicleType();
    try {
      const raw = localStorage.getItem(storageKey(type));
      if (raw !== null) return JSON.parse(raw);
    } catch (e) { /* fall through */ }
    if (memoryByType[type]) return memoryByType[type];
    const seeded = seedForType(type);
    saveRaw(seeded, type);
    return seeded;
  }

  /* ---------- 能耗计算 ---------- */
  function sum(list, pick) { return list.reduce(function (s, x) { return s + pick(x); }, 0); }

  function calculate(records) {
    const sorted = records.slice().sort(function (a, b) {
      return new Date(a.fueledAt) - new Date(b.fueledAt) || (a.odometer - b.odometer) || String(a.createdAt).localeCompare(String(b.createdAt));
    });
    let prev = null;
    const list = sorted.map(function (r, i) {
      const type = energy.typeOf(r);
      const amount = energy.amountOf(r);
      const distance = prev ? +(r.odometer - prev.odometer).toFixed(4) : null;
      const valid = distance !== null && distance > 0 ? distance : null;
      const consumption = valid ? (amount / valid) * 100 : null;
      const costPerKm = valid && r.totalAmount != null ? r.totalAmount / valid : null;
      const effectivePrice = r.unitPrice != null ? r.unitPrice : (r.totalAmount != null && amount > 0 ? r.totalAmount / amount : null);
      const item = Object.assign({}, r, {
        energyType: type,
        energy: amount,
        sequence: i + 1,
        distance: valid,
        consumption: consumption,
        costPerKm: costPerKm,
        effectivePrice: effectivePrice,
        prevOdometer: prev ? prev.odometer : null
      });
      prev = r;
      return item;
    });

    const fuelRecords = list.filter(function (x) { return x.energyType === 'fuel'; });
    const evRecords = list.filter(function (x) { return x.energyType === 'electric'; });
    const fuelSegments = fuelRecords.filter(function (x) { return x.consumption !== null; });
    const evSegments = evRecords.filter(function (x) { return x.consumption !== null; });
    const allSegments = list.filter(function (x) { return x.consumption !== null; });

    function avgConsumption(segments) {
      const dist = sum(segments, function (x) { return x.distance; });
      const amt = sum(segments, function (x) { return x.energy; });
      return dist > 0 ? (amt / dist) * 100 : null;
    }
    const avgFuel = avgConsumption(fuelSegments);
    const avgEv = avgConsumption(evSegments);
    const costSegments = allSegments.filter(function (x) { return x.totalAmount != null && x.totalAmount > 0; });
    const costDist = sum(costSegments, function (x) { return x.distance; });
    const costTotal = sum(costSegments, function (x) { return x.totalAmount; });
    const avgCost = costDist > 0 ? costTotal / costDist : null;

    const totalVolume = sum(fuelRecords, function (x) { return x.volume || 0; });
    const totalKwh = sum(evRecords, function (x) { return x.energyKwh || 0; });
    const totalFuelCost = sum(fuelRecords, function (x) { return x.totalAmount || 0; });
    const totalEvCost = sum(evRecords, function (x) { return x.totalAmount || 0; });
    const totalCost = totalFuelCost + totalEvCost;

    const primaryType = fuelSegments.length > 0 || evSegments.length === 0 ? 'fuel' : 'electric';
    const primarySegments = primaryType === 'fuel' ? fuelSegments : evSegments;
    let best = null, worst = null;
    primarySegments.forEach(function (x) {
      if (!best || x.consumption < best.consumption) best = x;
      if (!worst || x.consumption > worst.consumption) worst = x;
    });

    const lastFuelSeg = fuelSegments.length ? fuelSegments[fuelSegments.length - 1] : null;
    const lastEvSeg = evSegments.length ? evSegments[evSegments.length - 1] : null;
    const latestRecord = list.length ? list[list.length - 1] : null;
    const latestType = latestRecord ? latestRecord.energyType : primaryType;
    const latestConsumption = latestRecord ? latestRecord.consumption : null;
    const latestAvg = latestType === 'fuel' ? avgFuel : avgEv;
    const latestVsAverage = latestConsumption !== null && latestAvg ? ((latestConsumption - latestAvg) / latestAvg) * 100 : null;

    const summary = {
      count: list.length,
      totalDistance: list.length ? Math.max(0, list[list.length - 1].odometer - list[0].odometer) : 0,
      totalVolume: totalVolume,
      totalKwh: totalKwh,
      totalCost: totalCost,
      totalFuelCost: totalFuelCost,
      totalEvCost: totalEvCost,
      fuelCost: totalFuelCost,
      evCost: totalEvCost,
      fuelVolume: totalVolume,
      evKwh: totalKwh,
      segmentCount: allSegments.length,
      fuelSegmentCount: fuelSegments.length,
      evSegmentCount: evSegments.length,
      fuelDistance: sum(fuelSegments, function (x) { return x.distance; }),
      evDistance: sum(evSegments, function (x) { return x.distance; }),
      averageConsumption: avgFuel,
      averageEvConsumption: avgEv,
      averagePrimaryConsumption: primaryType === 'fuel' ? avgFuel : avgEv,
      averageCostPerKm: avgCost,
      averageFuelPrice: totalVolume > 0 && totalFuelCost > 0 ? totalFuelCost / totalVolume : null,
      averageEvPrice: totalKwh > 0 && totalEvCost > 0 ? totalEvCost / totalKwh : null,
      averagePrice: totalVolume > 0 && totalFuelCost > 0 ? totalFuelCost / totalVolume : null,
      latestConsumption: latestConsumption,
      latestEnergyType: latestType,
      latestVsAverage: latestVsAverage,
      latestFuelConsumption: lastFuelSeg ? lastFuelSeg.consumption : null,
      latestEvConsumption: lastEvSeg ? lastEvSeg.consumption : null,
      primaryType: primaryType,
      bestId: best ? best.id : null,
      worstId: worst ? worst.id : null,
      invoiceCount: list.filter(function (x) { return !!x.invoice; }).length
    };

    const byMonth = new Map();
    list.forEach(function (item) {
      const d = new Date(item.fueledAt);
      const key = d.getFullYear() + '-' + pad(d.getMonth() + 1);
      let g = byMonth.get(key);
      if (!g) {
        g = {
          key: key, year: d.getFullYear(), month: d.getMonth() + 1,
          label: (d.getMonth() + 1) + '月', fullLabel: d.getFullYear() + '年' + (d.getMonth() + 1) + '月',
          fuelDistance: 0, evDistance: 0, fuelVolume: 0, evKwh: 0,
          fuelCost: 0, evCost: 0, cost: 0, fillCount: 0, chargeCount: 0, count: 0
        };
        byMonth.set(key, g);
      }
      g.count += 1;
      g.cost += item.totalAmount || 0;
      if (item.energyType === 'fuel') {
        g.fuelCost += item.totalAmount || 0;
        g.fillCount += 1;
        if (item.consumption !== null) {
          g.fuelDistance += item.distance;
          g.fuelVolume += item.volume || 0;
        }
      } else {
        g.evCost += item.totalAmount || 0;
        g.chargeCount += 1;
        if (item.consumption !== null) {
          g.evDistance += item.distance;
          g.evKwh += item.energyKwh || 0;
        }
      }
    });
    const monthly = Array.from(byMonth.values())
      .sort(function (a, b) { return a.key.localeCompare(b.key); })
      .slice(-6)
      .map(function (g) {
        const fuelConsumption = g.fuelDistance > 0 ? (g.fuelVolume / g.fuelDistance) * 100 : null;
        const evConsumption = g.evDistance > 0 ? (g.evKwh / g.evDistance) * 100 : null;
        return Object.assign({}, g, {
          fuelConsumption: fuelConsumption,
          evConsumption: evConsumption,
          consumption: fuelConsumption !== null ? fuelConsumption : evConsumption,
          distance: g.fuelDistance + g.evDistance,
          volume: g.fuelVolume
        });
      });

    const byStation = new Map();
    list.forEach(function (item) {
      const name = (item.station || '').trim();
      if (!name) return;
      const key = item.energyType + '|' + name;
      let g = byStation.get(key);
      if (!g) {
        g = { station: name, energyType: item.energyType, count: 0, cost: 0, energy: 0 };
        byStation.set(key, g);
      }
      g.count += 1;
      g.cost += item.totalAmount || 0;
      g.energy += item.energy || 0;
    });
    const stations = Array.from(byStation.values())
      .map(function (g) {
        return Object.assign({}, g, {
          avgPrice: g.energy > 0 && g.cost > 0 ? g.cost / g.energy : null,
          unit: energy.unit(g.energyType)
        });
      })
      .sort(function (a, b) { return (b.count - a.count) || (b.cost - a.cost); });

    return {
      list: list,
      desc: list.slice().reverse(),
      summary: summary,
      monthly: monthly,
      stations: stations,
      vehicleType: getVehicleType()
    };
  }

  /* ---------- 存储 API ---------- */
  const Store = {
    snapshot: function () { return calculate(loadRaw()); },
    all: function () { return loadRaw(); },
    get: function (id) {
      const found = loadRaw().filter(function (r) { return r.id === id; })[0];
      return found || null;
    },
    save: function (record) {
      const all = loadRaw();
      const idx = all.findIndex(function (r) { return r.id === record.id; });
      const now = Date.now();
      const rec = Object.assign({}, record, {
        id: record.id || ('r-' + now + '-' + Math.random().toString(36).slice(2, 7)),
        createdAt: record.createdAt || now,
        updatedAt: now
      });
      if (idx >= 0) all[idx] = rec; else all.push(rec);
      if (!saveRaw(all)) throw new Error('STORAGE_FULL');
      return rec;
    },
    remove: function (id) {
      saveRaw(loadRaw().filter(function (r) { return r.id !== id; }));
    },
    resetDemo: function () {
      const seeded = seedForType(getVehicleType());
      saveRaw(seeded);
      return seeded.length;
    },
    clear: function () { saveRaw([]); },
    seed: function () { return seedForType(getVehicleType()); },
    storageKey: storageKey,
    STORE_KEY: STORE_KEY
  };

  /* ---------- 在线更新预留接口 ---------- */
  function compareVersion(a, b) {
    const pa = String(a || '').replace(/^v/i, '').split('.').map(Number);
    const pb = String(b || '').replace(/^v/i, '').split('.').map(Number);
    const len = Math.max(pa.length, pb.length);
    for (let i = 0; i < len; i++) {
      const x = isFinite(pa[i]) ? pa[i] : 0;
      const y = isFinite(pb[i]) ? pb[i] : 0;
      if (x !== y) return x > y ? 1 : -1;
    }
    return 0;
  }

  /**
   * 应用在线更新契约：
   * manifestUrl 为空时不发起任何网络请求，只返回 not-configured；
   * 配置后请求 JSON 清单 { version, downloadUrl, notes, force? }，
   * 与 currentVersion 做语义化版本比较并返回 available / up-to-date。
   */
  const UpdateService = {
    currentVersion: '1.1.0',
    manifestUrl: null,
    configure: function (manifestUrl) { this.manifestUrl = manifestUrl; },
    checkForUpdate: function () {
      const self = this;
      if (!self.manifestUrl) {
        return Promise.resolve({
          status: 'not-configured',
          currentVersion: self.currentVersion,
          message: '在线更新通道尚未配置，当前已是最新版本'
        });
      }
      return fetch(self.manifestUrl, { cache: 'no-store' })
        .then(function (res) {
          if (!res.ok) throw new Error('更新服务返回异常');
          return res.json();
        })
        .then(function (manifest) {
          if (!manifest || !manifest.version || !manifest.downloadUrl) {
            throw new Error('更新清单格式不正确');
          }
          const newer = compareVersion(manifest.version, self.currentVersion) > 0;
          return newer
            ? { status: 'available', currentVersion: self.currentVersion, version: manifest.version, downloadUrl: manifest.downloadUrl, notes: manifest.notes || '', force: !!manifest.force }
            : { status: 'up-to-date', currentVersion: self.currentVersion, version: manifest.version, message: '当前已是最新版本' };
        })
        .catch(function (err) {
          return { status: 'error', currentVersion: self.currentVersion, message: err && err.message ? err.message : '检查更新失败，请稍后重试' };
        });
    }
  };

  /* ---------- 格式化 ---------- */
  const nfCache = {};
  function nf(min, max) {
    const key = min + '-' + max;
    if (!nfCache[key]) nfCache[key] = new Intl.NumberFormat('zh-CN', { minimumFractionDigits: min, maximumFractionDigits: max });
    return nfCache[key];
  }
  function isNum(v) { return v !== null && v !== undefined && isFinite(v); }
  function fmtNum(v, d) { return isNum(v) ? nf(d == null ? 0 : d, d == null ? 0 : d).format(Number(v)) : '--'; }
  function fmtFlex(v, max) { return isNum(v) ? nf(0, max == null ? 2 : max).format(Number(v)) : '--'; }
  function fmtMoney(v) { return isNum(v) ? '¥' + nf(2, 2).format(Number(v)) : '--'; }
  function fmtConsumption(v) { return isNum(v) ? nf(2, 2).format(Number(v)) : '--'; }
  function fmtPrice(v) { return isNum(v) ? '¥' + nf(2, 3).format(Number(v)) : '--'; }
  function fmtOdometer(v) { return isNum(v) ? nf(1, 1).format(Number(v)) : '--'; }
  function fmtOdoShort(v) { return isNum(v) ? nf(0, 1).format(Number(v)) : '--'; }
  function fmtVolume(v) { return isNum(v) ? nf(2, 2).format(Number(v)) + ' L' : '--'; }
  function fmtKwh(v) { return isNum(v) ? nf(2, 2).format(Number(v)) + ' kWh' : '--'; }
  function fmtKm(v) { return isNum(v) ? nf(0, 1).format(Number(v)) + ' km' : '--'; }
  function fmtSigned(v) {
    if (!isNum(v)) return '';
    const r = Math.round(v * 10) / 10;
    if (r === 0) return '持平';
    return (r > 0 ? '+' : '') + r.toFixed(1) + '%';
  }
  function dateParts(isoStr) {
    const d = new Date(isoStr);
    return {
      day: pad(d.getDate()),
      month: (d.getMonth() + 1) + '月',
      year: d.getFullYear(),
      weekday: '周' + '日一二三四五六'[d.getDay()],
      time: pad(d.getHours()) + ':' + pad(d.getMinutes()),
      full: (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + pad(d.getHours()) + ':' + pad(d.getMinutes()),
      fullYear: d.getFullYear() + '年' + (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + pad(d.getHours()) + ':' + pad(d.getMinutes())
    };
  }
  function todayLabel() {
    const d = new Date();
    return (d.getMonth() + 1) + '月' + d.getDate() + '日 周' + '日一二三四五六'[d.getDay()];
  }
  function inputValue(isoStr) {
    const d = new Date(isoStr);
    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + 'T' + pad(d.getHours()) + ':' + pad(d.getMinutes());
  }
  function nowInputValue() {
    const d = new Date();
    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + 'T' + pad(d.getHours()) + ':' + pad(d.getMinutes());
  }
  function monthKey(isoStr) {
    const d = new Date(isoStr);
    return d.getFullYear() + '-' + pad(d.getMonth() + 1);
  }
  function monthTitle(key) {
    const p = key.split('-').map(Number);
    return p[0] + '年' + p[1] + '月';
  }
  function escapeHtml(s) {
    return String(s == null ? '' : s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  window.YJ = {
    ICONS: ICONS,
    STATUS_ICONS: STATUS_ICONS,
    icon: icon,
    theme: { getPref: getThemePref, resolve: resolveTheme, apply: applyTheme, setPref: setThemePref },
    vehicle: { types: VEHICLE_TYPES, chargeModes: CHARGE_MODES, getType: getVehicleType, setType: setVehicleType, meta: vehicleMeta },
    energy: energy,
    Store: Store,
    calc: calculate,
    update: UpdateService,
    invoice: { svg: invoiceSvg, dataUrl: invoiceDataUrl, noFor: invoiceNoFor },
    fmt: {
      num: fmtNum, flex: fmtFlex, money: fmtMoney, consumption: fmtConsumption, price: fmtPrice,
      odometer: fmtOdometer, odoShort: fmtOdoShort, volume: fmtVolume, kwh: fmtKwh, km: fmtKm, signed: fmtSigned
    },
    date: { parts: dateParts, todayLabel: todayLabel, inputValue: inputValue, nowInputValue: nowInputValue, monthKey: monthKey, monthTitle: monthTitle },
    esc: escapeHtml,
    roundTo: roundTo
  };
})();
