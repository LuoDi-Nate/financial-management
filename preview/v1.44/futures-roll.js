'use strict';

const get = id => document.getElementById(id);
const text = (id, value) => { get(id).textContent = value; };
const baseDay = '2026-12-11';
const sampleDay = '2026-12-14';
const products = { IM: ['中证1000', 200, 1], IC: ['中证500', 200, 0.9], IF: ['沪深300', 300, 0.7] };
const expiries = { 2612: '2026-12-18', 2701: '2027-01-15', 2703: '2027-03-19' };
const quotes = {
  [baseDay]: [6000, [5890, 5880], [5830, 5822], [5770, 5760]],
  [sampleDay]: [5980, [5910, 5920], [5840, 5850], [5780, 5790]],
  '2026-12-15': [6010, [5950, 5942], [5890, 5882], [5818, 5820]],
  '2026-12-16': [5990, [5948, 5945], [5885, 5880], [5810, 5805]],
  '2026-12-17': [6020, [5995, 5988], [5920, 5923], [5840, 5835]],
  '2026-12-18': [6030, [6024, 6019], [5931, 5935], [5848, 5850]]
};
const tradingDays = Object.keys(quotes);
const format = new Intl.NumberFormat('zh-CN', { maximumFractionDigits: 2 });
const money = (value, signed = false) => value == null ? '—' : `${value < 0 ? '−' : signed && value > 0 ? '+' : ''}¥${format.format(Math.abs(value))}`;
const dayLabel = date => date ? `${Number(date.slice(5, 7))} 月 ${Number(date.slice(8))} 日` : '—';
const lots = value => `${value} 手`;
const sampleFunds = { date: sampleDay, equity: 808000, margin: 142080, available: 665920, order: 0, flow: 0, fills: 0 };
let plan = { product: 'IM', day: baseDay, equity: 800000, code: 'IM2612', size: 1, fills: [], funds: sampleFunds, roll: { code: 'IM2701', day: '2026-12-17', size: 1, old: 'IM2612', lead: 5, floor: 100000, cycle: 'month' } };
let mode = 'settle';
let period = 'daily';
let stress = 5;
let editor = null;

function market(code, day) {
  const row = quotes[day];
  const month = Object.keys(expiries).indexOf(code.slice(2));
  if (!row || month < 0) return null;
  const [, , scale] = products[code.slice(0, 2)];
  const [close, settle] = row[month + 1];
  return {
    close: Math.round(close * scale), settle: Math.round(settle * scale),
    index: get('fixture').value === 'no-index' ? null : Math.round(row[0] * scale)
  };
}

function mark(code, day, basis) {
  if (basis === 'settle' && day === asOf() && get('fixture').value === 'waiting') return null;
  const quote = market(code, day);
  if (!quote) return null;
  return { price: quote[basis], future: quote.close, index: quote.index };
}

function asOf() {
  return [sampleDay, plan.day, ...plan.fills.map(fill => fill.day), plan.funds?.date].filter(Boolean).sort().at(-1);
}

function heldThrough(day) {
  const positions = new Map();
  if (plan.size && plan.day <= day) positions.set(plan.code, plan.size);
  for (const fill of plan.fills.filter(fill => fill.day <= day)) {
    positions.set(fill.code, (positions.get(fill.code) ?? 0) + (fill.side === 'open' ? fill.size : -fill.size));
  }
  return new Map([...positions].filter(([, size]) => size > 0));
}

function newResult() {
  return { gross: 0, index: 0, basis: 0, bridge: 0, unsplit: 0, fee: 0, missingFees: false, missingPrices: false };
}

function addSegment(result, initial, end, size) {
  if (!initial || !end) {
    result.missingPrices = true;
    return;
  }
  const weight = products[plan.product][1] * size;
  const gross = (end.price - initial.price) * weight;
  result.gross += gross;
  if (initial.index == null || end.index == null) {
    result.unsplit += gross;
    return;
  }
  result.index += (end.index - initial.index) * weight;
  result.basis += ((initial.index - initial.future) - (end.index - end.future)) * weight;
  result.bridge += ((end.price - end.future) - (initial.price - initial.future)) * weight;
}

