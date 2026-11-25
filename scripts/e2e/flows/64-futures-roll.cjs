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
  name: '64-futures-roll', title: '资金、两组持仓、分腿换月与券商权益入账', fixture: 'FUTURES_FIXTURE',
  async run(ui) {
    ui.flow = this.name;
    const { name, args } = fixtureDatabase();
    baseline = execFileSync('mysqldump', ['--no-tablespaces', '--single-transaction', '--skip-lock-tables',
      `--ignore-table=${name}.llm_test_meter`, ...args], { maxBuffer: 16 * 1024 * 1024 });
    const date = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Shanghai' }).format(new Date());
    await ui.goto('/accounts/7');
    await ui.click('[data-futures-roll-link]', '从账户详情进入');
    await ui.click('button[value=enable]', '启用账本');
    const fund = '[data-roll-fund]';
    await ui.fillByName('amount', 700000, fund);
    await ui.selectByName('source', 1, fund);
    await ui.click('button[value=fund]', '经通用划转登记起算资金');
    await ui.visible('[data-flash-ok]', '资金保存成功');
    await ui.seesText('700,000.00', '无仓位时显示起算权益');
    const open = '[data-roll-open]';
    for (const [product, cycle, contract, lots, margin] of [['IC','QUARTER','IC2612',2,240000], ['IM','MONTH','IM2612',1,160000]]) {
      await ui.click('#open-roll > summary', '开仓一个滚贴水');
      await ui.selectByName('product', product, open);
      await ui.selectByName('cycle', cycle, open);
      await ui.fillByName('contract', contract, open);
      await ui.fillByName('lots', lots, open);
      await ui.fillByName('price', 6000, open);
      await ui.fillByName('fee', 0, open);
      await ui.fillByName('margin', margin, open);
      await ui.click('button[value=open]', '保存实际开仓');
      await ui.visible('[data-flash-ok]', '仓位保存成功');
    }
    await ui.assert(await ui.page.locator('[data-roll-group]').count() === 2, '两组仓位独立展示');
    const first = '[data-roll-group]:first-of-type';
    await ui.click(`${first} summary:has-text("安排下一期")`, '从 IC 仓位安排换月');
    const plan = `${first} [data-roll-plan]`;
    await ui.fillByName('lots', 2, plan);
    await ui.fillByName('targetLots', 2, plan);
    await ui.fillByName('target', 'IC2703', plan);
    await ui.fillByName('date', date, plan);
    await ui.fillByName('deadline', date, plan);
    await ui.click(`${first} button[value=plan]`, '保存换月安排');
    const trade = `${first} [data-roll-trade]`;
    await ui.click(`${first} summary:text-is("记成交")`, '进入 IC 成交');
    await ui.selectByName('kind', 'CLOSE', trade);
    await ui.fillByName('contract', 'IC2612', trade);
    await ui.fillByName('price', 6020, trade);
    await ui.fillByName('fee', 0, trade);
    await ui.click(`${trade} button[value=trade]`, '录入部分平仓');
    await ui.seesText('平 IC2612 余 1 手', '旧腿保留剩余手数');
    await ui.seesText('开 IC2703 余 2 手', '新腿不受旧腿部分成交影响');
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
    await ui.click('a:has-text("看收盘价")', '切换收盘价展示');
    await ui.seesText('收盘观察', '页面标明收盘价格口径');
    await ui.assert(db.num(sql) === 704000, '行情口径切换不影响已记余额');
    await ui.page.setViewportSize({ width: 390, height: 844 });
    await ui.assert(await ui.page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), '手机页面无横向溢出');
    await ui.assert(await ui.page.locator('#positions [data-roll-group]').count() === 2, '手机显示两组持仓');
    if (process.env.FUTURES_SCREENSHOT) await ui.page.screenshot({ path: process.env.FUTURES_SCREENSHOT, fullPage: true });
  },
  async cleanup() {
    if (baseline) {
      execFileSync('mysql', fixtureDatabase().args, { input: baseline });
      baseline = undefined;
    }
  },
};
