'use strict';

const get = id => document.getElementById(id);
const text = (id, value) => { get(id).textContent = value; };
const params = new URLSearchParams(location.search);
const previewKey = 'v144-futures-accounts';
const directory = params.has('account') ? JSON.parse(sessionStorage.getItem(previewKey)) : null;
const selectedAccount = directory?.find(item => String(item.id) === params.get('account'));
const baseDay = '2026-12-11';
const sampleDay = '2026-12-14';
const products = { IM: ['中证1000', 200, 1], IC: ['中证500', 200, 0.9], IF: ['沪深300', 300, 0.7] };
const cycles = { month: '隔月滚', quarter: '隔Q滚', manual: '自选周期' };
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
const amountClass = value => value.startsWith('+') ? ' num-pos' : value.startsWith('−') ? ' num-neg' : '';
const dayLabel = date => date ? `${Number(date.slice(5, 7))} 月 ${Number(date.slice(8))} 日` : '—';
const lots = value => `${value} 手`;
let plans = [
  { id: 1, product: 'IC', cycle: 'month', day: baseDay, code: 'IC2612', size: 2, fills: [], roll: { code: 'IC2701', day: '2026-12-16', size: 2, old: 'IC2612', lead: 5 } },
  { id: 2, product: 'IM', cycle: 'quarter', day: baseDay, code: 'IM2612', size: 1, fills: [], roll: { code: 'IM2703', day: '2026-12-17', size: 1, old: 'IM2612', lead: 5 } }
];
let nextId = 3;
let account = {
  booked: 2000000,
  opening: { day: baseDay, equity: 2000000, kind: 'settled' },
  funds: { date: sampleDay, equity: 2022400, margin: 397824, available: 1624576, order: 0, flow: 0, floor: 100000, scope: 'all', revision: 0 },
  movements: [],
  revision: 0
};
let mode = 'settle';
let period = 'daily';
let stress = 5;
let editor = null;
let editorTrigger = null;
let editorPlan = null;

function saveDirectoryOpening() {
  if (!selectedAccount) return;
  selectedAccount.opening = account.opening;
  selectedAccount.balance = account.booked;
  sessionStorage.setItem(previewKey, JSON.stringify(directory));
}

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
  return [sampleDay, account.opening?.day, account.funds?.date, ...account.movements.map(move => move.day),
    ...plans.flatMap(plan => [plan.day, ...plan.fills.map(fill => fill.day)])].filter(Boolean).sort().at(-1);
}