function calculateDay(day, prior, basis) {
  const result = newResult();
  const queues = new Map();
  for (const [code, size] of heldThrough(prior)) {
    queues.set(code, [{ size, initial: mark(code, prior, 'settle') }]);
  }
  for (const { code, side, size, price, fee, index } of plan.fills.filter(fill => fill.day === day)) {
    const exec = { price, future: price, index };
    const queue = queues.get(code) ?? [];
    queues.set(code, queue);
    result.fee += fee ?? 0;
    result.missingFees ||= fee == null;
    if (side === 'open') {
      queue.push({ size, initial: exec });
      continue;
    }
    let remaining = size;
    while (remaining > 0 && queue.length) {
      const position = queue[0];
      const closed = Math.min(remaining, position.size);
      addSegment(result, position.initial, exec, closed);
      remaining -= closed;
      position.size -= closed;
      if (!position.size) queue.shift();
    }
  }
  for (const [code, queue] of queues) {
    const ending = mark(code, day, basis);
    for (const position of queue) addSegment(result, position.initial, ending, position.size);
  }
  return result;
}

function addDays(days) {
  const result = newResult();
  for (const { value } of days) {
    for (const key of ['gross', 'index', 'basis', 'bridge', 'unsplit', 'fee']) result[key] += value[key];
    result.missingFees ||= value.missingFees;
    result.missingPrices ||= value.missingPrices;
  }
  return result;
}

function statement(basis) {
  const today = asOf();
  const days = [...new Set([...tradingDays, ...plan.fills.map(fill => fill.day), plan.day, today])].sort();
  const results = days.flatMap((day, index) => {
    if (day <= plan.day || day > today || !index) return [];
    return [{ day, value: calculateDay(day, days[index - 1], day === today ? basis : 'settle') }];
  });
  return { today, results, daily: results.at(-1)?.value, total: addDays(results), month: addDays(results.filter(row => row.day.slice(0, 7) === today.slice(0, 7))) };
}

function shownNet(result) {
  if (!result || result.missingPrices) return '—';
  return money(result.missingFees ? result.gross : result.gross - result.fee, true);
}

function metric(label, value, confidential = true) {
  return `<div><dt>${label}</dt><dd class="number"${confidential ? ' data-private' : ''}>${value}</dd></div>`;
}

function renderEarnings() {
  const { today, daily, month, total, results } = statement(mode);
  const firstGap = results.findIndex(row => row.value.missingPrices);
  const covered = firstGap < 0 ? results : results.slice(0, firstGap);
  const through = covered.at(-1)?.day;
  text('priced-through', through ? `计价至 ${dayLabel(through)}` : `起算 ${dayLabel(plan.day)} · 待首个计价日`);
  text('daily', shownNet(daily));
  const coveredMonth = covered.filter(row => row.day.slice(0, 7) === today.slice(0, 7));
  text('month', coveredMonth.length ? shownNet(firstGap < 0 ? month : addDays(coveredMonth)) : '—');
  text('total', through ? shownNet(firstGap < 0 ? total : addDays(covered)) : '—');
  text('close-amount', shownNet(statement('close').daily));
  const note = [];
  note.push(mode === 'close' ? '末日按收盘估算，前序按结算' : '按日终结算');
  if (daily?.missingPrices) note.push('本交易日计价待补');
  if (firstGap >= 0 && through) note.push('累计暂留截至最后连续计价日');
  if (total.missingFees) note.push('手续费未齐，展示已知毛盈亏');
  if (daily?.unsplit) note.push('部分盈亏待补指数采样');
  text('earn-note', note.join(' · '));
  text('today-label', `${dayLabel(today)}收益`);
  const breakdown = {
    daily: daily?.missingPrices ? null : daily,
    month: coveredMonth.length ? addDays(coveredMonth) : null,
    total: through ? addDays(covered) : null
  }[period];
  get('split').innerHTML = [
    ['指数贡献', 'index'], ['贴水贡献', 'basis'], ['结算价差调整', 'bridge'],
    ['未拆分盈亏', 'unsplit'], ['已录手续费', 'fee']
  ].map(([name, key]) => metric(name, money(breakdown?.[key], key !== 'fee'))).join('');
}

