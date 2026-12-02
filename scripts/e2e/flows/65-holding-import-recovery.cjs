'use strict';

const db = require('../lib/db.cjs');
const { AI_ROUTE, BASE, stubAi } = require('../lib/browser.cjs');
const guard = require('../../ai-test-guard.cjs');

const image = {
  name: 'synthetic-holding.png', mimeType: 'image/png',
  buffer: Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aX1cAAAAASUVORK5CYII=', 'base64'),
};
const jobs = new Set();
let accountId;
let reopenedPeriod;

function draftStatus(id) {
  return db.one(`SELECT status FROM holding_import WHERE family_id=1 AND account_id=${accountId} AND id=${id}`);
}

async function enter(ui) {
  await ui.goto('/entry');
  const links = ui.page.locator('a[href^="/entry/import/"]:visible');
  await links.first().waitFor();
  if (!accountId) {
    for (const link of await links.all()) {
      const id = Number((await link.getAttribute('href')).match(/\/entry\/import\/(\d+)/)[1]);
      if (db.num(`SELECT COUNT(*) FROM holding_import WHERE family_id=1 AND account_id=${id}
                  AND status IN ('UPLOADING','SCANNING','REVIEW','SCAN_ERROR')`) === 0) {
        accountId = id;
        break;
      }
    }
  }
  if (!accountId) throw new Error('没有可供合成验收的空闲账户');
  await links.and(ui.page.locator(`a[href^="/entry/import/${accountId}?"]`)).first().click();
  return Number(await ui.page.locator('#abandonImport').getAttribute('action').then(url => url.split('/')[3]));
}

async function chooseImage(ui) {
  const chooser = ui.page.waitForEvent('filechooser');
  await ui.click('#dropZone', '打开截图选择器');
  await (await chooser).setFiles(image);
}

async function upload(ui, count) {
  await chooseImage(ui);
  await ui.page.waitForFunction(n => document.querySelectorAll('#thumbs .gshot[data-rel]').length === n, count);
}

async function scanToError(ui) {
  const context = ui.page.context();
  await context.unroute(AI_ROUTE);
  try {
    await ui.click('#scanBtn', '提交识别');
    await ui.page.locator('#scanFailure').waitFor({ timeout: 15000 });
    await ui.seesText('测试环境 · 未调用', '异步识别被服务端保护拦截');
  } finally {
    await stubAi(context);
  }
}

