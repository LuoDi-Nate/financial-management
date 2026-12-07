'use strict';

const db = require('../lib/db.cjs');
const { BASE } = require('../lib/browser.cjs');
const { execFileSync } = require('node:child_process');

let baseline;
function fixtureDatabase() {
  const port = process.env.E2E_DB_PORT || '';
  const host = process.env.E2E_DB_HOST || '127.0.0.1';
  if (process.env.FUTURES_FIXTURE !== '1' || BASE !== 'http://127.0.0.1:20344' || host !== '127.0.0.1' || port !== '33344') {
    throw new Error('请在独立合成库启动本流程并设置 FUTURES_FIXTURE=1');
  }
  const name = process.env.E2E_DB_NAME || 'finance';
  const user = process.env.E2E_DB_USER || 'finance';
  const password = process.env.E2E_DB_PASS || 'finance';
  return { name, args: [`-h${host}`, `-P${port}`, `-u${user}`, `-p${password}`, name] };
}

module.exports = {
  name: '64-futures-roll', title: '空行情开仓、账户划转、分腿换月与券商权益入账', fixture: 'FUTURES_FIXTURE',
  async run(ui) {
    ui.flow = this.name;
    const { name, args } = fixtureDatabase();
    baseline = execFileSync('mysqldump', ['--no-tablespaces', '--single-transaction', '--skip-lock-tables',
      `--ignore-table=${name}.llm_test_meter`, ...args], { maxBuffer: 16 * 1024 * 1024 });
    const date = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Shanghai' }).format(new Date());
    const period = db.num(`SELECT id FROM period WHERE family_id=1 AND status='OPEN'
        AND '${date}' BETWEEN period_start AND period_end ORDER BY period_start DESC LIMIT 1`);
    if (!period) throw new Error('合成账本缺少当前账期');
    const [year, month] = date.split('-').map(Number);
    const contractMonth = offset => new Date(Date.UTC(year, month - 1 + offset, 1)).toISOString().slice(2, 7).replace('-', '');
    const ic = `IC${contractMonth(1)}`, im = `IM${contractMonth(1)}`, next = `IC${contractMonth(4)}`;
    const contracts = Object.fromEntries([[ic, 900], [next, 300], [im, 200]].map(([contract, volume]) =>
      [contract, { contract, close: 6010, settlement: 6000, volume, openInterest: 1000 }]));
    const quotes = JSON.stringify({ date, contracts, indices: { IC: 6030, IM: 6030 } });
    execFileSync('mysql', args, { input: 'DELETE FROM futures_roll_market_day' });
    const wizard = '#account-wizard form';
    const fund = '[data-roll-fund]';
    const open = '[data-roll-open]';
    await ui.goto('/accounts/new');
    await ui.fillByName('displayName', '合成期货账户', wizard);
    await ui.pickLsel('type', 'FUTURES', wizard);
    await ui.assert(await ui.page.locator(`${wizard} select:not([data-lsel])`).count() === 0, '建户下拉全部采用自研控件');
    await ui.click(`${wizard} button.btn-ink`, '在通用表单创建期货账户');
    const account = db.num("SELECT id FROM account WHERE family_id=1 AND type='FUTURES' AND display_name='合成期货账户'");
    await ui.assert(account > 0, '保存为独立期货类型');
    const futuresLink = `[data-futures-roll-link][href="/accounts/${account}/futures-roll"]:visible`;
    await ui.goto('/accounts?type=FUTURES');
    await ui.visible(futuresLink, '桌面账户行可开启滚贴水');
    await ui.assert(await ui.page.locator(futuresLink).innerText() === '开启滚贴水', '未开始时显示开启操作');
    await ui.page.setViewportSize({ width: 390, height: 844 });
    await ui.visible(futuresLink, '手机账户行可开启滚贴水');
    await ui.click(futuresLink, '从手机账户行打开滚贴水三项配置');
    const setup = '[data-roll-setup]';
    await ui.visible(setup, '专用期货账户默认打开简化配置');
    const fields = await ui.page.locator(setup + ' select[name], ' + setup + ' input[name]:not([type=hidden])')
      .evaluateAll(nodes => nodes.map(node => node.name));
    await ui.assert(fields.join(',') === 'product,cycle,price', '配置仅包含标的、目标周期、结算价');
    await ui.assert(await ui.page.locator(setup + ' input[name=price]').inputValue() === '', '无行情时结算价可手填');
    await ui.pickLsel('product', 'IM', setup);
    await ui.fillByName('price', 6000, setup);
    await ui.click(setup + ' button[value=setup]', '一次保存三项配置');
    await ui.visible('[data-roll-setup-summary]', '保存后直接打开策略总览');
    await ui.seesText('等行情更新', '缺行情展示等待状态');
    await ui.assert(await ui.page.locator('[data-roll-broker], [data-roll-adopt], [data-roll-valuation-pending]').count() === 0, '开通后无需确认券商结算单');
    await ui.assert(JSON.parse(db.one('SELECT book_json FROM futures_roll_book WHERE account_id=' + account)).groups.length === 0,
      '仅保存配置不创建真实持仓');
    if (process.env.FUTURES_SCREENSHOT_SIMPLE) await ui.page.screenshot({ path: process.env.FUTURES_SCREENSHOT_SIMPLE, fullPage: true });
    await ui.click('a:text-is("开仓一个滚贴水")', '独立打开真实持仓录入');
    await ui.assert(await ui.page.locator(fund).count() === 0, '开通不要求起算资金');
    await ui.seesText('暂无行情，按合约月份列出', '空缓存显示带来源提示的合约候选');
    await ui.pickLsel('product', 'IM', open);
    await ui.page.waitForFunction(open => document.querySelector(`${open} select[name=contract]`)?.value.startsWith('IM'), open);
    const contractPicker = ui.page.locator(`${open} select[name=contract]`);
    const candidate = im;
    await ui.pickLsel('contract', candidate, open);
    await ui.fillByName('price', 6000, open);
    const retry = `**/accounts/${account}/futures-roll/contracts?*`;
    await ui.page.route(retry, route => route.request().method() === 'POST' ? route.abort() : route.fallback());
    await ui.click(`${open} [data-open-refresh]`, '本页补拉时模拟网络失败');
    await ui.seesText('补拉失败，可继续使用当前列表', '网络失败保留当前列表');
    await ui.assert(await contractPicker.inputValue() === candidate, '失败保留选中合约');
    await ui.assert(await ui.page.locator(`${open} input[name=price]`).inputValue() === '6000', '失败保留已填价格');
    await ui.page.unroute(retry);
    if (process.env.FUTURES_SCREENSHOT_SETUP) await ui.page.screenshot({ path: process.env.FUTURES_SCREENSHOT_SETUP, fullPage: true });
    const transfersBefore = db.num('SELECT COUNT(*) FROM transfer');
    const balance = `SELECT end_balance FROM period_snapshot s JOIN period p ON p.id=s.period_id WHERE s.account_id=${account} AND '${date}' BETWEEN p.period_start AND p.period_end`;
    const beforeOpening = db.num(balance);
    await ui.click(`${open} button[value=open]`, '无行情无资金记录仍可登记实际成交');
    await ui.visible('[data-flash-ok]', '直接开启成功');
    await ui.assert(db.num(balance) === beforeOpening, '开通不创建余额快照');
    await ui.assert(db.num('SELECT COUNT(*) FROM transfer') === transfersBefore, '开通不生成划转');
    await ui.assert(db.num(`SELECT COUNT(*) FROM cash_flow WHERE account_id=${account}`) === 0, '开通不生成账户收支');
    const source = 1;
    const fromBalance = balance.replace(`s.account_id=${account} `, `s.account_id=${source} `);
    const beforeTransfer = db.num(fromBalance);
    await ui.goto(`/entry?account=${source}&period=${period}`);
    const details = ui.page.locator(`#entry-row-${source} details.entry-fold`);
    if (!await details.getAttribute('open').then(value => value !== null)) await details.locator('summary').click();
    const transferForm = `#entry-block-${source} form[hx-post="/entry/${source}/transfer"]`;
    await ui.pickSearchable('toAccountId', String(account), transferForm);
    await ui.fillByName('amount', 120, transferForm);
    const transferResponse = ui.page.waitForResponse(r => new URL(r.url()).pathname === `/entry/${source}/transfer`);
    await ui.click(`${transferForm} button`, '用通用划转从现有账户转入现金');
    await ui.assert((await transferResponse).ok(), '划转成功');
    await ui.assert(db.num('SELECT COUNT(*) FROM transfer') === transfersBefore + 1, '只生成一笔通用划转');
    await ui.assert(db.num(fromBalance) === beforeTransfer - 120 && db.num(balance) === 120, '划转同步两边的余额');
    const afterTransfer = db.num(balance);
    const marked = JSON.stringify({ date, contracts: { ...contracts, [im]: { ...contracts[im], settlement: 6080 } },
      indices: { IC: 6030, IM: 6030 } });
    execFileSync('mysql', args, { input: `REPLACE INTO futures_roll_market_day(trade_date, market_json) VALUES ('${date}', '${marked}')` });
    await ui.goto(`/entry?account=${account}&period=${period}`);
    const refreshEndpoint = '/entry/refresh-stocks';
    const entryRefresh = `button[hx-post="${refreshEndpoint}"]`;
    const waitForRefresh = () => ui.page.waitForResponse(response =>
      new URL(response.url()).pathname === refreshEndpoint && response.request().method() === 'POST', { timeout: 120000 });
    await ui.visible(entryRefresh, '只看期货账户时也显示原估值刷新按钮');
    const entryResult = waitForRefresh();
    await ui.click(entryRefresh, '点击原估值刷新按钮');
    await ui.assert((await entryResult).ok(), '填报按钮实际触发全家刷新');
    await ui.seesText('期货行情', '原按钮反馈包含期货行情');
    await ui.assert(db.num(balance) === afterTransfer + 16000, '刷新把一手期货的净盈亏计入通用余额');

    await ui.goto('/dashboard?range=3M&currency=CNY');
    const dashboardRefresh = 'button[aria-label="刷新全家资产"]';
    await ui.visible(dashboardRefresh, '手机可见净资产卡片右上角的刷新图标');
    const refreshButton = ui.page.locator(dashboardRefresh);
    await refreshButton.click({ trial: true });
    await ui.assert(await refreshButton.evaluate(button => {
      const box = button.getBoundingClientRect();
      const card = button.closest('.kpi-card').getBoundingClientRect();
      return box.right <= card.right && box.left > card.left + card.width / 2
        && box.top >= card.top && box.top < card.top + card.height / 2;
    }), '手机图标位于卡片右上且点得到');
    const dashboardResult = waitForRefresh();
    const redraw = ui.page.waitForResponse(response => {
      const url = new URL(response.url());
      return url.pathname === '/dashboard' && url.searchParams.get('range') === '3M'
        && url.searchParams.get('currency') === 'CNY' && response.request().headers()['hx-request'] === 'true';
    }, { timeout: 120000 });
    await ui.click(dashboardRefresh, '点击净资产卡片刷新图标');
    await ui.assert((await dashboardResult).ok(), '仪表盘使用同一全家刷新接口');
    await ui.assert((await redraw).ok(), '仪表盘刷新后以原币种和时间筛选重绘');
    await ui.seesText('期货行情', '仪表盘显示期货行情拉取反馈');
    await ui.assert(db.num(balance) === afterTransfer + 16000, '仪表盘重复刷新不重复入账');
    await ui.goto('/accounts?type=FUTURES');
    await ui.assert(await ui.page.locator(futuresLink).innerText() === '滚贴水账本', '保存后入口显示账本');
    await ui.click(futuresLink, '从账户簿再次打开滚贴水');
    await ui.click('a:text-is("开仓一个滚贴水")', '打开新增持仓表单');
    const retryResult = ui.page.waitForResponse(response => response.request().method() === 'POST'
      && new URL(response.url()).pathname === `/accounts/${account}/futures-roll/contracts`);
    await ui.click(`${open} [data-open-refresh]`, '通过页面实际补拉合约');
    const response = await retryResult;
    await ui.assert(response.ok() && (await response.json()).contracts.length > 0, '补拉接口返回可用合约');
    await ui.page.setViewportSize({ width: 1440, height: 900 });
    execFileSync('mysql', args, { input: `REPLACE INTO futures_roll_market_day(trade_date, market_json) VALUES ('${date}', '${quotes}')` });
    await ui.goto('/accounts/7');
    await ui.click('[data-futures-roll-link]', '从账户详情进入');
    const existingBalance = `SELECT end_balance FROM period_snapshot s JOIN period p ON p.id=s.period_id WHERE s.account_id=7 AND '${date}' BETWEEN p.period_start AND p.period_end`;
    const previousBalance = db.num(existingBalance);
    for (const [product, cycle, contract, lots, margin] of [['IC','QUARTER',ic,2,240000], ['IM','MONTH',im,1,160000]]) {
      if (product === 'IM') await ui.click('a:text-is("开仓一个滚贴水")', '再开一组滚贴水');
      await ui.pickLsel('product', product, open);
      await ui.pickLsel('cycle', cycle, open);
      await ui.page.waitForFunction(({ open, contract }) =>
        document.querySelector(`${open} select[name=contract]`)?.options[0]?.value === contract, { open, contract });
      await ui.assert(await ui.page.locator(`${open} select[name=contract]`).inputValue() === contract, '默认选择近期主力');
      if (product === 'IC') {
        await ui.assert((await ui.page.locator(`${open} select[name=contract] option`).allTextContents()).includes(`${next} · 次主力`), '显示次主力');
        await ui.pickLsel('contract', next, open);
      }
      await ui.pickLsel('contract', contract, open);
      await ui.fillByName('lots', lots, open);
      if (product === 'IC') {
        await ui.assert(await ui.page.locator(`${open} input[name=price]`).evaluate(input => input.required && !input.value), '新成交要求实际均价');
        await ui.fillByName('price', 6000, open);
      } else {
        await ui.pickLsel('kind', 'BASELINE', open);
        const marketDay = JSON.parse(db.one(`SELECT market_json FROM futures_roll_market_day WHERE trade_date='${date}'`));
        const settlement = marketDay.contracts[im].settlement;
        await ui.assert(await ui.page.locator(`${open} input[name=price]`).evaluate((input, expected) =>
          !input.required && !input.value && Number(input.placeholder) === expected, settlement), '接入已有仓位可采用当日结算价');
      }
      if (product === 'IC') await ui.fillByName('fee', 0, open);
      await ui.click(`${open} summary:has-text("补充数据")`, '打开补充数据');
      await ui.fillByName('margin', margin, open);
      await ui.click('button[value=open]', '保存滚贴水仓位');
      await ui.visible('[data-flash-ok]', '仓位保存成功');
    }
    await ui.assert(db.num(existingBalance) === previousBalance, '已有余额账户开通和新增组都保留原余额');
    await ui.assert(await ui.page.locator('[data-roll-group]').count() === 2, '两组仓位独立展示');
    await ui.assert(await ui.page.locator('[data-roll-fund], [data-roll-settings], [data-roll-trade]').count() === 0, '总览不加载录入或设置表单');
    await ui.click('a:text-is("记录与核对")', '进入记录与核对');
    const first = '[data-roll-group]:first-of-type';
    await ui.click(`${first} summary:has-text("安排下一期")`, '从 IC 仓位安排换月');
    const plan = `${first} [data-roll-plan]`;
    await ui.fillByName('lots', 2, plan);
    await ui.fillByName('targetLots', 2, plan);
    await ui.fillByName('target', next, plan);
    await ui.fillByName('date', date, plan);
    await ui.fillByName('deadline', date, plan);
    await ui.click(`${first} button[value=plan]`, '保存换月安排');
    const close = '[data-roll-close]';
    await ui.click(`${first} [data-roll-close-link]`, '从持仓进入提前平仓');
    await ui.assert(await ui.page.locator(`${close} input[name=lots]`).inputValue() === '2', '默认填入该合约的可平手数');
    await ui.fillByName('lots', 1, close);
    await ui.fillByName('price', 6020, close);
    await ui.fillByName('fee', 0, close);
    await ui.click(`${close} button[value=close]`, '录入部分平仓');
    await ui.seesText(`平 ${ic} 余 1 手`, '旧腿保留剩余手数');
    await ui.seesText(`开 ${next} 余 2 手`, '新腿不受旧腿部分成交影响');
    await ui.click('a:text-is("记录与核对")', '返回记录与核对');
    await ui.click('summary:text-is("登记券商结算单")', '打开结算单录入');
    const broker = '[data-roll-broker]';
    await ui.fillByName('date', date, broker);
    await ui.fillByName('amount', 704000, broker);
    await ui.fillByName('margin', 280000, broker);
    await ui.fillByName('available', 424000, broker);
    await ui.click(`${broker} input[name=whole]`, '确认全账户结算单');
    await ui.click('button[value=broker]', '保存结算单');
    const sql = `SELECT end_balance FROM period_snapshot s JOIN period p ON p.id=s.period_id WHERE s.account_id=7 AND '${date}' BETWEEN p.period_start AND p.period_end`;
    await ui.assert(db.num(sql) !== 704000, '记录结算单后通用余额等待确认');
    await ui.click('button[value=adopt]', '采用券商权益');
    await ui.visible('[data-roll-adopted]', '显示采用回执');
    await ui.assert(db.num(sql) === 704000, '通用本期余额采用 704000');
    await ui.click('a:text-is("总览")', '返回账户总览');
    if (process.env.FUTURES_SCREENSHOT_DESKTOP) await ui.page.screenshot({ path: process.env.FUTURES_SCREENSHOT_DESKTOP, fullPage: true });
    await ui.click('a:has-text("看收盘价")', '切换收盘价展示');
    await ui.seesText('收盘观察', '页面标明收盘价格口径');
    await ui.assert(db.num(sql) === 704000, '行情口径切换不影响已记余额');
    await ui.page.setViewportSize({ width: 390, height: 844 });
    await ui.assert(await ui.page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), '手机页面无横向溢出');
    await ui.assert(await ui.page.locator('#positions [data-roll-group]').count() === 2, '手机显示两组持仓');
    if (process.env.FUTURES_SCREENSHOT) await ui.page.screenshot({ path: process.env.FUTURES_SCREENSHOT, fullPage: true });

    await ui.page.setViewportSize({ width: 1440, height: 900 });
    await ui.goto('/accounts/7/edit');
    await ui.pickLsel('type', 'FUTURES');
    await ui.click('input[name=confirmFuturesConversion]', '确认将已有账户转换为期货类型');
    await ui.click('form[action="/accounts/7/edit"] button.btn-ink', '保存账户类型');
    await ui.assert(db.num("SELECT COUNT(*) FROM account WHERE id=7 AND type='FUTURES'") === 1, '转换沿用原账户标识');
    await ui.assert(db.num(sql) === 704000, '转换保留已采用的余额');
    await ui.goto('/accounts?type=FUTURES');
    await ui.click('[data-futures-roll-link][href="/accounts/7/futures-roll"]:visible', '转换后从账户簿打开原账本');
    await ui.assert(await ui.page.locator('#positions [data-roll-group]').count() === 2, '转换保留原有两组仓位');

    await ui.page.setViewportSize({ width: 390, height: 844 });
    await ui.click(`${first} [data-roll-close-link]`, '手机从持仓进入提前平仓');
    await ui.assert(await ui.page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), '手机平仓表单无横向溢出');
    await ui.fillByName('price', 6030, close);
    await ui.fillByName('fee', 0, close);
    await ui.click(`${close} button[value=close]`, '平掉 IC 组剩余仓位');
    await ui.visible(`${first} :text-is("已平仓")`, '保留已平仓组');
    await ui.visible(`${first} :text-is("累计净收益")`, '保留已平仓组累计收益');
    await ui.assert(await ui.page.locator(`${first} [data-roll-reminder], ${first} [data-roll-close-link]`).count() === 0, '整组平仓后结束换月提醒和提前平仓入口');
    await ui.assert(db.num(sql) === 704000, '登记平仓不会写回通用余额');

    await ui.click('a:text-is("记录与核对")', '进入记录页清理测试误录组');
    const second = '[data-roll-group]:nth-of-type(2)';
    await ui.click(`${second} summary:text-is("删除误录仓位")`, '展开误录组删除确认');
    const confirm = `${second} [data-roll-delete] input[name=confirmDeletion]`;
    await ui.assert(await ui.page.locator(confirm).evaluate(input => input.validity.valueMissing), '删除需要明确勾选确认');
    await ui.click(confirm, '勾选删除确认');
    await ui.click(`${second} button[value=deleteGroup]`, '删除合成 IM 误录组');
    await ui.visible('[data-roll-broker-summary]', '保留券商结算单');
    await ui.assert(await ui.page.locator('#positions [data-roll-group]').count() === 1, '仅删除选中的仓位组');
    await ui.visible(`${first} :text-is("已平仓")`, '另一组平仓历史仍在');
    await ui.assert(db.num(sql) === 704000, '删除误录组时通用余额保留');

    const historical = '2010-05-10';
    const fillHistoricalPosition = async () => {
      await ui.pickLsel('product', 'IF', open);
      await ui.fillByName('date', historical, open);
      await ui.page.waitForFunction(form => document.querySelector(`${form} select[name=contract]`)?.value === 'IF1005', open);
    };
    const readBook = accountId => JSON.parse(db.one(`SELECT book_json FROM futures_roll_book WHERE family_id=1 AND account_id=${accountId}`));
    await ui.goto(`/accounts/${account}/futures-roll`);
    await ui.click('a:text-is("开仓一个滚贴水")', '为新账户补录历史持仓');
    await fillHistoricalPosition();
    await ui.fillByName('price', 3000, open);
    await ui.click(`${open} button[value=open]`, '提交历史实际成交');
    await ui.visible('[data-flash-ok]', '历史实际成交保存成功');
    await ui.assert(readBook(account).groups.some(group => group.trades.some(trade =>
      trade.date === historical && trade.contract === 'IF1005')), '历史成交按原日期和合约入账');

    const recorded = db.num(`SELECT a.id FROM account a JOIN period_snapshot s ON s.account_id=a.id
      JOIN period p ON p.id=s.period_id AND p.family_id=a.family_id
      WHERE a.family_id=1 AND a.id<>7 AND a.id<>${source} AND a.currency='CNY' AND a.archived_at IS NULL
      AND a.type IN ('CASH','STOCK','WEALTH','OTHER') AND '${date}' BETWEEN p.period_start AND p.period_end
      AND NOT EXISTS(SELECT 1 FROM stock_holding h WHERE h.account_id=a.id AND h.archived_at IS NULL)
      AND NOT EXISTS(SELECT 1 FROM broker_link b WHERE b.account_id=a.id AND b.enabled=1)
      ORDER BY a.id LIMIT 1`);
    if (!(recorded > 0)) throw new Error('找不到有余额且可转换的合成账户');
    await ui.goto(`/accounts/${recorded}/edit`);
    await ui.pickLsel('type', 'FUTURES');
    await ui.click('input[name=confirmFuturesConversion]', '确认转换另一个已有余额的账户');
    await ui.click(`form[action="/accounts/${recorded}/edit"] button.btn-ink`, '保存已有余额的期货账户');
    if (!await ui.assert(db.num(`SELECT COUNT(*) FROM account WHERE id=${recorded} AND type='FUTURES'`) === 1,
      '已有余额的账户转换成功')) throw new Error('已有余额的账户转换失败');
    const sourceBalance = balance.replace(`s.account_id=${account} `, `s.account_id=${recorded} `);
    const alreadyRecorded = db.num(sourceBalance);
    await ui.goto('/accounts?type=FUTURES');
    await ui.click(`[data-futures-roll-link][href="/accounts/${recorded}/futures-roll"]:visible`, '开启已有余额的账户');
    await ui.goto('/accounts/' + recorded + '/futures-roll?tab=open');
    await fillHistoricalPosition();
    await ui.assert(await ui.page.locator(`${open} select[name=kind]`).count() === 0, '专用期货账户没有历史接入入口');
    await ui.fillByName('price', 3000, open);
    await ui.click(`${open} button[value=open]`, '补录已有账户的实际成交');
    await ui.visible('[data-flash-ok]', '已有余额的账户开通成功');
    await ui.assert(readBook(recorded).start === historical, '历史日期作为策略起算日');
    await ui.assert(db.num(sourceBalance) === alreadyRecorded, '开通保留已有余额');
    await ui.assert(await ui.page.locator('[data-roll-confirm-opening], [data-roll-adopt]').count() === 0, '总览不强制核对余额');
    await ui.click('a:text-is("配置滚贴水")', '已有持仓可直接配置策略');
    await ui.assert(await ui.page.locator(setup + ' select[name=product]').inputValue() === 'IF', '标的沿用已有持仓');
    await ui.fillByName('price', 3100, setup);
    await ui.click(setup + ' button[value=setup]', '已有持仓无需再录合约和手数');
    await ui.visible('[data-roll-setup-summary]', '已有持仓进入策略总览');
    await ui.click('a:text-is("修改配置")', '进入同一个配置表单');
    await ui.assert(await ui.page.locator(setup + ' input[name=price]').inputValue() === '3100', '重新进入会带回已填结算价');
    await ui.fillByName('price', 3200, setup);
    await ui.click(setup + ' button[value=setup]', '修改结算价');
    await ui.assert(readBook(recorded).setup.contract === 'IF1005' && readBook(recorded).setup.settlement === 3200
      && readBook(recorded).groups[0].trades[0].price === 3000 && db.num(sourceBalance) === alreadyRecorded, '更新策略后沿用原成交及余额');
    await ui.click('a:text-is("记录与核对")', '从记录页打开可选核对');
    await ui.visible('[data-roll-confirm-opening]', '已有余额来源不明时可确认，原余额仍保留');
    await ui.page.setViewportSize({ width: 1440, height: 900 });
    if (process.env.FUTURES_SCREENSHOT_PENDING_DESKTOP) await ui.page.screenshot({ path: process.env.FUTURES_SCREENSHOT_PENDING_DESKTOP });
    await ui.page.setViewportSize({ width: 390, height: 844 });
    await ui.assert(await ui.page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), '手机余额提示没有横向溢出');
    if (process.env.FUTURES_SCREENSHOT_PENDING) await ui.page.screenshot({ path: process.env.FUTURES_SCREENSHOT_PENDING });
    await ui.click('a:text-is("去填写结算单")', '从记录页打开结算单');
    await ui.visible('[data-roll-broker] input[name=amount]', '缺结算单时自动展开填写表单');

    // Simulate a book created before legacy opening equity was retired.
    const legacyStart = '2010-05-11';
    execFileSync('mysql', args, { input: `UPDATE futures_roll_book
      SET book_json=JSON_SET(book_json, '$.start', '${legacyStart}', '$.openingEquity', 500000)
      WHERE family_id=1 AND account_id=7` });
    await ui.goto('/accounts/7/futures-roll');
    await ui.click('a:text-is("开仓一个滚贴水")', '在旧权益账本中补录成交');
    await fillHistoricalPosition();
    await ui.fillByName('price', 3000, open);
    await ui.click(`${open} button[value=open]`, '提交旧权益起算日前的成交');
    await ui.visible('[data-flash-ok]', '旧权益账本补录成功');
    const legacy = readBook(7);
    await ui.assert(legacy.start === legacyStart && legacy.openingEquity === 500000 && legacy.groups.some(group =>
      group.trades.some(trade => trade.date === historical && trade.contract === 'IF1005')), '旧权益基准和历史成交分别保留');
    await ui.assert(db.num(sql) === 704000, '补录保留通用账户余额');

    // Prepare an existing book with a live holding but no automatic valuation checkpoint.
    const live = { id: 'synthetic-live', product: 'IC', cycle: 'MONTH', trades: [
      { id: 'synthetic-first', kind: 'OPEN', contract: ic, date, lots: 1, price: 6000, fee: 0 }
    ] };
    execFileSync('mysql', args, { input: `UPDATE futures_roll_book
      SET book_json=JSON_SET(book_json, '$.groups', CAST('${JSON.stringify([live])}' AS JSON),
          '$.completeCoverage', CAST('true' AS JSON))
      WHERE family_id=1 AND account_id=7;
      DELETE FROM futures_roll_market_day WHERE trade_date='${date}';` });
    await ui.goto('/accounts/7/futures-roll?tab=records#reconcile');
    await ui.visible('[data-roll-adoption-problem]', '已登记的结算单缺结算价时显示原因');
    await ui.assert(await ui.page.locator('button[value=adopt]').count() === 0, '缺价时不显示采用按钮');
    await ui.assert(db.num(sql) === 704000, '缺价时保留已记余额');
    execFileSync('mysql', args, { input: `REPLACE INTO futures_roll_market_day(trade_date, market_json) VALUES ('${date}', '${quotes}')` });
    await ui.page.reload({ waitUntil: 'networkidle' });
    await ui.click('button[value=adopt]', '用已填写的结算单开启自动更新');
    await ui.visible('[data-roll-adopted]', '采用后显示余额已更新');
    await ui.assert(db.num('SELECT COUNT(*) FROM futures_equity_progress WHERE family_id=1 AND account_id=7 AND paused=0') === 1,
      '同一次确认保存自动更新状态');

    const backdated = new Date(Date.parse(date + 'T00:00:00Z') - 7 * 86400000).toISOString().slice(0, 10);
    const openQuote = JSON.stringify({ date: backdated, contracts, indices: {} });
    const latestQuote = JSON.stringify({ date, contracts: { ...contracts, [ic]: { ...contracts[ic], settlement: 5852 } },
      indices: {} });
    execFileSync('mysql', args, { input: `REPLACE INTO futures_roll_market_day(trade_date, market_json)
      VALUES ('${backdated}', '${openQuote}'), ('${date}', '${latestQuote}');` });
    await ui.goto('/accounts/new');
    await ui.fillByName('displayName', '合成期货补录', wizard);
    await ui.pickLsel('type', 'FUTURES', wizard);
    await ui.click(`${wizard} button.btn-ink`, '建立补录开仓回归账户');
    const delayed = db.num("SELECT id FROM account WHERE family_id=1 AND display_name='合成期货补录'");
    const delayedBalance = balance.replace(`s.account_id=${account} `, `s.account_id=${delayed} `);
    execFileSync('mysql', args, { input: `UPDATE period_snapshot SET end_balance=900000
      WHERE period_id=${period} AND account_id=${source};` });
    await ui.goto(`/entry?account=${source}&period=${period}`);
    if (!await details.getAttribute('open').then(value => value !== null)) await details.locator('summary').click();
    await ui.pickSearchable('toAccountId', String(delayed), transferForm);
    await ui.fillByName('amount', 700000, transferForm);
    const fundingResult = ui.page.waitForResponse(r => new URL(r.url()).pathname === `/entry/${source}/transfer`);
    await ui.click(`${transferForm} button`, '给补录账户转入合成资金');
    await ui.assert((await fundingResult).ok() && db.num(delayedBalance) === 700000, '开仓前通用余额为原资金');
    await ui.goto(`/accounts/${delayed}/futures-roll?tab=open`);
    await ui.fillByName('date', backdated, open);
    await ui.pickLsel('product', 'IC', open);
    await ui.pickLsel('contract', ic, open);
    await ui.fillByName('price', 5430, open);
    await ui.fillByName('fee', 0, open);
    await ui.click(`${open} button[value=open]`, '补录七天前的一手 IC 实际成交');
    await ui.visible('[data-flash-ok]', '补录成功并返回总览');
    await ui.seesText('784,400.00', '总览余额即时包含补录开仓的浮盈');
    await ui.assert(db.num(delayedBalance) === 784400, '通用余额已增加 84400');
    await ui.assert(db.num(`SELECT COUNT(*) FROM stock_valuation_event WHERE family_id=1
      AND account_id=${delayed} AND source_tag='SYNC_FUTURES' AND delta=84400`) === 1, '只入账一次估值增量');
    await ui.goto(`/entry?account=${delayed}&period=${period}`);
    const balanceInput = ui.page.locator(`#entry-row-${delayed} input[name=newBalance]`);
    await ui.assert(Number(await balanceInput.inputValue()) === 784400, '填报读取同一个余额');
    await ui.goto('/accounts?type=FUTURES');
    const accountCard = ui.page.locator('.paper-card:visible').filter({ has: ui.page.locator(
      `[data-futures-roll-link][href="/accounts/${delayed}/futures-roll"]`) });
    await ui.assert(await accountCard.getByText('¥784,400', { exact: true }).isVisible(), '账户簿读取同一个余额');
    await ui.goto('/dashboard?range=3M&currency=CNY');
    const finalRefresh = waitForRefresh();
    await ui.click(dashboardRefresh, '从仪表盘重复刷新补录持仓');
    await ui.assert((await finalRefresh).ok() && db.num(delayedBalance) === 784400, '手动刷新不重复计入这笔浮盈');

    // Recreate the earlier version's state: stored position, no booked profit or estimate.
    execFileSync('mysql', args, { input: `DELETE FROM futures_equity_progress WHERE family_id=1 AND account_id=${delayed};
      DELETE FROM stock_valuation_event WHERE family_id=1 AND account_id=${delayed};
      UPDATE period_snapshot SET end_balance=700000, source_tag='MANUAL' WHERE period_id=${period} AND account_id=${delayed};` });
    await ui.goto('/dashboard?range=3M&currency=CNY');
    const recoveryRefresh = waitForRefresh();
    await ui.click(dashboardRefresh, '从仪表盘补算已保存但遗漏估值的成交');
    await ui.assert((await recoveryRefresh).ok() && db.num(delayedBalance) === 784400, '全家刷新会补算存量账户的浮盈');
  },
  async cleanup() {
    if (baseline) {
      execFileSync('mysql', fixtureDatabase().args, { input: baseline });
      baseline = undefined;
    }
  },
};