function cell(label, value, confidential = false) {
  return `<td${label ? ` data-label="${label}"` : ''}${confidential ? ' data-private' : ''}>${value}</td>`;
}

function renderPositions() {
  const today = asOf();
  const positions = heldThrough(today);
  let notional = 0;
  let missing = false;
  let exposureWeight = 0;
  get('positions').innerHTML = [...positions].map(([code, size]) => {
    const current = market(code, today);
    const valuation = mark(code, today, 'settle');
    const weight = products[plan.product][1] * size;
    const exposure = valuation ? valuation.price * weight : null;
    notional += exposure ?? 0;
    exposureWeight += weight;
    missing ||= exposure == null;
    const spread = current?.index == null ? '—' : `${format.format(current.index - current.close)} 点`;
    return `<tr>${cell('', code, true)}${cell('多头手数', lots(size), true)}${cell('收盘 / 结算', `${current ? format.format(current.close) : '—'} / ${valuation ? format.format(valuation.price) : '—'}`)}${cell('收盘贴水', spread)}${cell('名义敞口', money(exposure), true)}${cell('最后交易日', dayLabel(expiries[code.slice(2)]))}</tr>`;
  }).join('') || '<tr><td colspan="6">当前空仓</td></tr>';
  text('position-note', `${products[plan.product][0]} · ${products[plan.product][1]} 元 / 点 · ${dayLabel(today)}行情`);
  renderFunds(missing ? null : notional, exposureWeight, today);
  renderRoll(positions, today);
}

function renderFunds(notional, exposureWeight, today) {
  const funds = plan.funds;
  const fresh = funds?.date === today && funds.fills === plan.fills.length && get('fixture').value !== 'stale';
  const equity = fresh ? funds.equity : null;
  const leverage = equity > 0 && notional != null ? `${format.format(notional / equity)} 倍` : '—';
  const used = equity > 0 && funds.margin != null ? `${format.format((funds.margin + (funds.order ?? 0)) / equity * 100)}%` : '—';
  const metrics = [['账户权益', money(funds?.equity)], ['名义敞口', money(notional)], ['名义杠杆', leverage],
    ['券商可用资金', money(funds?.available)], ['已用保证金', money(funds?.margin)], [funds?.order == null ? '已用保证金占比' : '资金使用率', used]];
  get('funds').innerHTML = metrics.map(([name, value]) => metric(name, value)).join('');
  const low = fresh && funds.available != null && funds.available < (plan.roll?.floor ?? 0);
  text('fund-note', funds ? `券商快照 · ${dayLabel(funds.date)}${fresh ? '' : ' · 资金已过期，待核对'}${low ? ' · 低于可用资金提醒线' : ''}` : '待核对券商结算单');
  const sample = market(`${plan.product}2612`, today);
  const loss = sample?.index == null ? null : sample.index * exposureWeight * stress / 100;
  text('stress-result', fresh && funds.available != null && loss != null ? `估计损失 ${money(loss)} · 预计剩余 ${money(funds.available - loss)} · 基差与保证金假定不变` : '待补同日资金与指数后计算情景余量');
}