function heldThrough(plan, day) {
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

function addSegment(result, initial, end, weight) {
  if (!initial || !end) {
    result.missingPrices = true;
    return;
  }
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

function calculateDay(plan, day, prior, basis) {
  const result = newResult();
  const queues = new Map();
  const multiplier = products[plan.product][1];
  for (const [code, size] of heldThrough(plan, prior)) {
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
      addSegment(result, position.initial, exec, closed * multiplier);
      remaining -= closed;
      position.size -= closed;
      if (!position.size) queue.shift();
    }
  }
  for (const [code, queue] of queues) {
    if (!queue.length) continue;
    const ending = mark(code, day, basis);
    for (const position of queue) addSegment(result, position.initial, ending, position.size * multiplier);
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

function statement(basis, positions = plans) {
  const today = asOf();
  const days = [...new Set([...tradingDays, ...plans.flatMap(plan => [plan.day, ...plan.fills.map(fill => fill.day)]), today])].sort();
  const results = days.flatMap((day, index) => {
    if (day > today) return [];
    const active = positions.filter(plan => day >= plan.day);
    if (!active.length) return [];
    const dayBasis = day === today ? basis : 'settle';
    const rows = active.map(plan => {
      if (plan.day === day && plan.size) return { value: newResult() };
      return { value: calculateDay(plan, day, days[index - 1] ?? '', dayBasis) };
    });
    return [{ day, value: addDays(rows) }];
  });
  return { today, results, daily: results.at(-1)?.value, total: addDays(results), month: addDays(results.filter(row => row.day.slice(0, 7) === today.slice(0, 7))) };
}

function shownNet(result) {
  if (!result || result.missingPrices) return '—';
  return money(result.missingFees ? result.gross : result.gross - result.fee, true);
}

function metric(label, value, confidential = true, emphasis = false) {
  return `<div${emphasis ? ' class="roll-line-main"' : ''}><dt>${label}</dt><dd class="font-mono tnum${amountClass(value)}"${confidential ? ' data-priv' : ''}>${value}</dd></div>`;
}

function renderEarnings() {
  const { today, daily, month, total, results } = statement(mode);
  const firstGap = results.findIndex(row => row.value.missingPrices);
  const covered = firstGap < 0 ? results : results.slice(0, firstGap);
  const through = covered.at(-1)?.day;
  const earliest = plans.map(plan => plan.day).sort()[0];
  text('priced-through', through ? `计价至 ${dayLabel(through)}` : `起算 ${dayLabel(earliest)} · 待首个计价日`);
  text('daily', shownNet(daily));
  const coveredMonth = covered.filter(row => row.day.slice(0, 7) === today.slice(0, 7));
  text('month', coveredMonth.length ? shownNet(firstGap < 0 ? month : addDays(coveredMonth)) : '—');
  text('total', through ? shownNet(firstGap < 0 ? total : addDays(covered)) : '—');
  text('close-amount', shownNet(statement('close').daily));
  get('close-reference').hidden = mode === 'close';
  for (const id of ['daily', 'month', 'total', 'close-amount']) {
    const value = get(id).textContent;
    get(id).classList.toggle('num-pos', value.startsWith('+'));
    get(id).classList.toggle('num-neg', value.startsWith('−'));
  }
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
  ].map(([name, key]) => metric(name, money(breakdown?.[key], key !== 'fee'), true, key === 'index' || key === 'basis')).join('');
}

function cell(label, value, confidential = false, style = 'num') {
  return `<td class="${style}"${label ? ` data-label="${label}"` : ''}><span${confidential ? ' data-priv' : ''}>${value}</span></td>`;
}

function renderPositions() {
  const today = asOf();
  let notional = 0;
  let missing = false;
  let stressBase = 0;
  let activeCount = 0;
  const expanded = new Set([...get('positions').querySelectorAll('details[open]')].map(item => item.id));
  const disabled = get('privacy').checked ? ' disabled' : '';
  const sections = plans.map(plan => {
    const positions = heldThrough(plan, today);
    if (positions.size) activeCount++;
    const [indexName, multiplier] = products[plan.product];
    const rows = [...positions].map(([code, size]) => {
      const current = market(code, today);
      const valuation = mark(code, today, 'settle');
      const weight = multiplier * size;
      const exposure = valuation ? valuation.price * weight : null;
      notional += exposure ?? 0;
      missing ||= exposure == null;
      stressBase = current?.index == null || stressBase == null ? null : stressBase + current.index * weight;
      const spread = current?.index == null ? '—' : `${format.format(current.index - current.close)} 点`;
      return `<tr>${cell('', code, true, 'm-title font-mono tnum')}${cell('', lots(size), true, 'm-badge num')}${cell('收盘 / 结算', `${current ? format.format(current.close) : '—'} / ${valuation ? format.format(valuation.price) : '—'}`)}${cell('收盘贴水', spread)}${cell('名义敞口', money(exposure), true)}${cell('最后交易日', dayLabel(expiries[code.slice(2)]))}</tr>`;
    }).join('');
    const contracts = [...positions].map(([code, size]) => `<span><strong>${code}</strong> <span>${lots(size)}</span></span>`).join('');
    const daily = statement(mode, [plan]).daily;
    const result = shownNet(daily);
    const detailsId = `position-details-${plan.id}`;
    const roll = renderRoll(plan, positions, today);
    const schedule = `<button type="button" class="btn-ghost btn-sm" data-action="plan"${!positions.size || disabled ? ' disabled' : ''}>设置下一期</button>`;
    return `<article class="roll-position" data-plan="${plan.id}" aria-labelledby="position-${plan.id}">
      <div class="roll-position-summary">
        <div class="roll-position-identity" data-priv><h3 id="position-${plan.id}"><strong class="font-mono">${plan.product}</strong> ${cycles[plan.cycle]}</h3><p class="roll-muted">${indexName} · 仓位 ${plan.id}</p></div>
        <div class="roll-position-current"><p class="roll-contracts font-mono tnum" data-priv>${contracts || '当前空仓'}</p><p class="roll-muted" data-priv>${roll.summary}</p></div>
        <div class="roll-position-pnl"><p class="roll-muted">${daily?.missingFees ? '本日毛盈亏' : '本日收益'}</p><p class="font-mono tnum${amountClass(result)}" data-priv>${result}</p></div>
        <div class="roll-position-actions"><button type="button" class="btn-paper btn-sm" data-action="fill"${disabled}>记成交</button>${schedule}</div>
      </div>
      <details id="${detailsId}"${expanded.has(detailsId) ? ' open' : ''}>
        <summary>持仓与换月明细</summary>
        ${rows ? `<table class="ledger-table m-cards" aria-label="当前合约"><thead><tr><th scope="col">合约</th><th scope="col" class="num">多头手数</th><th scope="col" class="num">收盘 / 结算</th><th scope="col" class="num">收盘贴水</th><th scope="col" class="num">名义敞口</th><th scope="col" class="num">最后交易日</th></tr></thead><tbody>${rows}</tbody></table>` : ''}
        <div class="roll-memo"><p data-priv><span class="pill pill-${roll.tone}">${roll.status}</span> <span class="roll-muted">${roll.description}</span></p>${roll.legs}</div>
      </details></article>`;
  });
  get('positions').innerHTML = sections.join('');
  text('position-note', `${activeCount} 组在仓 · ${dayLabel(today)}行情`);
  renderFunds(missing ? null : notional, stressBase, today);
}

function freshFunds(today) {
  const { funds } = account;
  return funds?.date === today && funds.revision === account.revision && get('fixture').value !== 'stale' ? funds : null;
}

function equityToAdopt() {
  const funds = freshFunds(asOf());
  return funds?.scope === 'all' && funds.equity != null && funds.equity !== account.booked ? funds : null;
}

function renderFunds(notional, stressBase, today) {
  const { funds } = account;
  const current = freshFunds(today);
  const estimated = estimateEquity(today);
  const confirmed = current?.equity != null;
  const equity = current?.equity ?? estimated;
  const full = funds?.scope === 'all' || (!funds && account.opening?.kind === 'funded');
  const leverage = equity > 0 && notional != null ? `${format.format(notional / equity)} 倍` : '—';
  const used = confirmed && equity > 0 && funds.margin != null ? `${format.format((funds.margin + (funds.order ?? 0)) / equity * 100)}%` : '—';
  const currentMargin = marginReference(today);
  const remaining = estimated != null && currentMargin != null ? estimated - currentMargin : null;
  const available = current?.available;
  const low = available != null && available < (current.floor ?? 0);
  const equityLabel = confirmed ? '券商结算权益' : estimated != null ? '期货估算权益' : funds?.equity != null ? '上次券商权益' : '期货账户权益';
  get('booked-balance').innerHTML = money(account.booked).replace('¥', '<span class="kpi-currency">¥</span>');
  text('balance-date', account.booked == null ? '待确认余额' : '已记入账户账本');
  text('cash-entry', account.opening ? '记入金 / 出金' : '录入账户资金');
  get('adopt-equity').hidden = !equityToAdopt();
  get('adopt-equity').disabled = get('privacy').checked;
  get('balance-metrics').innerHTML = metric(equityLabel, money(equity ?? funds?.equity))
    + metric(current?.margin != null ? '券商已用保证金' : '开仓保证金参考', money(current?.margin ?? currentMargin))
    + metric(available != null ? '券商可用资金' : '参考资金余量', money(available ?? remaining))
    + metric(full ? '账户名义杠杆' : '已记敞口 / 账户权益', leverage, false);
  get('funds').innerHTML = metric(full ? '账户名义敞口' : '已记名义敞口', money(notional))
    + metric('券商可用资金', money(available))
    + metric(funds?.order == null ? '已用保证金占比' : '资金使用率', used, false);
  text('fund-note', current ? `${dayLabel(current.date)} · 券商快照${full ? '' : ' · 收益与敞口仅含已记仓位'}${low ? ' · 低于可用资金提醒线' : ''}`
    : `${funds ? '券商快照待更新' : '待核对券商结算单'}${remaining == null ? '' : ' · 参考余量按估算权益扣除保证金参考'}`);
  get('fund-note').classList.toggle('num-neg', low);
  const loss = stressBase == null ? null : stressBase * stress / 100;
  text('stress-result', available != null && loss != null ? `已记仓位估计损失 ${money(loss)} · 预计剩余 ${money(available - loss)} · 基差与保证金假定不变` : '待补同日资金与指数后计算情景余量');
}

function estimateEquity(date) {
  const { opening, funds, movements } = account;
  if (!opening || date < opening.day || funds?.scope === 'partial') return null;
  if (plans.some(plan => plan.day < opening.day)) return null;
  const funded = opening.kind === 'funded';
  if (!funded && date > opening.day && (funds?.date !== date || funds.flow == null)) return null;
  if (funds?.flow && date > funds.date) return null;
  const inWindow = day => day <= date && (funded ? day >= opening.day : day > opening.day);
  if (!funded && plans.some(plan => plan.fills.some(fill => fill.day === opening.day))) return null;
  const pnl = addDays(statement('settle').results.filter(row => inWindow(row.day)));
  if (pnl.missingFees || pnl.missingPrices) return null;
  const cash = movements.filter(move => inWindow(move.day)).reduce((sum, move) => sum + move.amount, 0);
  const extraCash = funds?.date === date ? funds.flow ?? 0 : 0;
  return opening.equity + cash + extraCash + pnl.gross - pnl.fee;
}

function marginReference(today) {
  if (!account.opening || account.funds?.scope === 'partial') return null;
  const active = plans.filter(plan => heldThrough(plan, today).size);
  if (active.some(plan => plan.day !== today || plan.fills.length !== 1 || plan.margin == null)) return null;
  return active.reduce((sum, plan) => sum + plan.margin, 0);
}

function renderRoll(plan, positions, today) {
  const { roll } = plan;
  const watched = roll?.old || positions.keys().next().value;
  const expiry = watched ? expiries[watched.slice(2)] : null;
  const oldLeft = roll ? positions.get(roll.old) ?? 0 : 0;
  const nextSize = roll?.code ? positions.get(roll.code) ?? 0 : 0;
  const complete = roll && oldLeft === 0 && nextSize >= roll.size;
  const toExpiry = tradingDays.includes(expiry) && tradingDays.includes(today) ? tradingDays.filter(date => date > today && date <= expiry).length : null;
  const description = [];
  let status = positions.size ? '待安排' : '当前空仓';
  let tone = 'brass';
  if (complete) {
    status = '已核对';
    tone = 'forest';
    description.push(roll.code ? '本次换月已核对，可设置下一期' : '本期平仓已核对');
  } else if (roll && oldLeft && expiry && today > expiry) {
    status = '待核对交割';
    tone = 'rust';
    description.push('合约到期仍有记录仓位，待核对交割');
  } else if (roll) {
    status = toExpiry != null && toExpiry <= roll.lead ? '临近到期' : '已安排';
    description.push(`计划 ${dayLabel(roll.day)}`);
    if (toExpiry != null && toExpiry <= roll.lead) description.push(`距旧仓最后交易日 ${toExpiry} 个交易日`);
  } else {
    description.push(expiry ? `最后交易日 ${dayLabel(expiry)} · 待确认下一期` : '有持仓后可安排下一期');
  }
  const legs = roll ? [
    ['close', roll.old, oldLeft, '平旧仓', oldLeft ? `剩 ${lots(oldLeft)}` : '已平仓'],
    ...(roll.code ? [['open', roll.code, Math.max(0, roll.size - nextSize), '开新仓', `已录 ${lots(nextSize)} / 目标 ${lots(roll.size)}`]] : [])
  ].map(([side, code, left, label, detail]) => {
    const action = left
      ? `<button type="button" class="btn-paper btn-sm" data-action="fill" data-leg="${side}" data-code="${code}" data-size="${left}"${get('privacy').checked ? ' disabled' : ''}>记${label}</button>`
      : '<span class="pill pill-forest">已完成</span>';
    return `<div class="roll-leg"><div><h3>${label} <span class="font-mono tnum" data-priv>${code}</span></h3><p class="roll-muted" data-priv>${detail}</p></div>${action}</div>`;
  }).join('') : '';
  const summary = roll && !complete && tone !== 'rust'
    ? `${dayLabel(roll.day)} · ${roll.code ? `换至 ${roll.code}` : '计划平仓'}`
    : (description[0] ?? status);
  return { status, tone, summary, description: description.join(' · '), legs };
}

function renderHistory() {
  const events = plans.flatMap(plan => plan.fills.map(fill => ({ plan, fill }))).sort((a, b) => b.fill.day.localeCompare(a.fill.day));
  get('events').innerHTML = events.map(({ plan, fill }) => `<tr>${cell('', dayLabel(fill.day), false, 'm-title font-mono tnum')}${cell('所属仓位', `${plan.product} · ${cycles[plan.cycle]} · ${plan.id}`, true, 'font-mono')}${cell('', `${fill.side === 'open' ? '开仓' : '平仓'} ${fill.code}`, true, 'm-badge font-mono')}${cell('手数', lots(fill.size), true)}${cell('实际均价', format.format(fill.price), true)}${cell('手续费', money(fill.fee), true)}</tr>`).join('') || '<tr><td colspan="6" class="m-full">暂无成交记录。</td></tr>';
  const { opening, funds, movements } = account;
  const cashRows = movements.slice().sort((a, b) => b.day.localeCompare(a.day)).map(move =>
    metric(`${dayLabel(move.day)} · ${move.amount < 0 ? '出金' : '入金'}`, money(move.amount, true)));
  if (opening) cashRows.push(metric(`${dayLabel(opening.day)} · ${opening.kind === 'funded' ? '起始入金' : '起算权益'}`, money(opening.equity)));
  get('cash-history').innerHTML = cashRows.join('') || '<div><dt>暂无资金记录</dt></div>';
  const estimated = funds?.scope === 'all' ? estimateEquity(funds.date) : null;
  if (estimated == null || funds.equity == null) {
    text('reconciliation', funds?.scope === 'partial' ? '账户还有其他仓位或覆盖待核实，暂无法核对账户总额' : '对账待补起算权益、当日结算或期间净出入金');
    return;
  }
  text('reconciliation', `${dayLabel(funds.date)} · 估算权益 ${money(estimated)} · 券商权益 ${money(funds.equity)} · 对账差额 ${money(funds.equity - estimated, true)}`);
}

function render() {
  get('holdings').hidden = !plans.length;
  get('position-results').hidden = !plans.length;
  get('empty').hidden = Boolean(plans.length);
  get('start').hidden = Boolean(editor);
  text('account-meta', '股指期货 · 人民币');
  if (plans.length) {
    renderEarnings();
    renderPositions();
  } else {
    renderFunds(0, null, asOf());
  }
  renderHistory();
}

function options(choices) {
  return choices.map(([value, label]) => `<option value="${value}">${label}</option>`).join('');
}

function formField(name, label, control, unit = '', note = '') {
  const id = `roll-field-${name}`;
  return `<div class="roll-field"><label class="field-label" id="${id}-label" for="${id}">${label}${unit ? `<span class="roll-unit">${unit}</span>` : ''}</label>${control}
    ${note ? `<p id="${id}-note" class="roll-muted roll-field-note">${note}</p>` : ''}<p id="${id}-error" class="roll-muted roll-field-error" hidden></p></div>`;
}

function select(name, label, choices) {
  return formField(name, label, `<select id="roll-field-${name}" class="field-input" data-lsel name="${name}">${options(choices)}</select>`);
}

function input(name, label, type, attributes = '', unit = '', note = '') {
  const typeStyle = type === 'number' ? 'field-input-num' : 'font-mono tnum';
  const described = note ? ` aria-describedby="roll-field-${name}-note"` : '';
  return formField(name, label, `<input id="roll-field-${name}" class="field-input ${typeStyle}" name="${name}" type="${type}"${described}${type === 'number' ? ' inputmode="decimal"' : ''} ${attributes}>`, unit, note);
}

function contractChoices(product, after = '', showQuotes = false) {
  return Object.keys(expiries).filter(month => `${product}${month}` > after).map(month => {
    const code = `${product}${month}`;
    const quote = showQuotes ? market(code, asOf()) : null;
    const basis = quote?.index == null ? '' : ` · 收盘贴水 ${quote.index - quote.close} 点`;
    return [code, showQuotes ? `${code} · ${dayLabel(expiries[month])}${basis}` : code];
  });
}

const settlementInput = () => input('equity', '券商结算后权益', 'number', 'step="0.01"', '元 · 可后补');
const feeInput = () => input('fee', '手续费', 'number', 'min="0" step="0.01"', '元', '不清楚可留空，确认无费用时填 0。');
const priceInput = () => input('price', '实际成交均价', 'number', 'required min="0.01" step="0.01"', '点');
const indexInput = () => input('index', '成交时的指数点位', 'number', 'min="0.01" step="0.01"', '点 · 可选');
const sizeInput = label => input('size', label, 'number', 'required min="1" step="1" value="1"', '手');
const form = get('editor-form');

function field(name) { return form.elements.namedItem(name); }

function fieldset(title, fields, id = '') {
  return `<fieldset class="retire-fieldset"${id ? ` id="${id}"` : ''}><legend>${title}</legend><div class="retire-form-grid">${fields.join('')}</div></fieldset>`;
}

function openEditor(kind, plan = null, defaults = {}) {
  const adoption = kind === 'adopt' ? equityToAdopt() : null;
  if (kind === 'adopt' && !adoption) return;
  editorTrigger = document.activeElement;
  editor = kind;
  editorPlan = plan;
  const openingBook = kind === 'cash' && selectedAccount && !account.opening;
  const titles = { start: '开仓一个滚贴水', fill: '记成交', plan: '设置下一期', funds: '核对券商结算单', adopt: '确认本期余额',
    cash: openingBook ? '开启滚贴水' : account.opening ? '记入金 / 出金' : '录入账户资金' };
  const saves = { start: '保存仓位', fill: '保存成交', plan: '保存换月安排', funds: '保存结算单', cash: '保存资金记录', adopt: '确认采用' };
  text('editor-title', titles[kind]);
  text('save', openingBook ? '开启滚贴水' : saves[kind]);
  get('editor-position').hidden = !plan && kind !== 'start';
  if (plan) text('editor-position', `${plan.product} · ${cycles[plan.cycle]} · 仓位 ${plan.id}`);
  const dayInput = (name, label, date) => input(name, label, 'date', `required value="${date}"`);
  const currentDay = asOf();
  const openPositions = plan ? heldThrough(plan, currentDay) : new Map();
  const watching = [...openPositions.keys()];
  const old = watching[0];
  const templates = {
    adopt: () => `<dl class="roll-lines" id="adoption-details">
      ${metric('当前本期余额', money(account.booked))}
      ${metric(`${dayLabel(adoption.date)} · 券商结算权益`, money(adoption.equity))}
    </dl>`,
    cash: () => fieldset('资金记录', account.opening ? [
      select('cashType', '资金方向', [['in', '入金'], ['out', '出金']]),
      dayInput('day', '资金到账日', currentDay),
      input('cashAmount', '实际金额', 'number', 'required min="0.01" step="0.01"', '元')
    ] : [
      select('cashType', '资金起点', [['funded', '直接录入初始金额'], ['settled', '使用券商结算后权益']]),
      dayInput('day', '起算日', currentDay),
      input('cashAmount', '初始金额', 'number', 'required min="0" step="0.01"', '元')
    ]),
    start: () => fieldset('标的与周期', [
      select('product', '标的', Object.entries(products).map(([key, value]) => [key, `${key} · ${value[0]}`])),
      select('cycle', '滚动周期', Object.entries(cycles)),
      select('code', '当前合约', contractChoices('IM')), sizeInput('多头手数')
    ]) + fieldset('仓位起始', [
      select('startType', '起始方式', [['new', '记录首笔实际成交'], ['carry', '接入已有持仓']]),
      dayInput('day', '起算交易日', currentDay)
    ]) + fieldset('首笔成交', [priceInput(), feeInput(),
      input('openingMargin', '本组保证金参考', 'number', 'min="0" step="0.01"', '元 · 可选', '填这组手数合计的券商保证金金额。'),
      '<p id="margin-preview" class="roll-margin-preview" role="status" data-priv></p>',
      indexInput()
    ], 'first-fill'),
    fill: () => fieldset('合约与价格', [
      dayInput('day', '成交交易日', currentDay),
      select('side', '成交方向', [['open', '开多 / 加仓'], ['close', '平多 / 减仓']]),
      select('code', '成交合约', contractChoices(plan.product)), sizeInput('成交手数'), priceInput(), feeInput()
    ]) + `<details class="roll-form-extra"><summary>补录成交时的指数</summary>${indexInput()}</details>`,
    plan: () => fieldset('合约与换月日', [
      select('old', '要平的合约', watching.map(code => [code, code])),
      select('intent', '到期安排', [['continue', '继续滚动'], ['stop', '平仓后结束']]),
      select('code', '下一期合约', contractChoices(plan.product, old)), sizeInput('下一期目标手数'),
      dayInput('day', '预定换月日', old === `${plan.product}2612` ? '2026-12-17' : currentDay)
    ]) + fieldset('提醒', [
      input('lead', '提前提醒', 'number', 'required min="1" max="20" value="5"', '交易日')
    ]),
    funds: () => fieldset('结算快照', [
      dayInput('day', '结算交易日', currentDay), settlementInput(),
      input('margin', '已用保证金', 'number', 'min="0" step="0.01"', '元'),
      input('available', '券商可用资金', 'number', 'step="0.01"', '元'),
      input('order', '挂单保证金', 'number', 'min="0" step="0.01"', '元'),
      input('flow', '未记录的净出入金', 'number', 'step="0.01"', '元', '起算后已有资金记录的金额会自动计入。核实没有其他出入金可填 0。'),
      input('floor', '可用资金提醒线', 'number', 'min="0" step="0.01"', '元'),
      select('scope', '账本覆盖范围', [['partial', '有其他仓位或待核实'], ['all', '已记入账户全部仓位']])
    ])
  };
  get('editor-fields').innerHTML = templates[kind]();
  if (kind === 'plan' && plan.roll && watching.includes(plan.roll.old)) {
    const roll = plan.roll;
    defaults = { old: roll.old, intent: roll.code ? 'continue' : 'stop', code: roll.code ?? '', size: roll.size || 1,
      day: roll.day < currentDay ? currentDay : roll.day, lead: roll.lead };
  }
  if (kind === 'plan' && !defaults.size) defaults.size = openPositions.get(old);
  if (kind === 'funds') {
    const { funds } = account;
    defaults = { floor: funds?.floor ?? '', scope: funds?.scope ?? (account.opening?.kind === 'funded' ? 'all' : 'partial') };
    if (funds?.date === currentDay) {
      for (const name of ['equity', 'margin', 'available', 'order', 'flow']) defaults[name] = funds[name] ?? '';
    }
  }
  const candidate = kind === 'plan' ? defaults.code : null;
  if (kind === 'plan') delete defaults.code;
  for (const [key, value] of Object.entries(defaults)) field(key).value = value;
  if (kind === 'start') updateStart();
  if (kind === 'cash') updateCashFields();
  if (kind === 'plan') updateCandidates(candidate);
  if (kind === 'fill') updateFillContracts();
  window.LensSelect.enhanceAll(form);
  for (const control of form.querySelectorAll('select')) {
    const button = control.parentElement.querySelector('.lsel-btn');
    button.id = `${control.id}-button`;
    button.setAttribute('aria-labelledby', `${control.id}-label ${button.id}`);
    get(`${control.id}-label`).htmlFor = button.id;
  }
  get('editor-error').hidden = true;
  get('feedback').hidden = true;
  get('workspace').hidden = true;
  get('start').hidden = true;
  get('preview-options').hidden = true;
  get('privacy').disabled = true;
  get('editor').hidden = false;
  get('editor-title').focus();
}

function updateStart() {
  const first = field('startType').value === 'new';
  const block = get('first-fill');
  block.hidden = !first;
  for (const item of block.querySelectorAll('input')) item.disabled = !first;
  get('roll-field-day-label').textContent = first ? '首笔成交交易日' : '持仓快照交易日';
  const code = field('code');
  const prior = code.value;
  const choices = contractChoices(field('product').value);
  code.innerHTML = options(choices);
  if (choices.some(([value]) => value === prior)) code.value = prior;
  updateMarginPreview();
}

function updateCashFields() {
  if (account.opening) return;
  const settled = field('cashType').value === 'settled';
  get('roll-field-day-label').textContent = settled ? '结算交易日' : '起算日';
  const label = get('roll-field-cashAmount-label');
  label.firstChild.textContent = settled ? '当日结算后权益' : '初始金额';
  field('cashAmount').min = settled ? '' : '0';
}

function updateMarginPreview() {
  const date = field('day').value;
  const current = date === asOf() ? freshFunds(date) : null;
  const margin = marginReference(date);
  const equity = estimateEquity(date);
  const before = current?.available ?? (equity == null || margin == null ? null : equity - margin);
  const reference = field('openingMargin');
  const fee = field('fee');
  const draftMargin = reference.value && reference.validity.valid ? reference.valueAsNumber : null;
  const draftFee = fee.value && fee.validity.valid ? fee.valueAsNumber : null;
  text('editor-position', before == null ? '账户当前可用资金待核对' :
    `${current?.available != null ? '开仓前券商可用资金' : '开仓前参考资金余量'} ${money(before)}`);
  const after = before != null && draftMargin != null ? before - draftMargin - (draftFee ?? 0) : null;
  const parts = after == null ? '填入保证金参考后，可查看开仓后参考资金余量。' :
    `开仓后参考资金余量 ${money(after)}${draftFee == null ? ' · 未扣手续费' : ''} · 成交后以券商结算单为准`;
  text('margin-preview', before == null ? '待补账户资金或核对券商可用资金。' : parts);
  get('margin-preview').classList.toggle('num-neg', after != null && after < 0);
}

function updateCandidates(preselected = null) {
  const { cycle, product } = editorPlan;
  const next = field('code');
  if (field('intent').value === 'stop') {
    for (const name of ['code', 'size']) {
      field(name).disabled = true;
      field(name).closest('.roll-field').hidden = true;
    }
    return;
  }
  const prior = preselected ?? next.value;
  const choices = contractChoices(product, field('old').value, true);
  if (cycle === 'quarter') {
    const isQuarter = code => ['03', '06', '09', '12'].includes(code.slice(-2));
    choices.sort(([a], [b]) => Number(isQuarter(b)) - Number(isQuarter(a)));
  }
  next.innerHTML = options([['', '选择下一期合约'], ...choices]);
  if (choices.some(([code]) => code === prior)) next.value = prior;
  for (const name of ['code', 'size']) {
    field(name).disabled = false;
    field(name).closest('.roll-field').hidden = false;
  }
}

function updateFillContracts() {
  const prior = field('code').value;
  const day = field('day').value;
  const positions = heldThrough(editorPlan, day);
  const choices = contractChoices(editorPlan.product).filter(([code]) => field('side').value === 'open' || positions.has(code));
  field('code').innerHTML = options([['', '选择合约'], ...choices]);
  if (choices.some(([code]) => code === prior)) field('code').value = prior;
}

form.addEventListener('change', event => {
  const key = event.target.name;
  if (editor === 'start' && ['startType', 'product'].includes(key)) updateStart();
  if (editor === 'cash' && key === 'cashType') updateCashFields();
  if (editor === 'plan' && ['intent', 'old'].includes(key)) updateCandidates();
  if (editor === 'fill' && ['side', 'day'].includes(key)) updateFillContracts();
  if (event.target.matches('select')) fieldError(event.target, validationMessage(event.target));
});

form.addEventListener('input', event => {
  const control = event.target;
  if (editor === 'start' && ['day', 'openingMargin', 'fee'].includes(control.name)) updateMarginPreview();
  if (control.matches('input') && get(`${control.id}-error`)?.hidden === false) {
    fieldError(control, validationMessage(control));
  }
});

function validationMessage(control) {
  const { validity } = control;
  if (validity.valid) return '';
  if (validity.valueMissing) return '请填写这一项。';
  if (validity.rangeUnderflow) return `请填写大于或等于 ${control.min} 的数字。`;
  if (validity.rangeOverflow) return `请填写小于或等于 ${control.max} 的数字。`;
  if (validity.stepMismatch) return control.step === '1' ? '请填写整数。' : '请保留最多两位小数。';
  return '请检查填写格式。';
}

function fieldError(control, message) {
  const error = get(`${control.id}-error`);
  if (!error) return control;
  const target = control.parentElement.querySelector('.lsel-btn') ?? control;
  const note = get(`${control.id}-note`);
  error.textContent = message;
  error.hidden = !message;
  target.setAttribute('aria-invalid', Boolean(message));
  const descriptions = [note?.id, message ? error.id : null].filter(Boolean);
  if (descriptions.length) target.setAttribute('aria-describedby', descriptions.join(' '));
  else target.removeAttribute('aria-describedby');
  return target;
}

function complain(message, name) {
  text('editor-error', message);
  get('editor-error').hidden = false;
  if (name) fieldError(field(name), message).focus();
}

function closeEditor() {
  const trigger = editorTrigger;
  const planId = editorPlan?.id;
  const action = trigger?.dataset.action;
  const leg = trigger?.dataset.leg;
  editor = null;
  editorPlan = null;
  get('editor').hidden = true;
  get('workspace').hidden = false;
  get('preview-options').hidden = false;
  get('privacy').disabled = false;
  render();
  const position = planId && get('positions').querySelector(`[data-plan="${planId}"]`);
  const replacement = position && (leg ? position.querySelector(`[data-leg="${leg}"]`) : position.querySelector(`[data-action="${action}"]`));
  const target = trigger?.isConnected ? trigger : replacement || position?.querySelector('summary');
  if (target && !target.disabled && !target.closest('[hidden]')) target.focus();
  else get('page-title').focus();
}

function fillsAreValid(plan, fills) {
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
  const invalid = [...form.elements].filter(control => control.willValidate && !control.validity.valid);
  if (invalid.length) {
    const targets = invalid.map(control => fieldError(control, validationMessage(control)));
    complain('请核对标出的字段后再保存。');
    const details = targets[0].closest('details');
    if (details) details.open = true;
    targets[0].focus();
    return;
  }
  const values = new FormData(form);
  const read = key => values.get(key);
  const num = key => read(key) ? Number(read(key)) : null;
  const fillAt = (day, side) => ({ day, side, code: read('code'), size: num('size'), price: num('price'), fee: num('fee'), index: num('index') });
  const day = read('day');
  const plan = editorPlan;
  let message;
  if (editor === 'adopt') {
    const adoption = equityToAdopt();
    if (!adoption) return complain('结算权益已变化，请返回账户重新核对。');
    account.booked = adoption.equity;
    message = '本期余额已确认';
  } else if (editor === 'cash') {
    const type = read('cashType');
    const amount = num('cashAmount');
    const { opening } = account;
    if (opening) {
      if (day < opening.day || (day === opening.day && opening.kind === 'settled')) {
        return complain('该日期的资金已包含在起算权益内，请选择之后的到账日。', 'day');
      }
      const delta = type === 'out' ? -amount : amount;
      account.movements.push({ day, amount: delta });
      if (account.booked != null) account.booked += delta;
      message = type === 'out' ? '出金已记录' : '入金已记录';
    } else {
      const newBalance = account.booked == null;
      account.opening = { day, equity: amount, kind: newBalance && type === 'funded' ? 'funded' : 'settled' };
      if (newBalance) account.booked = amount;
      saveDirectoryOpening();
      message = selectedAccount ? '滚贴水已开启' : '起算权益已记录';
    }
    account.revision++;
    showView('overview');
  } else if (editor === 'start') {
    const first = read('startType') === 'new';
    if (day > expiries[read('code').slice(2)]) return complain('记录日期须在合约最后交易日以内。', 'day');
    plans.push({ id: nextId++, product: read('product'), cycle: read('cycle'), day, code: read('code'),
      size: first ? 0 : num('size'), fills: first ? [fillAt(day, 'open')] : [],
      margin: first ? num('openingMargin') : null, roll: null });
    account.revision++;
    showView('overview');
    message = '已建立滚贴水仓位';
  } else if (editor === 'fill') {
    const fill = fillAt(day, read('side'));
    if (!fill.code) return complain('请选择成交合约。', 'code');
    if (day < plan.day || (plan.size && day === plan.day) || day > expiries[fill.code.slice(2)]) return complain('成交须在仓位起算后、合约最后交易日以内。', 'day');
    const combined = [...plan.fills, fill].sort((a, b) => a.day.localeCompare(b.day));
    if (!fillsAreValid(plan, combined)) return complain('平仓手数超过本组当时的可平手数。', 'size');
    plan.fills = combined;
    account.revision++;
    message = `${fill.side === 'open' ? '开仓' : '平仓'}成交已记录`;
  } else if (editor === 'plan') {
    const closeOnly = read('intent') === 'stop';
    if (!closeOnly && !read('code')) return complain('请选择下一期合约，或选择本期平仓后结束。', 'code');
    if (day < asOf() || day > expiries[read('old').slice(2)]) return complain('预定换月日在当前交易日至旧仓最后交易日之间。', 'day');
    plan.roll = { old: read('old'), code: closeOnly ? null : read('code'), day, size: closeOnly ? 0 : num('size'), lead: num('lead') };
    message = '下一期安排已保存';
  } else {
    if (account.opening && day < account.opening.day) return complain('结算日须在账户起算日或之后。', 'day');
    account.funds = { date: day, equity: num('equity'), margin: num('margin'), available: num('available'),
      order: num('order'), flow: num('flow'), floor: num('floor'), scope: read('scope'), revision: account.revision };
    message = '券商结算快照已核对';
  }
  closeEditor();
  text('feedback', message);
  get('feedback').hidden = false;
});

function showView(view) {
  for (const button of document.querySelectorAll('[data-view]')) {
    const selected = button.dataset.view === view;
    get(button.dataset.view).hidden = !selected;
    button.setAttribute('aria-selected', selected);
    button.tabIndex = selected ? 0 : -1;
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
  document.documentElement.classList.toggle('privacy', event.target.checked);
  for (const id of ['start', 'cash-entry', 'check', 'history-check']) get(id).disabled = event.target.checked;
  render();
});
document.querySelector('[role="tablist"]').addEventListener('keydown', event => {
  if (!['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(event.key)) return;
  const current = event.target.dataset.view;
  if (!current) return;
  event.preventDefault();
  const next = event.key === 'Home' ? 'overview' : event.key === 'End' ? 'history' : current === 'overview' ? 'history' : 'overview';
  showView(next);
  get(`tab-${next}`).focus();
});
get('cancel').addEventListener('click', closeEditor);
get('start').addEventListener('click', () => openEditor('start'));
get('cash-entry').addEventListener('click', () => openEditor('cash'));
get('check').addEventListener('click', () => openEditor('funds'));
get('adopt-equity').addEventListener('click', () => openEditor('adopt'));
get('history-check').addEventListener('click', () => openEditor('funds'));
get('positions').addEventListener('click', event => {
  const button = event.target.closest('button[data-action]');
  if (!button) return;
  const plan = plans.find(item => item.id === Number(button.closest('[data-plan]').dataset.plan));
  const { action, leg, code, size } = button.dataset;
  openEditor(action, plan, leg ? { side: leg, code, size } : {});
});

const example = params.get('view');
if (example === 'empty' || (selectedAccount && !selectedAccount.sampleBook)) {
  plans = [];
  nextId = 1;
  account = { booked: selectedAccount?.balance ?? null, opening: selectedAccount?.opening ?? null, funds: null, movements: [], revision: 0 };
} else if (example !== 'multi') {
  const { settle, index } = market('IC2612', sampleDay);
  plans = [{ id: 1, product: 'IC', cycle: 'quarter', day: sampleDay, code: 'IC2612', size: 0,
    fills: [{ day: sampleDay, side: 'open', code: 'IC2612', size: 1, price: settle, fee: 0, index }],
    margin: 240000, roll: { code: 'IC2703', day: '2026-12-17', size: 1, old: 'IC2612', lead: 5 } }];
  nextId = 2;
  account = { booked: 700000, opening: { day: sampleDay, equity: 700000, kind: 'funded' }, funds: null, movements: [], revision: 0 };
  if (example === 'settlement') {
    const { settle: nextSettle } = market('IC2612', '2026-12-15');
    const equity = account.booked + (nextSettle - settle) * products.IC[1];
    account.funds = { date: '2026-12-15', equity, margin: 240000, available: equity - 240000, order: 0, flow: 0, scope: 'all', revision: 0 };
  }
}
if (selectedAccount) {
  text('page-title', selectedAccount.name);
  text('account-crumb', selectedAccount.name);
}
render();
if (selectedAccount && !selectedAccount.sampleBook && !account.opening) openEditor('cash');
