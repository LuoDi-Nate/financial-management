/* Historical monthly fixtures need a separate synthetic family; all target configuration
 * and preference changes use real page controls. AI reports are synthetic; the
 * generate failure path runs only with the server model gate verified on. */
const db=require('../lib/db.cjs');
const {BASE,USER,PASS}=require('../lib/browser.cjs');
const fs=require('fs');
const state={family:null,username:null,goal:null,cash:null,member:null};
const q=s=>"'"+String(s).replace(/'/g,"''")+"'";
async function login(page,user){await page.context().clearCookies();await page.goto(BASE+'/login');await page.fill('[name=username]',user);await page.fill('[name=password]',PASS);await page.click('button[type=submit]');await page.waitForLoadState('networkidle');}
async function eta(ui,text){await ui.page.waitForFunction(s=>document.querySelector('[data-estimate-date]')?.textContent.trim()===s,text);await ui.assert((await ui.page.locator('[data-estimate-date]').innerText()).trim()===text,'时间指标:'+text);}
async function save(ui){await ui.click('[data-estimate-save]','保存本目标月结余');await ui.page.waitForFunction(()=>document.querySelector('[data-estimate-status]').textContent.includes('已保存'));}
async function shot(ui,name){fs.mkdirSync('/tmp/finance-v140-review',{recursive:true});await ui.page.screenshot({path:'/tmp/finance-v140-review/'+name+'.png',fullPage:true});}
async function netFunding(ui, expectedDate) {
  const path=`/goals/${state.goal}/retirement`;
  const plan=()=>JSON.parse(db.one(`SELECT plan_json FROM retirement_plan WHERE goal_id=${state.goal} AND family_id=${state.family}`));
  const value=key=>ui.page.locator(`[data-retire-value=${key}]`).innerText();
  const funds=key=>ui.page.locator(`[data-retire-metric-notes] [data-retire-fund=${key}]`).innerText();
  await ui.assert(plan().scopeMode==='FAMILY_FINANCIAL' && plan().netOfLiabilities===true,'新建默认净额且旧版可读原资金范围');
  await ui.assert((await funds('gross')).includes('5,000,000.00') && (await funds('debt')).includes('2,000,000.00') &&
    (await funds('net')).includes('3,000,000.00'),'同一账期的人民币和美元负债折算后各扣一次');
  await ui.assert((await value('target')).includes('8,000,000.00') && (await value('coverage')).includes('37.50%'),'净额进度为300万÷800万');
  await ui.assert((await value('gap')).includes('5,000,000.00'),'净额资金缺口500万');
  await eta(ui,expectedDate);
  await shot(ui,'v143-net-desktop');
  const [exported]=await Promise.all([ui.page.waitForEvent('download'), ui.page.locator('a[href$="/retirement/export"]').click()]);
  await ui.assert(fs.readFileSync(await exported.path(),'utf8').includes('净可支用资金=3000000.00'),'导出与详情共用净额');
  await ui.goto('/goals');
  await ui.assert((await ui.page.locator(`a[href="/goals/${state.goal}"]`).first().innerText()).includes('37.5%'),'目标列表使用同一净额进度');
  for(const route of ['/dashboard','/reports']){
    await ui.goto(route);
    const card=ui.page.locator(`a[href="/goals/${state.goal}"]`).first();
    await ui.assert((await card.innerText()).includes('37.5%'),route+'目标条使用净额进度');
    await card.locator('[data-kpi-info]').click();
    await ui.assert((await card.locator('[data-goal-progress-summary]').innerText()).includes('不含负债'),route+'目标条说明不重复扣债');
  }
  db.raw(`INSERT INTO account(family_id,display_name,type,currency) VALUES(${state.family},'净额测试无汇率贷款','LOAN','HKD')`);
  const id=db.num(`SELECT id FROM account WHERE family_id=${state.family} AND display_name='净额测试无汇率贷款'`);
  const period=db.num(`SELECT id FROM period WHERE family_id=${state.family} AND status='OPEN'`);
  db.raw(`INSERT INTO period_snapshot(period_id,account_id,end_balance,submitted_by,source_tag) VALUES(${period},${id},-10000,${state.member},'MANUAL')`);
  try {
    await ui.goto(path);
    await ui.assert(await ui.page.locator('[data-retire-funding-incomplete]').isVisible(),'外币负债缺汇率时明确标记资产负债小计');
    await ui.assert((await funds('debt')).includes('2,000,000.00') && (await funds('net')).includes('待补齐'),'不把缺汇率负债当成零');
    await ui.assert((await value('coverage')).trim()==='—' && (await value('gap')).trim()==='—','净额进度与缺口暂停');
    await eta(ui,'暂不估算');
    await ui.click('[data-retire-reference] > summary','打开资金来源');
    await ui.assert((await ui.page.locator('[data-retire-reference]').innerText()).includes('缺少 HKD 换汇来源'),'逐项提示缺汇率原因');
  } finally {
    db.raw(`DELETE FROM period_snapshot WHERE account_id=${id} AND period_id=${period};DELETE FROM account WHERE id=${id} AND family_id=${state.family}`);
  }
  db.raw(`INSERT INTO fx_rate(family_id,period_id,base_currency,quote_currency,rate,source)
    SELECT family_id,id,'CNY','HKD',1.1,'MANUAL' FROM period WHERE family_id=${state.family}`);
  await ui.phone(async mobile=>{
    await login(mobile.page,state.username);
    for (const width of [390,320]) {
      await mobile.page.setViewportSize({width,height:844});
      await mobile.goto(path+'?tab=plan');
      await mobile.click('#retire-scope > summary','展开手机资金范围');
      await mobile.assert(await mobile.page.inputValue('[name=fundingScope]')==='FAMILY_FINANCIAL_NET','手机回读净额选项');
      await mobile.assert(await mobile.page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),'手机净额选项和金额不横溢');
      await mobile.page.locator('#retire-assets').screenshot({path:`/tmp/finance-v140-review/v143-net-funding-${width}.png`});
    }
  });
  await ui.goto(path+'?tab=plan');
  await ui.click('#retire-scope > summary','展开资金范围');
  await ui.choose('fundingScope','FAMILY_FINANCIAL');
  await ui.page.waitForFunction(()=>document.querySelector('[data-retire-value=coverage]')?.textContent.includes('50.00%'));
  await ui.assert(plan().netOfLiabilities===true,'切换草稿不会重写已保存净额');
  await ui.click('[data-retire-save]','保存原毛额口径');
  await ui.page.waitForURL('**/retirement');
  await ui.assert(plan().scopeMode==='FAMILY_FINANCIAL' && !('netOfLiabilities' in plan()),'切回毛额清除附加字段');
  await eta(ui,expectedDate);
}
async function compareOverview(ui,oldGoal,screen) {
  const card=ui.page.locator('[data-goal-detail-overview]');
  const metrics=()=>card.locator('[data-goal-detail-kpis]').evaluate(grid=>({
    columns:getComputedStyle(grid).gridTemplateColumns.split(' ').length,
    labels:[...grid.children].map(el=>getComputedStyle(el.firstElementChild).fontSize),
    values:[...grid.children].map(el=>getComputedStyle(el.lastElementChild).fontSize),
    padding:getComputedStyle(grid.closest('[data-goal-detail-overview]')).padding
  }));
  await ui.goto(`/goals/${oldGoal}`);
  const legacy=await metrics();
  await card.screenshot({path:`/tmp/finance-v140-review/overview-legacy-${screen}.png`});
  await ui.goto(`/goals/${state.goal}/retirement`);
  await ui.assert(JSON.stringify(await metrics())===JSON.stringify(legacy),screen+'新旧详情主指标字号、列数和内边距一致');
  await ui.assert(await card.locator('[data-goal-detail-progress]').isVisible(),screen+'主指标卡显示目标进度条');
  const notes=ui.page.locator('[data-retire-metric-notes]');
  await ui.assert((await notes.innerText()).includes('准备金和负债各计一次'),screen+'资金组成与进度口径在说明卡内');
  const reference=notes.locator('[data-retire-reference]');
  await reference.waitFor({state:'visible'});
  await ui.assert(!await reference.evaluate(el=>el.open),screen+'数据参考默认收起');
  await reference.locator('summary').click();
  await ui.assert((await reference.innerText()).includes('尚未登记余额'),screen+'数据参考解释缺失余额');
  await ui.assert(await reference.getByRole('link',{name:'查看账上数据'}).isVisible(),screen+'展开数据参考能看到来源入口');
  await reference.locator('summary').click();
  await ui.assert(await ui.page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),screen+'指标与说明没有横向溢出');
  await card.screenshot({path:`/tmp/finance-v140-review/overview-retirement-${screen}.png`});
  await notes.screenshot({path:`/tmp/finance-v140-review/overview-notes-${screen}.png`});
}
async function insights(ui) {
  db.raw(`INSERT INTO account(family_id,display_name,type,currency) VALUES
    (${state.family},'合成未填余额负债','LOAN','CNY')`);
  db.raw(`INSERT INTO family_goal(family_id,goal_type,name,target_date,params_json) VALUES
    (${state.family},'RETIREMENT','合成旧退休目标','2038-12-31',JSON_OBJECT('retire_age',60,'current_age',45,'monthly_expense',12000,'inflation_rate',0.02,'withdrawal_rate',0.04))`);
  const oldGoal=db.num(`SELECT id FROM family_goal WHERE family_id=${state.family} AND name='合成旧退休目标'`);
  await compareOverview(ui,oldGoal,'desktop');
  async function verifyEmpty(path) {
    await ui.goto(path);
    const card=ui.page.locator('#ai-report details');
    const button=card.getByRole('button',{name:'立即生成月报'});
    await ui.assert(!await card.evaluate(el=>el.open),'空月报默认收起');
    await card.locator('summary').click();
    await ui.assert(await button.isVisible(),'展开后可以立即生成');
    await card.locator('summary').click();
    await ui.goto(path+'#ai-report');
    await button.waitFor({state:'visible'});
  }
  await verifyEmpty(`/goals/${oldGoal}`);
  await verifyEmpty(`/goals/${state.goal}/retirement`);
  await ui.goto(`/goals/${state.goal}/retirement`);
  await ui.assert(await ui.page.locator('[data-retire-insights]').isVisible(),'退休页标题保留 AI 洞察入口');
  await ui.page.locator('[data-retire-insights]').click();
  await ui.assert((await ui.page.locator('#ai-report').innerText()).includes('立即生成月报'),'空态提供立即生成入口');
  // Historical AI output requires a paid model; only this isolated family's report fixtures are inserted.
  db.raw(`INSERT INTO goal_ai_report(goal_id,period_id,report_type,content,validator_status)
    SELECT id,0,'MONTHLY','合成月报:请结合当前资金完成度及月结余查看目标。','PASS' FROM family_goal WHERE family_id=${state.family} AND id IN(${state.goal},${oldGoal})`);
  db.raw(`INSERT INTO goal_ai_report(goal_id,period_id,report_type,content,validator_status)
    SELECT id,0,'ALERT','合成预警:请核对目标投入节奏。','PASS' FROM family_goal WHERE family_id=${state.family} AND id IN(${state.goal},${oldGoal})`);
  const layout = page => page.locator('#ai-report details summary').evaluate(el=>({
    classes:el.className, title:el.querySelector('.font-display').textContent.trim(), border:getComputedStyle(el.closest('section')).borderLeftColor
  }));
  await ui.goto(`/goals/${oldGoal}#ai-report`);
  const oldLayout=await layout(ui.page);
  await ui.assert(await ui.page.getByRole('button',{name:'重新生成',exact:true}).isVisible(),'旧页保留底部重新生成');
  await ui.page.locator('#ai-report').screenshot({path:'/tmp/finance-v140-review/ai-insights-legacy-desktop.png'});
  await ui.goto('/dashboard');
  await ui.page.locator(`a[href="/goals/${state.goal}/retirement#ai-report"]`).click();
  await ui.page.waitForURL(`**/goals/${state.goal}/retirement#ai-report`);
  await ui.page.locator('#ai-report').getByText('合成月报:请结合当前资金完成度及月结余查看目标。', {exact:true}).waitFor();
  await ui.assert(ui.page.url().endsWith('/retirement#ai-report'),'仪表盘 AI 洞察直接进入新退休页');
  await ui.assert((await ui.page.locator('#ai-report').innerText()).includes('合成月报'),'已有月报可读');
  await ui.assert((await ui.page.locator('#ai-report').innerText()).includes('以下为历史解读'),'旧指纹报告明确标为历史解读');
  await ui.assert(await ui.page.locator('[data-goal-ai-alert]').isVisible(),'新退休页显示未确认偏离预警');
  await ui.assert(JSON.stringify(await layout(ui.page))===JSON.stringify(oldLayout),'新旧月报标题、布局和左侧印色相同');
  await ui.assert(await ui.page.locator('#ai-report [data-peek-host]').count()>0,'报告有提示词来源面板宿主');
  for(const tab of ['plan','principle']) {
    await ui.page.locator(`[data-retire-tab=${tab}]`).click();
    await ui.page.locator('[data-retire-insights]').click();
    await ui.assert(await ui.page.locator('#ai-report').isVisible(),'从'+tab+'能回到洞察正文');
  }
  await ui.page.locator('#ai-report').screenshot({path:'/tmp/finance-v140-review/ai-insights-desktop.png'});
  await ui.phone(async mobile=>{
    await login(mobile.page,state.username);
    for(const width of [390,320]){
      await mobile.page.setViewportSize({width,height:844});
      await compareOverview(mobile,oldGoal,'mobile-'+width);
      await mobile.goto(`/goals/${state.goal}/retirement?tab=plan#ai-report`);
      await mobile.assert(await mobile.page.locator('#ai-report').isVisible(),'手机'+width+'直达隐藏页签内的AI正文');
      await mobile.assert(await mobile.page.locator('#ai-report summary').evaluate(el=>{
        const r=el.getBoundingClientRect(),top=document.elementFromPoint(r.x+r.width/2,r.y+r.height/2);
        return r.top>=38 && r.bottom<=innerHeight && (top===el||el.contains(top));
      }),'手机'+width+'AI标题在视口且未被顶栏遮挡');
      await mobile.assert(await mobile.page.locator('#ai-report summary').evaluate(el=>{
        const title=el.querySelector('.font-display').getBoundingClientRect();
        const time=el.querySelector('[data-goal-report-time]').getBoundingClientRect();
        return title.width>=110 && title.height<36 && time.top>=title.bottom;
      }),'手机'+width+'时间换到下一行,标题没有被挤成竖排');
      await mobile.assert(await mobile.page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),'手机'+width+'洞察无横向溢出');
      await mobile.page.locator('#ai-report button[type=submit]').last().scrollIntoViewIfNeeded();
      await mobile.assert(await mobile.page.locator('#ai-report button[type=submit]').last().evaluate(el=>{
        const r=el.getBoundingClientRect(),top=document.elementFromPoint(r.x+r.width/2,r.y+r.height/2);
        return top===el||el.contains(top);
      }),'手机'+width+'生成按钮未被浮动工具遮挡');
      await mobile.assert(await mobile.page.locator('#float-dock').evaluate(el=>getComputedStyle(el).position==='static'),'手机'+width+'阅读洞察时工具移到正文之后');
      await mobile.page.screenshot({path:'/tmp/finance-v140-review/ai-insights-mobile-'+width+'.png'});
    }
  });
  await ui.page.locator('[data-goal-ai-alert] button[type=submit]').click();
  await ui.page.waitForLoadState('networkidle');
  await ui.assert(await ui.page.locator('[data-goal-ai-alert]').count()===0,'确认后预警隐藏');
  await ui.assert(db.num(`SELECT COUNT(*) FROM goal_ai_report WHERE goal_id=${state.goal} AND report_type='ALERT' AND dismissed_at IS NOT NULL`)===1,'预警确认已持久化');
  const guard=require('../../ai-test-guard.cjs');
  const before=await guard.begin(BASE);
  const endpoint=`**/goals/${state.goal}/report/generate`;
  const allowServerGuard=route=>route.continue();
  // This exact form action reaches the verified server guard; actual model sends remain blocked.
  await ui.page.route(endpoint,allowServerGuard);
  try {
    await ui.page.locator('[data-retire-insights]').click();
    await ui.page.locator('#ai-report button[type=submit]').click();
    await ui.page.waitForLoadState('networkidle');
    await ui.assert(ui.page.url().endsWith('/retirement#ai-report'),'生成失败仍返回新目标洞察');
    await ui.assert(await ui.page.locator('#ai-report [role=alert]').isVisible(),'失败原因在洞察内可见');
    await ui.assert((await ui.page.locator('#ai-report').innerText()).includes('合成月报'),'模型不可用时保留原报告');
    await ui.assert(db.one(`SELECT content FROM goal_ai_report WHERE goal_id=${state.goal} AND report_type='MONTHLY'`)==='合成月报:请结合当前资金完成度及月结余查看目标。','生成失败不覆盖已存报告');
  } finally {
    await ui.page.unroute(endpoint,allowServerGuard);
    await guard.finish(BASE,before);
  }
}
async function dashboardStrip(ui,goal,date,label){
  await ui.goto('/dashboard');
  const card=ui.page.locator(`[data-goal-strip-card] > a[href="/goals/${goal}"]`);
  const visible=await card.innerText();
  await ui.assert(visible.includes('50.0%') && visible.includes('500.0万 / 1000.0万'),label+'首页显示进度和当前值、目标值');
  await ui.assert(!/还剩|截至|当前退休计划|修订|配置已完成|未定稿|未封板/.test(visible),label+'首页目标保持精简');
  const estimate=card.locator('[data-estimate-dashboard]');
  await ui.assert(await estimate.isVisible() && (await estimate.innerText()).trim()==='预计 '+date,label+'退休预计月份与详情一致');
  const axis=await card.locator('[data-goal-strip-axis]').boundingBox();
  const values=await card.locator('.goal-strip-values').boundingBox();
  const when=await estimate.boundingBox();
  await ui.assert(when&&axis&&values&&Math.abs(when.x+when.width-axis.x-axis.width)<=1&&
    (when.y>=values.y+values.height-1||when.x>=values.x+values.width-1),label+'预计时间靠右且不遮挡金额');
  await ui.assert(axis&&values&&Math.abs(axis.x-values.x)<=1&&values.y>=axis.y+axis.height-1,label+'分子分母显示在进度条下方');
  await ui.assert(await ui.page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),label+'目标条无横向溢出');
  await ui.assert(await card.locator('.goal-strip-heading .truncate').evaluate(el=>el.scrollWidth<=el.clientWidth+1),label+'目标标题完整可读');
  await card.screenshot({path:'/tmp/finance-v140-review/dashboard-strip-'+label+'.png'});
  const pageUrl=ui.page.url();
  await card.locator('[data-kpi-info]').click();
  const panel=card.locator('[data-goal-progress-summary]');
  await ui.assert(await panel.isVisible()&&ui.page.url()===pageUrl,label+'点击小i打开摘要且不跳转');
  const text=await panel.innerText();
  await ui.assert(text.includes('7,200,000.00')&&text.includes('800,000.00')&&text.includes('2,000,000.00')&&text.includes('10,000,000.00'),label+'摘要列出生活本金/准备金/负债和总需求');
  await ui.assert(text.includes('50.0%')&&text.includes('125个月')&&text.includes(date),label+'摘要解释同一进度和达成月份');
  await ui.assert(await panel.evaluate(el=>{
    const r=el.getBoundingClientRect();return r.left>=0&&r.right<=innerWidth+1&&r.top>=0&&r.bottom<=innerHeight+1;
  }),label+'摘要完整位于视口内');
  await ui.page.screenshot({path:'/tmp/finance-v140-review/goal-summary-'+label+'.png'});
  await ui.assert(await panel.locator('.goal-summary-section').first().evaluate(el=>{
    const r=el.getBoundingClientRect(),top=document.elementFromPoint(r.x+r.width/2,r.y+r.height/2);
    return top===el||el.contains(top);
  }),label+'摘要正文未被卡片裁切或遮挡');
  await panel.locator('.goal-summary-section').first().click();
  await ui.assert(await panel.isVisible()&&ui.page.url()===pageUrl,label+'阅读摘要不误跳目标页');
  await ui.page.screenshot({path:'/tmp/finance-v140-review/goal-summary-'+label+'.png'});
  await ui.page.locator('[onclick*="togglePrivacy"]:visible').first().click();
  await card.locator('[data-kpi-info]').click();
  await ui.assert(await panel.locator('[data-priv]').first().evaluate(el=>getComputedStyle(el).filter.includes('blur')),label+'摘要金额跟随隐私模式');
  await ui.page.locator('[onclick*="togglePrivacy"]:visible').first().click();
}
async function dashboardPair(ui,returnGoal,date,label){
  await ui.goto('/dashboard');
  const pair=ui.page.locator('.dashboard-goals .goal-pair');
  const card=pair.locator(`a[href="/goals/${returnGoal}"]`);
  const axis=card.locator('[data-goal-strip-axis]');
  await ui.assert(await axis.isVisible() && await axis.evaluate(el=>{
    const track=el.getBoundingClientRect(),fill=el.firstElementChild.getBoundingClientRect();
    return track.width>0&&track.height>0&&Math.abs(fill.width-track.width/2)<1;
  }),label+'累计收益3.5%相对7%目标显示半条进度');
  await ui.assert((await card.locator('.goal-strip-progress').innerText())==='50.0%' &&
    (await card.innerText()).includes('3.5% / 7.0%'),label+'收益进度与分子分母一致');
  await ui.assert((await pair.locator('[data-estimate-dashboard]').innerText())==='预计 '+date,
    label+'只在退休卡显示按最新资金缺口估算的月份');
  await ui.assert(await pair.evaluate(el=>[...el.querySelectorAll('[data-goal-strip-card]')].every(
    c=>c.scrollWidth<=c.clientWidth+1&&c.getBoundingClientRect().right<=innerWidth+1)),label+'两张目标卡完整可见');
  await ui.assert(await pair.evaluate(el=>{
    const bars=[...el.querySelectorAll('[data-goal-strip-axis]')];
    return bars.length===2&&Math.abs(bars[0].getBoundingClientRect().top-bars[1].getBoundingClientRect().top)<=1;
  }),label+'两卡进度条对齐');
  await pair.screenshot({path:'/tmp/finance-v140-review/dashboard-pair-'+label+'.png'});
}
module.exports={name:'61-goal-indicators',title:'目标多指标、家庭结余与独立保存',async run(ui){
  state.username='e2e-goals140-'+Date.now();
  db.raw(`INSERT INTO family(name,base_currency,period_type)VALUES(${q(state.username)},'CNY','MONTHLY')`);
  state.family=db.num(`SELECT id FROM family WHERE name=${q(state.username)}`);
  db.raw(`INSERT INTO member(family_id,username,password_hash,display_name,must_change_pw)SELECT ${state.family},${q(state.username)},password_hash,'目标验收成员',0 FROM member WHERE username=${q(USER)}`);
  state.member=db.num(`SELECT id FROM member WHERE username=${q(state.username)}`);
  if(!state.member)throw Error('合成成员未建立');
  db.raw(`INSERT INTO account(family_id,display_name,type,currency)VALUES(${state.family},'合成目标现金','CASH','CNY'),(${state.family},'合成目标贷款','LOAN','CNY'),(${state.family},'合成美元贷款','LOAN','USD')`);
  state.cash=db.num(`SELECT id FROM account WHERE family_id=${state.family} AND type='CASH'`);
  const current=db.one("SELECT DATE_FORMAT(CURDATE(),'%Y-%m-01')");
  for(let back=6;back>=0;back--){
    db.raw(`INSERT INTO period(family_id,period_type,period_start,period_end,status)VALUES(${state.family},'MONTHLY',DATE_SUB('${current}',INTERVAL ${back} MONTH),LAST_DAY(DATE_SUB('${current}',INTERVAL ${back} MONTH)),'${back?'CLOSED':'OPEN'}')`);
    const pid=db.num(`SELECT id FROM period WHERE family_id=${state.family} AND period_start=DATE_SUB('${current}',INTERVAL ${back} MONTH)`);
    db.raw(`INSERT INTO period_snapshot(period_id,account_id,end_balance,submitted_by,source_tag)SELECT ${pid},id,CASE WHEN currency='USD' THEN -100000 WHEN type='LOAN' THEN -1200000 ELSE 5000000 END,${state.member},'MANUAL' FROM account WHERE family_id=${state.family}`);
    db.raw(`INSERT INTO fx_rate(family_id,period_id,base_currency,quote_currency,rate,source)VALUES(${state.family},${pid},'CNY','USD',0.125,'MANUAL')`);
    if(back)db.raw(`INSERT INTO period_member_cashflow(family_id,period_id,member_id,total_income_input,total_expense_input)VALUES(${state.family},${pid},${state.member},80000,40000)`);
  }
  await login(ui.page,state.username);await ui.goto('/goals');await ui.click('a[href="/goals/new/retirement"]','从空目标页新建退休');
  await ui.page.check('[name=autoExpense][value=false]');await ui.choose('reserveMode','CUSTOM');await ui.choose('returnSource','MANUAL');await ui.choose('inflationSource','MANUAL');
  const details=ui.page.locator('#retire-returns details[data-retire-when="manual-return"]');if(!await details.evaluate(e=>e.open))await details.locator('summary').first().click();
  await ui.page.check('[name=directRealRate]');
  const y=Number(current.slice(0,4)),m=Number(current.slice(5,7));
  const dateAfter=n=>{const d=new Date(y,m-1+n,1);return d.getFullYear()+'年'+String(d.getMonth()+1).padStart(2,'0')+'月';};
  for(const [name,value]of Object.entries({name:'合成财务自由目标',targetMonth:(y+10)+'-'+String(m).padStart(2,'0'),monthlyExpense:'15000',childReserve:'400000',medicalReserve:'400000',housingReserve:'0',otherReserve:'0',inflationPct:'0',realReturnPct:'2.5'}))await ui.fillByName(name,value,'#retirement-form');
  await ui.page.check('[name=noOverlapConfirmed]');await ui.click('[data-retire-save]','保存合法退休目标');await ui.page.waitForLoadState('networkidle');
  state.goal=db.num(`SELECT goal_id FROM retirement_plan WHERE family_id=${state.family} AND active=1`);
  await ui.assert(Boolean(state.goal),'新退休计划已保存');
  await ui.assert(db.num(`SELECT forecast_wish_override FROM family_goal WHERE id=${state.goal}`)===0,'未改估算月份时继承主计划');
  await netFunding(ui,dateAfter(125));
  await ui.assert(await ui.page.evaluate(()=>document.querySelector('[data-retire-value=coverage]').textContent.includes('50')),'主资金仍为500万/1000万=50%');
  await eta(ui,dateAfter(125));await ui.assert((await ui.page.locator('[data-estimate-duration]').innerText()).includes('10年5个月'),'月结余4万还需125个月');
  const original=db.one(`SELECT plan_json FROM retirement_plan WHERE goal_id=${state.goal} AND family_id=${state.family}`);
  await shot(ui,'desktop-retirement');
  await dashboardStrip(ui,state.goal,dateAfter(125),'desktop');
  const emergency=await ui.page.locator('.kpi-card').filter({hasText:'紧急储备'}).locator('.kpi-value').innerText();
  await ui.goto('/dashboard?currency=USD');
  await ui.assert((await ui.page.locator('.kpi-card').filter({hasText:'紧急储备'}).locator('.kpi-value').innerText())===emergency,'外币视图紧急储备月数保持一致');
  await ui.assert((await ui.page.locator('[data-money-fund-link]').locator('..').innerText()).includes('$30,000'),'美元视图下储备需求使用月均支出的同币种金额');
  await ui.phone(async mobile=>{
    await login(mobile.page,state.username);
    for(const width of [390,320]){
      await mobile.page.setViewportSize({width,height:844});
      await dashboardStrip(mobile,state.goal,dateAfter(125),'mobile-'+width);
    }
  });
  await ui.goto('/reports');await ui.assert(await ui.page.locator('[data-estimate-dashboard]').count()===0,'报表目标条不带入今日预计时间');
  const reportCard=ui.page.locator(`a[href="/goals/${state.goal}"]`).first();
  await reportCard.locator('[data-kpi-info]').click();
  await ui.assert(!(await reportCard.locator('[data-goal-progress-summary]').innerText()).includes('预计达成时间'),'报表摘要也不混入今日预计时间');
  await ui.goto(`/goals/${state.goal}/retirement`);
  await ui.click('[data-estimate-edit]','从时间指标调整估算');await ui.page.check('[name=estimateSource][value=MANUAL]');await ui.page.fill('[name=estimateMonthlyAmount]','20000');
  await eta(ui,dateAfter(250));await ui.assert(await ui.page.locator('[data-estimate-draft]').isVisible(),'未保存估算有明确提示');
  await ui.page.fill('[name=estimateMonthlyAmount]','');await ui.assert(await ui.page.locator('[data-estimate-save]').isDisabled(),'非法手填前端拦截');await ui.assert(await ui.page.locator('[data-estimate-error=estimateMonthlyAmount]').isVisible(),'错误在金额字段旁');
  await ui.page.fill('[name=estimateMonthlyAmount]','20000');await save(ui);
  await ui.assert(db.num(`SELECT forecast_manual_amount FROM family_goal WHERE id=${state.goal} AND family_id=${state.family}`)===20000,'独立结余已持久化');
  await ui.assert(db.one(`SELECT plan_json FROM retirement_plan WHERE goal_id=${state.goal}`)===original,'保存估算不重写原退休JSON');
  await ui.fillByName('monthlyExpense','17000','#retirement-form');
  const changedWish=(y+11)+'-'+String(m).padStart(2,'0');await ui.fillByName('targetMonth',changedWish,'#retirement-form');
  await ui.page.waitForTimeout(650);
  await ui.assert(await ui.page.inputValue('[name=estimateWishMonth]')===changedWish,'未覆盖的估算希望月份随主草稿更新');
  await ui.page.fill('[name=estimateMonthlyAmount]','30000');await save(ui);
  await ui.assert(await ui.page.inputValue('[name=monthlyExpense]')==='17000','保存估算保留未保存的生活费草稿');
  await ui.assert(db.one(`SELECT plan_json FROM retirement_plan WHERE goal_id=${state.goal}`)===original,'主草稿没有被估算保存偷偷写入');
  await ui.assert(db.num(`SELECT forecast_wish_override FROM family_goal WHERE id=${state.goal}`)===0,'只保存结余不冻结希望月份');
  await ui.goto('/goals');await ui.assert((await ui.page.locator(`a[href="/goals/${state.goal}"] [data-estimate-list]`).innerText()).includes(dateAfter(167)),'列表日期使用已保存资金与结余');
  await shot(ui,'desktop-list');await ui.goto(`/goals/${state.goal}/retirement?ccy=USD`);await eta(ui,dateAfter(167));
  await ui.assert((await ui.page.locator('.retire-currencies [aria-current=true]').innerText()).trim()==='USD','确实显示美元,没有回退本位币');
  await ui.assert((await ui.page.locator('[data-estimate-contribution]').innerText()).includes('3,750.00'),'美元月结余按汇率换算');
  await ui.assert((await ui.page.locator('[data-retire-value=coverage]').innerText()).includes('50'),'币种切换不改变完成度');
  await ui.goto(`/goals/${state.goal}/retirement?ccy=HKD`);await eta(ui,dateAfter(167));
  await ui.assert((await ui.page.locator('.retire-currencies [aria-current=true]').innerText()).trim()==='HKD','确实显示港元');
  await ui.assert((await ui.page.locator('[data-estimate-contribution]').innerText()).includes('33,000.00'),'港元月结余按汇率换算');
  await ui.click('[data-estimate-edit]','回到估算设置');await ui.page.fill('[name=estimateWishMonth]','');await ui.page.fill('[name=estimateMonthlyAmount]','0');await save(ui);await eta(ui,'暂无达成月份');
  await ui.assert(db.num(`SELECT forecast_wish_override FROM family_goal WHERE id=${state.goal}`)===1&&db.one(`SELECT forecast_wish_month FROM family_goal WHERE id=${state.goal}`)==='NULL','明确不设希望月份与继承分开');
  await ui.page.fill('[name=estimateMonthlyAmount]','-5000');await save(ui);await eta(ui,'暂无达成月份');
  await ui.assert((await ui.page.locator('[data-retire-value=coverage]').innerText()).includes('50'),'零和负结余不清空资金进度');
  db.raw(`DELETE FROM period_member_cashflow WHERE family_id=${state.family}`);
  await ui.page.check('[name=estimateSource][value=AUTO]');await save(ui);await eta(ui,'暂不估算');
  await ui.assert((await ui.page.locator('[data-retire-value=coverage]').innerText()).includes('50'),'缺收支只影响时间');
  await ui.assert(db.num(`SELECT COUNT(*) FROM family_goal WHERE family_id=${state.family}`)===1,'来源不足不删除或阻止合法目标');
  db.raw(`UPDATE period_snapshot s JOIN period p ON p.id=s.period_id SET s.end_balance=11000000 WHERE p.family_id=${state.family} AND s.account_id=${state.cash} AND p.status='OPEN'`);
  await ui.goto(`/goals/${state.goal}/retirement`);await eta(ui,'已达成');await ui.assert((await ui.page.locator('[data-estimate-duration]').innerText())==='0个月','已达成不需要结余来源');
  await ui.phone(async mobile=>{
    await login(mobile.page,state.username);await mobile.goto(`/goals/${state.goal}/retirement`);await eta(mobile,'已达成');
    await mobile.click('[data-estimate-edit]','手机进入时间估算');await mobile.page.check('[name=estimateSource][value=MANUAL]');await mobile.page.fill('[name=estimateMonthlyAmount]','40000');await save(mobile);
    await mobile.assert(await mobile.page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),'手机无横向溢出');
    const value=await mobile.page.inputValue('[name=estimateMonthlyAmount]');
    for(const tab of ['overview','principle','plan'])await mobile.click(`[data-retire-tab=${tab}]`,'手机切换页签');
    await mobile.assert(await mobile.page.inputValue('[name=estimateMonthlyAmount]')===value,'三页签保留结余输入');await shot(mobile,'mobile-settings');
  });
  await ui.goto('/goals/new/custom');await ui.page.fill('[name=name]','合成收益率目标');await ui.page.check('[name=metric][value=RETURN_XIRR]');await ui.page.fill('[name=targetValue]','7');await ui.page.locator('button[type=submit]').click();await ui.page.waitForLoadState('networkidle');
  await ui.assert(await ui.page.locator('[data-goal-estimate-result]').count()===0,'收益率目标不伪造结余达成日期');
  const returnGoal = db.num(`SELECT id FROM family_goal WHERE family_id=${state.family} AND metric='RETURN_XIRR'`);
  const cutoff = db.one('SELECT CURDATE()');
  await ui.goto('/dashboard');
  const returnCard = ui.page.locator('[data-goal-strip-card]').filter({has:ui.page.locator(`a[href="/goals/${returnGoal}"]`)});
  const returns = await returnCard.innerText();
  await ui.assert(returns.includes('200.0% / 7.0%') && !/累计收益|截至|账期未定稿|未满一年|还剩|长期|达标/.test(returns),
    '仪表盘保留正在累计的收益和年度目标，详情包含口径');
  await ui.assert((await returnCard.locator('.goal-strip-progress').innerText()).trim()==='2857.1%','超目标显示实际比例');
  await ui.assert(await returnCard.locator('[data-goal-strip-axis]').evaluate(el=>
    el.clientWidth>0&&el.clientWidth===el.firstElementChild.clientWidth),'超目标的条宽封顶');
  await ui.assert((await ui.page.locator('[data-estimate-dashboard]').innerText())==='已达成','已达成的退休目标不显示未来月份');
  // Same six-month fixture, with both goals in progress. Prior net worth is 3,000,000.
  const setCash=amount=>db.raw(`UPDATE period_snapshot s JOIN period p ON p.id=s.period_id SET s.end_balance=${amount}
    WHERE p.family_id=${state.family} AND s.account_id=${state.cash} AND p.status='OPEN'`);
  setCash(5105000);
  await dashboardPair(ui,returnGoal,dateAfter(123),'desktop');
  await ui.phone(async mobile=>{
    await login(mobile.page,state.username);
    for(const width of [390,320]){
      await mobile.page.setViewportSize({width,height:844});
      await dashboardPair(mobile,returnGoal,dateAfter(123),'mobile-'+width);
    }
  });
  await returnCard.locator('[data-kpi-info]').click();
  const explanation=await returnCard.locator('[data-goal-progress-summary]').innerText();
  await ui.assert(explanation.includes('50.0%')&&explanation.includes('年度达标'),'收益摘要解释实时进度与年度判定');
  setCash(4940000);
  await ui.goto('/dashboard');
  await ui.assert((await returnCard.innerText()).includes('-2.0% / 7.0%') &&
    await returnCard.locator('[data-goal-strip-axis]').evaluate(el=>el.clientWidth>0&&el.firstElementChild.clientWidth===0),
    '亏损时保留负收益和空进度轴');
  setCash(11000000);
  await ui.goto('/dashboard');
  await returnCard.getByText('合成收益率目标', {exact:true}).click();
  await ui.page.waitForURL(`**/goals/${returnGoal}`);
  await ui.assert((await ui.page.locator('main').innerText()).includes('累计收益 / 年度目标'),'收益目标详情标明实际口径');
  await ui.assert((await ui.page.locator('main').innerText()).includes('未满一年'),'短期超目标不判定年度达标');
  await ui.goto('/goals');
  await ui.assert((await ui.page.locator(`a[href="/goals/${returnGoal}"]`).innerText()).includes('截至 '+cutoff),'目标列表显示相同收益截止日');
  // Add a futures snapshot after saving the goal to check that the all-family scope follows it.
  db.raw(`INSERT INTO account(family_id,display_name,type,currency) VALUES(${state.family},'合成期货','FUTURES','CNY')`);
  db.raw(`INSERT INTO period_snapshot(period_id,account_id,end_balance,submitted_by,source_tag)
    SELECT p.id,a.id,600000,${state.member},'SYNC_FUTURES' FROM period p JOIN account a ON a.family_id=p.family_id
    WHERE p.family_id=${state.family} AND p.status='OPEN' AND a.type='FUTURES'`);
  await ui.goto('/dashboard');
  await ui.assert((await ui.page.locator('.kpi-card').filter({hasText:'净资产'}).locator('.kpi-value').first().innerText()).includes('9,600,000'),
    '仪表盘净资产纳入期货账面权益');
  await ui.assert((await returnCard.innerText()).includes('200.0% / 7.0%'),'新增期货首期权益归入开账本金');
  await ui.page.locator('[data-goal-strip-card]').getByText('合成财务自由目标', {exact:true}).click();
  await ui.page.waitForURL(`**/goals/${state.goal}/retirement`);
  await ui.assert((await ui.page.locator('[data-retire-value=assets]').innerText()).includes('11,600,000.00'),'已保存的全家退休计划纳入新增期货权益');
  await ui.assert((await ui.page.locator('[data-retire-value=net-worth]').innerText()).includes('9,600,000.00'),'退休全家净资产与仪表盘一致');
  await ui.goto(`/goals/${state.goal}/retirement?tab=plan`);
  await ui.click('#retire-scope > summary','打开家庭资金范围');
  await ui.choose('fundingScope','FAMILY_FINANCIAL_NET');
  await ui.page.waitForFunction(()=>document.querySelector('[data-retire-value=assets]')?.textContent.includes('9,600,000.00'));
  await ui.click('[data-retire-save]','保存退休净额口径');
  await ui.page.waitForURL(`**/goals/${state.goal}/retirement`);
  await ui.assert((await ui.page.locator('[data-retire-value=assets]').innerText()).includes('9,600,000.00'),'净可支用资金扣除全部负债一次');
  const updateFutures = balance => db.raw(`UPDATE period_snapshot s JOIN period p ON p.id=s.period_id
    JOIN account a ON a.id=s.account_id SET s.end_balance=${balance}
    WHERE p.family_id=${state.family} AND p.status='OPEN' AND a.type='FUTURES'`);
  // Reproduce the snapshot and valuation event that an automatic refresh writes together.
  updateFutures(900000);
  db.raw(`INSERT INTO stock_valuation_event(family_id,account_id,period_id,prev_balance,new_balance,delta,trigger_kind,source_tag)
    SELECT p.family_id,a.id,p.id,600000,900000,300000,'CRON','SYNC_FUTURES'
    FROM period p JOIN account a ON a.family_id=p.family_id
    WHERE p.family_id=${state.family} AND p.status='OPEN' AND a.type='FUTURES'`);
  await ui.goto('/dashboard');
  await ui.assert((await returnCard.innerText()).includes('210.0% / 7.0%'),'新期货账户首期已有自动估值事件时，已入账盈亏进入目标收益');
  db.raw(`INSERT INTO period_snapshot(period_id,account_id,end_balance,submitted_by,source_tag)
    SELECT p.id,a.id,600000,${state.member},'MANUAL' FROM period p JOIN account a ON a.family_id=p.family_id
    WHERE p.family_id=${state.family} AND p.period_start=DATE_SUB('${current}',INTERVAL 1 MONTH) AND a.type='FUTURES'`);
  await ui.goto('/dashboard');
  await ui.assert((await returnCard.innerText()).includes('175.0% / 7.0%'),'已有期初余额的期货估值进入当期累计收益');
  updateFutures(1260000);
  await ui.goto('/dashboard');
  await ui.assert((await returnCard.innerText()).includes('185.0% / 7.0%'),'关账前刷新期货估值即更新收益目标');
  await ui.goto('/goals/new/custom');await ui.page.fill('[name=name]','合成储蓄率目标');await ui.page.check('[name=metric][value=SAVINGS_RATE]');await ui.page.fill('[name=targetValue]','60');await ui.page.locator('button[type=submit]').click();await ui.page.waitForLoadState('networkidle');
  const savingsGoal = db.num(`SELECT id FROM family_goal WHERE family_id=${state.family} AND metric='SAVINGS_RATE'`);
  await ui.goto('/dashboard');
  const savings = ui.page.locator('[data-goal-strip-card]').filter({has:ui.page.locator(`a[href="/goals/${savingsGoal}"]`)});
  await ui.assert((await savings.innerText()).includes('— / 60.0%') && await savings.locator('[data-goal-strip-axis]').count()===0,'缺收入时不伪造当前值和进度');
  await ui.assert((await ui.page.locator('[data-dash-savings]').innerText()).trim()==='—','首页不借用历史月份的储蓄率');
  db.raw(`INSERT INTO period_member_cashflow(family_id,period_id,member_id,total_income_input,total_expense_input)
    SELECT family_id,id,${state.member},80000,20000 FROM period WHERE family_id=${state.family} AND status='OPEN'`);
  await ui.goto('/dashboard');
  await ui.assert((await savings.innerText()).includes('75.0% / 60.0%'),'已入账的当期收支立即更新储蓄率');
  await ui.assert((await ui.page.locator('[data-dash-savings]').innerText()).trim()==='75.0%','储蓄率和本期目标使用同一收支');
  const currentReturn=await ui.page.locator('.kpi-card').filter({hasText:'本月资产收益'}).locator('.kpi-value').innerText();
  await ui.goto('/dashboard?range=1M');
  await ui.assert(currentReturn!=='—' && (await ui.page.locator('.kpi-card').filter({hasText:'本月资产收益'}).locator('.kpi-value').innerText())===currentReturn,'1M 仍使用上期余额计算本月收益');
  await ui.assert(await ui.page.evaluate(()=>window.financeCharts?.netWorth?.data?.labels?.length===1),'1M 图表只有所选月份');
  await ui.goto('/dashboard');
  await ui.assert((await returnCard.innerText()).includes('183.3% / 7.0%'),'当期净流入从实时投资收益中扣除');
  await ui.goto(`/goals/${state.goal}/retirement?tab=plan`);
  await ui.click('#retire-scope > summary','打开家庭资金范围');
  await ui.choose('fundingScope','FAMILY_FINANCIAL');
  await ui.click('[data-retire-save]','恢复本测试使用的毛额口径');
  await ui.page.waitForURL(`**/goals/${state.goal}/retirement`);
  await ui.assert(db.num(`SELECT COUNT(*) FROM llm_prompt_record WHERE family_id=${state.family}`)===0,'本流程没有模型准备/调用');
  await insights(ui);
  await login(ui.page,USER);
},async cleanup(ui,report){
  if(!state.family)return;const f=state.family;
  db.raw(`DELETE FROM llm_prompt_record WHERE family_id=${f};DELETE FROM llm_system_prompt WHERE family_id=${f}`);
  db.raw(`DELETE FROM stock_valuation_event WHERE family_id=${f}`);
  db.raw(`DELETE FROM goal_ai_report WHERE goal_id IN(SELECT id FROM family_goal WHERE family_id=${f});DELETE FROM goal_account WHERE goal_id IN(SELECT id FROM family_goal WHERE family_id=${f});DELETE FROM retirement_plan WHERE family_id=${f};DELETE FROM family_goal WHERE family_id=${f};DELETE FROM audit_log WHERE family_id=${f};
    DELETE c FROM cash_flow c JOIN period p ON p.id=c.period_id WHERE p.family_id=${f};DELETE s FROM period_snapshot s JOIN period p ON p.id=s.period_id WHERE p.family_id=${f};DELETE t FROM snapshot_todo t JOIN period p ON p.id=t.period_id WHERE p.family_id=${f};DELETE FROM period_member_cashflow WHERE family_id=${f};DELETE c FROM period_member_completion c JOIN period p ON p.id=c.period_id WHERE p.family_id=${f};DELETE a FROM period_account_attr a JOIN period p ON p.id=a.period_id WHERE p.family_id=${f};DELETE g FROM period_account_group g JOIN period p ON p.id=g.period_id WHERE p.family_id=${f};DELETE FROM fx_rate WHERE family_id=${f};DELETE FROM period WHERE family_id=${f};DELETE FROM account WHERE family_id=${f};DELETE FROM family_runtime_config WHERE family_id=${f};DELETE FROM persistent_logins WHERE username=${q(state.username)};DELETE FROM member WHERE family_id=${f};DELETE FROM family WHERE id=${f}`);
  report.info('目标隔离家庭与全部样本已清理');state.family=null;
}};