function renderRoll(positions, today) {
  const { roll } = plan;
  const watched = roll?.old || positions.keys().next().value;
  const expiry = watched ? expiries[watched.slice(2)] : null;
  const oldLeft = roll ? positions.get(roll.old) ?? 0 : 0;
  const nextSize = roll?.code ? positions.get(roll.code) ?? 0 : 0;
  const complete = roll && oldLeft === 0 && nextSize >= roll.size;
  const toExpiry = tradingDays.includes(expiry) && tradingDays.includes(today) ? tradingDays.filter(date => date > today && date <= expiry).length : null;
  const description = [];
  if (complete) {
    description.push(roll.code ? '本次换月已核对，可设置下一期' : '本期平仓已核对');
  } else if (roll && oldLeft && expiry && today > expiry) {
    description.push('合约到期仍有记录仓位，待核对交割');
  } else if (roll) {
    description.push(`计划 ${dayLabel(roll.day)}`);
    if (toExpiry != null && toExpiry <= roll.lead) description.push(`距旧仓最后交易日 ${toExpiry} 个交易日`);
  } else {
    description.push(expiry ? `最后交易日 ${dayLabel(expiry)} · 待确认下一期` : '有持仓后可安排下一期');
  }
  text('roll-state', description.join(' · '));
  get('legs').innerHTML = roll ? [
    ['close', roll.old, oldLeft, '平旧仓', oldLeft ? `剩 ${lots(oldLeft)}` : '已平仓'],
    ...(roll.code ? [['open', roll.code, Math.max(0, roll.size - nextSize), '开新仓', `已录 ${lots(nextSize)} / 目标 ${lots(roll.size)}`]] : [])
  ].map(([side, code, left, label, detail]) => {
    const ratio = side === 'close' ? (left ? 0 : 100) : Math.min(100, 100 * nextSize / roll.size);
    const button = left ? `<button type="button" class="btn-paper text-xs" data-leg="${side}" data-code="${code}">记${label}</button>` : '';
    return `<div class="leg"><div class="row"><h3>${label} <span class="number" data-private>${code}</span></h3>${button}</div><div class="track" aria-hidden="true" data-private><span style="width:${ratio}%"></span></div><p class="muted" data-private>${detail}</p></div>`;
  }).join('') : '';
  get('schedule').disabled = !positions.size || get('privacy').checked;
}

function renderHistory() {
  text('opening', `起算 ${dayLabel(plan.day)} · ${plan.size ? '接入已有持仓' : '从首笔成交起算'}`);
  get('events').innerHTML = plan.fills.map(fill => `<tr>${cell('', dayLabel(fill.day))}${cell('事项', `${fill.side === 'open' ? '开仓' : '平仓'} ${fill.code}`, true)}${cell('手数', lots(fill.size), true)}${cell('实际均价', format.format(fill.price), true)}${cell('手续费', money(fill.fee), true)}</tr>`).join('') || '<tr><td colspan="5">还未记入新成交</td></tr>';
  const funds = plan.funds;
  const result = funds ? addDays(statement('settle').results.filter(row => row.day <= funds.date)) : null;
  const canCompare = funds?.date > plan.day && funds.equity != null && funds.flow != null && plan.equity != null && !result.missingFees && !result.missingPrices;
  if (!canCompare) {
    text('reconciliation', '对账待补起算权益、当日结算或期间净出入金');
    return;
  }
  const estimated = plan.equity + funds.flow + result.gross - result.fee;
  text('reconciliation', `${dayLabel(funds.date)} · 估算权益 ${money(estimated)} · 券商权益 ${money(funds.equity)} · 对账差额 ${money(funds.equity - estimated, true)}`);
}

function render() {
  get('book').hidden = !plan;
  get('empty').hidden = Boolean(plan);
  text('start', plan ? '重开示例' : '开始记录');
  if (!plan) return;
  renderEarnings();
  renderPositions();
  renderHistory();
}

function options(choices) {
  return choices.map(([value, label]) => `<option value="${value}">${label}</option>`).join('');
}

