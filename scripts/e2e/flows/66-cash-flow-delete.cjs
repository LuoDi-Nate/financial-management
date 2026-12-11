const db = require('../lib/db.cjs');
const {BASE, USER, PASS} = require('../lib/browser.cjs');

let familyId;
let username;
const expenseForm = 'form[action="/entry/expense"]';

module.exports = {
  name: '66-cash-flow-delete',
  title: '单笔支出删除与余额联动',

  async run(ui) {
    ui.flow = this.name;
    username = 'e2e-flow66-' + Date.now();
    // An isolated family makes the same form safe to exercise on beta.
    db.raw(`INSERT INTO family(name, expense_entry_mode) VALUES ('${username}', 'ITEMIZED')`);
    familyId = db.num(`SELECT id FROM family WHERE name='${username}'`);
    db.raw(`INSERT INTO member(family_id, username, password_hash, display_name)
      SELECT ${familyId}, '${username}', password_hash, '回归成员' FROM member WHERE username='${USER}'`);
    const memberId = db.num(`SELECT id FROM member WHERE family_id=${familyId}`);
    db.raw(`INSERT INTO period(family_id, period_type, period_start, period_end)
      VALUES (${familyId}, 'MONTHLY', DATE_FORMAT(CURRENT_DATE, '%Y-%m-01'), LAST_DAY(CURRENT_DATE))`);
    const periodId = db.num(`SELECT id FROM period WHERE family_id=${familyId}`);
    db.raw(`INSERT INTO account(family_id, display_name, type, currency, primary_owner_member_id)
      VALUES (${familyId}, '回归现金账户', 'CASH', 'CNY', ${memberId})`);
    const accountId = db.num(`SELECT id FROM account WHERE family_id=${familyId}`);
    db.raw(`INSERT INTO period_snapshot(period_id, account_id, end_balance, submitted_by, source_tag)
      VALUES (${periodId}, ${accountId}, 1200, ${memberId}, 'MANUAL')`);
    const balance = () => db.num(`SELECT end_balance FROM period_snapshot WHERE period_id=${periodId} AND account_id=${accountId}`);
    const deleted = id => db.num(`SELECT deleted_at IS NOT NULL FROM cash_flow WHERE id=${id}`) === 1;

    await ui.page.context().clearCookies();
    await ui.page.goto(BASE + '/login');
    await ui.page.locator('[name=username]').fill(username);
    await ui.page.locator('[name=password]').fill(PASS);
    await ui.page.locator('button[type=submit]').click();
    await ui.page.waitForURL(url => url.pathname !== '/login');
    const acceptDelete = dialog => dialog.accept();
    ui.page.on('dialog', acceptDelete);

    for (const [linked, note] of [[false, '合成仅记流水'], [true, '合成出账支出']]) {
      await ui.goto(`/entry?period=${periodId}`);
      await ui.choose('accountId', accountId, expenseForm);
      await ui.fillByName('amount', '5', expenseForm);
      await ui.fillByName('note', note, expenseForm);
      await ui.page.locator(`${expenseForm} input[name=affectsBalance]`).setChecked(linked);
      const [saved] = await Promise.all([
        ui.page.waitForResponse(r => r.request().method() === 'POST' && new URL(r.url()).pathname === '/entry/expense'),
        ui.page.locator(`${expenseForm} button[type=submit]`).click(),
      ]);
      await ui.assert(saved.status() === 302, '填报页已保存支出');
      const row = ui.page.locator('[data-flow-list=expense] [data-flow-row]').filter({hasText: note});
      await row.waitFor();
      const total = ui.page.locator('[data-flow-list=expense] > div').filter({hasText: '家庭本月支出'}).locator('[data-priv]');
      await ui.assert((await total.innerText()).includes('5.00'), '本月支出合计计入已保存的流水');
      const id = db.num(`SELECT id FROM cash_flow WHERE period_id=${periodId} AND account_id=${accountId} AND note='${note}'`);
      await ui.assert(db.num(`SELECT affects_balance FROM cash_flow WHERE id=${id}`) === Number(linked),
        '流水保存了余额联动选项');
      await ui.assert(balance() === (linked ? 1195 : 1200), '保存后余额符合余额联动选项');
      await ui.assert(await row.locator('.flow-eff').innerText() === (linked ? '已出账 + 流水' : '仅记流水'),
        '填报页显示实际余额联动状态');

      const action = linked ? `/entry/expense/${id}/delete` : `/entry/cash-flow/${id}/delete`;
      if (!linked) {
        await ui.goto(`/accounts/${accountId}`);
      }
      const [removed] = await Promise.all([
        ui.page.waitForResponse(r => r.request().method() === 'POST' && new URL(r.url()).pathname === action),
        ui.page.locator(`form[action="${action}"] button`).click(),
      ]);
      await ui.assert(removed.status() === 302 && deleted(id), '单笔删除成功');
      await ui.page.locator(`form[action="${action}"] button`).waitFor({state: 'detached'});
      await ui.assert(balance() === 1200, linked ? '已扣余额的支出冲回原值' : '删除仅记流水的支出后余额保持原值');
      await ui.goto(`/entry?period=${periodId}`);
      await ui.assert(await total.count() === 0 && await ui.page.getByText('本期还没录支出', {exact: false}).isVisible(),
        '删除后填报页支出合计与空态更新');
    }
    await ui.goto(`/entry?period=${periodId}`);
    await ui.assert(await ui.page.locator('[data-flow-list=expense] [data-flow-row]').count() === 0,
      '填报页支出列表已移除两笔记录');
    ui.page.off('dialog', acceptDelete);
  },

  async cleanup(ui, report) {
    if (!familyId) return;
    db.raw(`START TRANSACTION;
      DELETE FROM audit_log WHERE family_id=${familyId};
      DELETE c FROM cash_flow c JOIN period p ON p.id=c.period_id WHERE p.family_id=${familyId};
      DELETE s FROM period_snapshot s JOIN period p ON p.id=s.period_id WHERE p.family_id=${familyId};
      DELETE t FROM snapshot_todo t JOIN period p ON p.id=t.period_id WHERE p.family_id=${familyId};
      DELETE FROM fx_rate WHERE family_id=${familyId};
      DELETE FROM period WHERE family_id=${familyId};
      DELETE FROM account WHERE family_id=${familyId};
      DELETE FROM family_runtime_config WHERE family_id=${familyId};
      DELETE FROM persistent_logins WHERE username='${username}';
      DELETE FROM member WHERE family_id=${familyId};
      DELETE FROM family WHERE id=${familyId};
      COMMIT;`);
    report.info('已清理独立合成家庭');
    familyId = null;
    await ui.page.context().clearCookies();
    await ui.page.goto(BASE + '/login');
    await ui.page.locator('[name=username]').fill(USER);
    await ui.page.locator('[name=password]').fill(PASS);
    await ui.page.locator('button[type=submit]').click();
    await ui.page.waitForURL(url => url.pathname !== '/login');
  },
};
