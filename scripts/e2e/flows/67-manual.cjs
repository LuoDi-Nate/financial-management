'use strict';

const db = require('../lib/db.cjs');
const { BASE, stubAi } = require('../lib/browser.cjs');
const guide = '/help/how-to-use';

async function centerHit(locator) {
  return locator.evaluate(el => {
    const r = el.getBoundingClientRect();
    const hit = document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2);
    return r.width > 0 && r.height > 0 && el.contains(hit);
  });
}

async function chapter(page, id) {
  await page.locator('#' + id + ':visible').waitFor({timeout: 5000});
  return page.locator('.chapter:visible').count().then(n => n === 1);
}

async function searchAndZoom(ui, mobile) {
  const page = ui.page;
  if (mobile) await ui.click('#guide-nav > summary', '手机展开目录');
  const field = page.locator('#guide-query');
  await field.fill('无匹配的章节名');
  await ui.assert(await page.locator('#guide-found').innerText().then(t => t.includes('没有匹配')), '无结果时显示提示');
  await field.fill('退休生活账');
  await ui.click('a.toc-card[href="#retire"]', '搜索并打开退休生活账');
  await ui.assert(await chapter(page, 'retire'), '仅展示选择的章节');
  await ui.assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), '正文在当前视口内');
  const image = page.locator('#retire .fig img').first();
  await image.evaluate(el => el.scrollIntoView({block: 'center'}));
  await image.evaluate(el => el.decode());
  await ui.assert(await centerHit(image), '图片中心没有被顶栏或目录遮挡');
  await image.click();
  await ui.visible('#manual-zoom[open]', '点击打开原图');
  await ui.assert(await centerHit(page.locator('#manual-zoom button')), '大图关闭按钮可点');
  await ui.click('#manual-zoom button', '关闭大图');
  await ui.assert(await chapter(page, 'retire'), '关闭后仍在原章节');
}

module.exports = {
  name: '67-manual',
  title: '新手图文手册、匿名演示、目录与手机入口',
  async run(ui) {
    ui.flow = this.name;
    const page = ui.page;
    const before = () => db.one('SELECT CONCAT((SELECT COUNT(*) FROM cash_flow),"/",(SELECT COUNT(*) FROM period_snapshot),"/",(SELECT COUNT(*) FROM account))');
    const initial = before();
    const guest = await page.context().browser().newContext({viewport: {width: 1280, height: 860}});
    try {
      await stubAi(guest);
      const p = await guest.newPage();
      p.setDefaultTimeout(8000);
      await p.goto(BASE + '/');
      await p.locator('a[href="' + guide + '"]').first().click();
      await ui.assert(await chapter(p, 'ch1') && await p.locator('[data-tour]').isVisible(), '匿名从首页进入示例');
      let writes = 0;
      p.on('request', req => { if (req.method() !== 'GET') writes++; });
      for (const value of ['¥20,000', '¥28,000', '¥26,000', '¥40,000']) {
        await p.locator('[data-next]').click();
        await ui.assert(await p.locator('[data-value]').innerText() === value, '示例数字 ' + value);
      }
      await p.locator('[data-prev]').click();
      await ui.assert(await p.locator('[data-value]').innerText() === '¥26,000', '后退到本期余额');
      await p.locator('[data-next]').click();
      await p.locator('[data-next]').click();
      await ui.assert(await p.locator('[data-prev]').isDisabled(), '重试回到起点');
      await p.locator('.guide-path a[href="#ch2"]').click();
      await p.locator('[data-order=reverse]').click();
      await ui.assert((await p.locator('#ch2 output').innerText()).includes('36000'), '先抄余额时重复计薪');
      await p.locator('.guide-path a[href="#ch4"]').click();
      await p.locator('[data-case=loss]').click();
      await ui.assert((await p.locator('.ledger-split').innerText()).includes('-1,700'), '投资亏损时显示负号');
      await p.goBack();
      await ui.assert(await chapter(p, 'ch2'), '浏览器后退恢复章节');
      await p.goForward();
      await ui.assert(await chapter(p, 'ch4'), '浏览器前进恢复章节');
      await p.locator('#guide-query').fill('从分布图');
      await ui.assert(await p.locator('.toc-card:visible').count() === 1, '搜索不匹配上一节底部的翻页链接');
      await p.locator('#guide-query').press('Enter');
      await ui.assert(await chapter(p, 'b3'), '回车直达透视章节');
      await p.locator('[data-step=holding]').click();
      await ui.assert((await p.locator('#b3 output').innerText()).includes('600 股'), '透视下钻到持仓');
      await p.locator('#guide-query').fill('外币账户与汇率');
      await p.locator('a.toc-card[href="#d1"]').click();
      await p.locator('[data-ccy=USD]').click();
      await ui.assert((await p.locator('#d1 output').innerText()).includes('5,600 美元，工资卡占比仍为 65%'), '换币不改比例');
      await ui.assert(writes === 0 && before() === initial, '练习期间没有写请求，账本数据行数不变');
    } finally {
      await guest.close();
    }

    await ui.goto('/dashboard');
    await ui.click('.nav-tabs a[href="' + guide + '"]', '登录后从顶栏进入手册');
    await searchAndZoom(ui, false);
    await ui.click('#retire .goto', '从章节打开实际退休设置');
    await ui.visible('#retirement-form', '退休计划表单可见');
    await ui.goto('/entry');
    await ui.click('a[href="' + guide + '#ch2"]', '从怎么填进入指定章节');
    await ui.assert(await chapter(page, 'ch2'), '填报入口直达收支步骤');
    await ui.noConsoleErrors();

    await ui.phone(async phone => {
      await phone.goto('/dashboard');
      await phone.click('header details > summary:visible', '打开手机菜单');
      await phone.click('header .nav-drawer a[href="' + guide + '"]', '从手机菜单打开手册');
      await searchAndZoom(phone, true);
      await phone.noConsoleErrors();
    });
  }
};