function select(name, label, choices, confidential = false) {
  return `<label class="field-label"${confidential ? ' data-private' : ''}>${label}<select class="field-input" name="${name}">${options(choices)}</select></label>`;
}

function input(name, label, type, attributes = '', confidential = true) {
  return `<label class="field-label"${confidential ? ' data-private' : ''}>${label}<input class="field-input ${type === 'number' ? 'field-input-num' : ''}" name="${name}" type="${type}" ${attributes}></label>`;
}

function contractChoices(product, after = '', showQuotes = false) {
  return Object.keys(expiries).filter(month => `${product}${month}` > after).map(month => {
    const code = `${product}${month}`;
    const quote = showQuotes ? market(code, plan ? asOf() : sampleDay) : null;
    const basis = quote?.index == null ? '' : ` · 收盘贴水 ${quote.index - quote.close} 点`;
    return [code, showQuotes ? `${code} · ${dayLabel(expiries[month])}${basis}` : code];
  });
}

const settlementInput = () => input('equity', '券商结算后权益（元，可补）', 'number', 'step="0.01"');
const feeInput = () => input('fee', '手续费（元，留空表示未知）', 'number', 'min="0" step="0.01"');
const priceInput = () => input('price', '真实成交均价（点）', 'number', 'required min="0.01" step="0.01"');
const indexInput = () => input('index', '成交时的指数点位（可选）', 'number', 'min="0.01" step="0.01"');
const sizeInput = label => input('size', label, 'number', 'required min="1" step="1" value="1"');
const form = get('editor-form');

function field(name) { return form.elements.namedItem(name); }

function openEditor(kind, defaults = {}) {
  editor = kind;
  const labels = { start: '开始一轮滚动', fill: '记一笔汇总成交', plan: '设置下一期', funds: '核对券商结算单' };
  text('editor-title', labels[kind]);
  text('save', kind === 'start' ? '建立滚动记录' : '保存');
  const dayInput = (name, label, date) => input(name, label, 'date', `required value="${date}"`, false);
  const currentDay = plan ? asOf() : sampleDay;
  const openPositions = plan ? heldThrough(currentDay) : new Map();
  const watching = [...openPositions.keys()];
  const old = watching[0] ?? plan?.roll?.old;
  const templates = {
    start: () => [
      select('product', '指数品种', Object.entries(products).map(([key, value]) => [key, `${key} · ${value[0]}`])),
      select('startType', '起始方式', [['carry', '接入已有持仓'], ['new', '从第一笔成交开始']]),
      dayInput('day', '起算权益交易日', baseDay), settlementInput(),
      select('code', '合约', contractChoices('IM'), true), sizeInput('多头仓位（手）'),
      `<div class="span-all form-grid" id="first-fill" hidden>${dayInput('fillDay', '首笔成交交易日', sampleDay)}${priceInput()}${feeInput()}${indexInput()}</div>`
    ],
    fill: () => [
      select('side', '成交方向', [['open', '开多 / 加仓'], ['close', '平多 / 减仓']]),
      select('code', '成交合约', contractChoices(plan.product), true),
      dayInput('day', '成交交易日', currentDay), sizeInput('成交手数'), priceInput(), feeInput(), indexInput()
    ],
    plan: () => [
      select('old', '要平的合约', (watching.length ? watching : [old]).map(code => [code, code]), true),
      select('cycle', '滚动频率', [['month', '按月'], ['quarter', '季月'], ['manual', '自选合约'], ['stop', '只平仓，结束本轮']]),
      select('code', '下一期合约', contractChoices(plan.product, old), true), sizeInput('下一期目标手数'),
      dayInput('day', '预定换月日', old === `${plan.product}2612` ? '2026-12-17' : currentDay),
      input('lead', '提前提醒（交易日）', 'number', 'required min="1" max="20" value="5"', false),
      input('floor', '可用资金提醒线（元）', 'number', 'required min="0" value="100000"')
    ],
    funds: () => [
      dayInput('day', '结算交易日', currentDay), settlementInput(),
      input('margin', '已用保证金（元）', 'number', 'min="0" step="0.01"'),
      input('available', '券商可用资金（元）', 'number', 'step="0.01"'),
      input('order', '挂单保证金（元）', 'number', 'min="0" step="0.01"'),
      input('flow', '自起算日净出入金（元）', 'number', 'step="0.01"')
    ]
  };
  get('editor-fields').innerHTML = templates[kind]().join('');
  for (const [key, value] of Object.entries(defaults)) field(key).value = value;
  if (kind === 'start') updateStart();
  if (kind === 'plan') updateCandidates();
  if (kind === 'fill') updateFillContracts();
  get('editor-error').hidden = true;
  get('editor').showModal();
}