module.exports = {
  name: '65-holding-import-recovery', title: '截图识别失败后的重传和放弃',
  async run(ui) {
    await guard.state(BASE);
    // beta may have closed the current period manually. Change only its status during the fixture.
    if (!db.num("SELECT COUNT(*) FROM period WHERE family_id=1 AND status='OPEN'")) {
      reopenedPeriod = db.num(`SELECT id FROM period WHERE family_id=1 AND status='CLOSED'
                               AND CURDATE() BETWEEN period_start AND period_end ORDER BY period_start DESC LIMIT 1`);
      if (!reopenedPeriod) throw new Error('无法为截图导入测试找到当前账期');
      db.raw(`UPDATE period SET status='OPEN' WHERE family_id=1 AND id=${reopenedPeriod} AND status='CLOSED'`);
    }
    const id = await enter(ui);
    jobs.add(id);
    const holdings = () => db.raw(`SELECT id, shares, manual_value, archived_at FROM stock_holding
                                  WHERE account_id=${accountId} AND sync_source='SCREENSHOT' ORDER BY id`);
    const before = holdings();
    await ui.page.route('**/entry/import/*/upload', route => route.fulfill({ json: { saved: 0, rels: [] } }), { times: 1 });
    await chooseImage(ui);
    await ui.page.locator('#scanErr').waitFor({ state: 'visible' });
    await ui.seesText('有截图上传失败，请重新选图。', '服务端未保存图片时提示重选');
    await ui.assert(await ui.page.locator('#scanBtn').isDisabled(), '未保存的图片不启用识别');
    await upload(ui, 1);
    await scanToError(ui);
    await ui.assert(draftStatus(id) === 'SCAN_ERROR', '后台保存识别失败状态');
    await ui.page.locator('#importSection').screenshot({ path: '/tmp/finance-import-recovery-desktop.png', animations: 'disabled' });
    const editButton = 'button[form="abandonImport"][formaction$="/reopen-upload"]';
    await ui.phone(async phone => {
      await phone.assert(await enter(phone) === id, '手机重新进入时恢复原任务');
      await phone.visible('#scanFailure', '保留失败原因');
      await phone.page.locator('#importSection').screenshot({ path: '/tmp/finance-import-recovery-mobile.png', animations: 'disabled' });
      await phone.assert(await phone.page.locator('#reviewForm').count() === 0, '失败页没有确认表单');
      await upload(phone, 2);
      await phone.assert(await phone.page.locator('#scanBtn').isEnabled(), '补传后可重新识别');
      await phone.page.once('dialog', dialog => dialog.accept());
      await phone.click('#thumbs .grm >> nth=0', '删除原来的截图');
      await phone.page.waitForFunction(() => document.querySelectorAll('#thumbs .gshot[data-rel]').length === 1);
      await scanToError(phone);
      await phone.click('button[form="abandonImport"]', '放弃失败的导入');
      await phone.page.waitForURL(url => url.pathname === '/entry');
      await phone.assert(draftStatus(id) === 'ABANDONED', '放弃后原任务结束');
    });
    const nextId = await enter(ui);
    jobs.add(nextId);
    await ui.assert(nextId !== id && draftStatus(nextId) === 'UPLOADING', '再次进入是全新的任务');
    await ui.assert(await ui.page.locator('#thumbs .gshot').count() === 0, '新任务不带旧图片');
    await upload(ui, 1);
    // The second name fits the review table but exceeds the holdings column limit.
    db.raw(`INSERT INTO holding_import_item (import_id,parsed_name,market_value,match_state,sort_no) VALUES
             (${nextId},'Synthetic recovery test',123,'NEW',0),(${nextId},REPEAT('X',100),234,'NEW',1)`);
    db.raw(`UPDATE holding_import SET status='REVIEW' WHERE family_id=1 AND id=${nextId}`);
    await ui.page.reload({ waitUntil: 'networkidle' });
    await ui.click('#reviewForm button.btn-ink', '提交会触发写入失败的合成草稿');
    await ui.seesText('本次导入未完成', '确认失败回到比对页');
    await ui.assert(draftStatus(nextId) === 'REVIEW' && holdings() === before, '确认失败回滚已写入持仓并保留草稿');
    await ui.click(editButton, '从比对页更换截图');
    await ui.page.locator('#dropZone').waitFor();
    await ui.assert(draftStatus(nextId) === 'UPLOADING' && await ui.page.locator('#thumbs .gshot').count() === 1,
      '更换截图回到上传区并保留已上传图片');
    db.raw(`UPDATE holding_import SET status='SCANNING' WHERE family_id=1 AND id=${nextId}`);
    await ui.page.reload({ waitUntil: 'networkidle' });
    await ui.visible('#scanHint', '恢复中断的识别任务');
    await ui.click('button[form="abandonImport"]', '放弃卡在后台的任务');
    await ui.page.waitForURL(url => url.pathname === '/entry');
    await ui.assert(draftStatus(nextId) === 'ABANDONED', '卡住的任务也能结束');
    await ui.assert(holdings() === before, '所有失败和放弃操作均未改写持仓');
  },
  async cleanup(ui) {
    try {
      for (const id of jobs) {
        db.raw(`UPDATE holding_import SET status='UPLOADING' WHERE family_id=1 AND account_id=${accountId} AND id=${id}`);
        await ui.goto(`/entry/import/${accountId}`);
        const action = await ui.page.locator('#abandonImport').getAttribute('action');
        if (action !== `/entry/import/${id}/abandon`) throw new Error('不是本轮创建的导入任务');
        const buttons = ui.page.locator('#thumbs .grm');
        while (await buttons.count()) {
          const count = await buttons.count();
          ui.page.once('dialog', dialog => dialog.accept());
          await buttons.first().click();
          await ui.page.waitForFunction(n => document.querySelectorAll('#thumbs .grm').length < n, count);
        }
        db.raw(`DELETE FROM holding_import_item WHERE import_id=${id} AND EXISTS (
                SELECT 1 FROM holding_import WHERE family_id=1 AND account_id=${accountId} AND id=${id} AND img_count=0)`);
        db.raw(`DELETE FROM holding_import WHERE family_id=1 AND account_id=${accountId} AND id=${id} AND img_count=0`);
      }
    } finally {
      if (reopenedPeriod) db.raw(`UPDATE period SET status='CLOSED' WHERE family_id=1 AND id=${reopenedPeriod} AND status='OPEN'`);
    }
  },
};