function updateStart() {
  const first = field('startType').value === 'new';
  const block = get('first-fill');
  block.hidden = !first;
  for (const item of block.querySelectorAll('input')) item.disabled = !first;
  field('code').innerHTML = options(contractChoices(field('product').value));
}

function updateCandidates() {
  const cycle = field('cycle').value;
  const prior = field('code').value;
  let choices = contractChoices(plan.product, field('old').value);
  if (cycle === 'quarter') choices = choices.filter(([code]) => ['03', '06', '09', '12'].includes(code.slice(-2)));
  field('code').innerHTML = options([['', '选择下一期合约'], ...choices]);
  if (choices.some(([code]) => code === prior)) field('code').value = prior;
  get('candidate-quotes')?.remove();
  if (cycle !== 'stop' && choices.length) {
    const notes = document.createElement('div');
    notes.id = 'candidate-quotes';
    notes.className = 'span-all muted';
    const available = new Set(choices.map(([code]) => code));
    for (const [code, label] of contractChoices(plan.product, field('old').value, true)) {
      if (!available.has(code)) continue;
      const line = document.createElement('p');
      line.textContent = label;
      notes.append(line);
    }
    field('floor').closest('label').after(notes);
  }
  for (const name of ['code', 'size']) {
    field(name).disabled = cycle === 'stop';
    field(name).closest('label').hidden = cycle === 'stop';
  }
}

function updateFillContracts() {
  const prior = field('code').value;
  const day = field('day').value;
  const choices = contractChoices(plan.product).filter(([code]) => field('side').value === 'open' || heldThrough(day).has(code));
  field('code').innerHTML = options([['', '选择合约'], ...choices]);
  if (choices.some(([code]) => code === prior)) field('code').value = prior;
}

form.addEventListener('change', event => {
  const key = event.target.name;
  if (editor === 'start' && ['startType', 'product'].includes(key)) updateStart();
  if (editor === 'plan' && ['cycle', 'old'].includes(key)) updateCandidates();
  if (editor === 'fill' && ['side', 'day'].includes(key)) updateFillContracts();
});

function complain(message) {
  text('editor-error', message);
  get('editor-error').hidden = false;
}

function fillsAreValid(fills) {
  const positions = new Map([[plan.code, plan.size]]);
  for (const fill of fills) {
    const size = (positions.get(fill.code) ?? 0) + (fill.side === 'open' ? fill.size : -fill.size);
    if (size < 0) return false;
    positions.set(fill.code, size);
  }
  return true;
}

form.addEventListener('submit', event => {
  event.preventDefault();
  const values = new FormData(form);
  const read = key => values.get(key);
  const num = key => read(key) ? Number(read(key)) : null;
  const fillAt = (day, side) => ({ day, side, code: read('code'), size: num('size'), price: num('price'), fee: num('fee'), index: num('index') });
  const day = read('day');
  let message;
  if (editor === 'start') {
    const first = read('startType') === 'new';
    if (first && read('fillDay') <= day) return complain('首笔成交的交易日须在起算权益日期之后。');
    if ((first ? read('fillDay') : day) > expiries[read('code').slice(2)]) return complain('记录日期须在合约最后交易日以内。');
    const equity = num('equity');
    plan = { product: read('product'), day, equity, code: read('code'), size: first ? 0 : num('size'),
      fills: first ? [fillAt(read('fillDay'), 'open')] : [], funds: equity == null ? null : { date: day, equity, fills: 0 }, roll: null };
    mode = 'settle';
    for (const button of document.querySelectorAll('[data-mode]')) button.setAttribute('aria-pressed', button.dataset.mode === mode);
    showView('overview');
    message = '滚动记录已建立';
  } else if (editor === 'fill') {
    const fill = fillAt(day, read('side'));
    if (!fill.code) return complain('请选择成交合约。');
    if (day <= plan.day || day > expiries[fill.code.slice(2)]) return complain('成交交易日须晚于起算日，并在合约最后交易日以内。');
    const combined = [...plan.fills, fill].sort((a, b) => a.day.localeCompare(b.day));
    if (!fillsAreValid(combined)) return complain('平仓手数超过该合约当时的仓位。');
    plan.fills = combined;
    message = `${fill.side === 'open' ? '开仓' : '平仓'}成交已记录`;
  } else if (editor === 'plan') {
    const closeOnly = read('cycle') === 'stop';
    if (!closeOnly && !read('code')) return complain('请选择下一期合约，或选择本期平仓后结束。');
    if (day < asOf() || day > expiries[read('old').slice(2)]) return complain('预定换月日在当前交易日至旧仓最后交易日之间。');
    plan.roll = { old: read('old'), code: closeOnly ? null : read('code'), day, size: closeOnly ? 0 : num('size'), cycle: read('cycle'), lead: num('lead'), floor: num('floor') };
    message = '下一期安排已保存';
  } else {
    if (day < plan.day) return complain('结算日须在起算交易日或之后。');
    plan.funds = { date: day, equity: num('equity'), margin: num('margin'), available: num('available'), order: num('order'), flow: num('flow'), fills: plan.fills.length };
    message = '券商结算快照已核对';
  }
  get('editor').close();
  render();
  text('feedback', message);
});

function showView(view) {
  for (const button of document.querySelectorAll('[data-view]')) {
    const selected = button.dataset.view === view;
    get(button.dataset.view).hidden = !selected;
    button.setAttribute('aria-pressed', selected);
  }
}

for (const button of document.querySelectorAll('[data-mode], [data-period], [data-stress], [data-view]')) {
  button.addEventListener('click', () => {
    if (button.dataset.view) return showView(button.dataset.view);
    const group = ['mode', 'period', 'stress'].find(key => key in button.dataset);
    for (const other of document.querySelectorAll(`[data-${group}]`)) other.setAttribute('aria-pressed', other === button);
    if (group === 'mode') mode = button.dataset.mode;
    else if (group === 'period') period = button.dataset.period;
    else stress = Number(button.dataset.stress);
    render();
  });
}

get('fixture').addEventListener('change', render);
get('privacy').addEventListener('change', event => {
  document.body.classList.toggle('priv-on', event.target.checked);
  for (const id of ['start', 'move', 'check', 'add-history']) get(id).disabled = event.target.checked;
  get('legs').inert = event.target.checked;
  render();
});
get('cancel').addEventListener('click', () => get('editor').close());
get('start').addEventListener('click', () => openEditor('start'));
get('move').addEventListener('click', () => openEditor('fill'));
get('add-history').addEventListener('click', () => openEditor('fill'));
get('check').addEventListener('click', () => openEditor('funds'));
get('schedule').addEventListener('click', () => openEditor('plan'));
get('legs').addEventListener('click', event => {
  const button = event.target.closest('button[data-leg]');
  if (button) openEditor('fill', { side: button.dataset.leg, code: button.dataset.code, day: plan.roll.day });
});

if (new URLSearchParams(location.search).get('view') === 'empty') plan = null;
render();
