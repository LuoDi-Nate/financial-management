(() => {
  'use strict';
  const manual = document.querySelector('#manual');
  const nav = manual.querySelector('#guide-nav');
  const search = nav.querySelector('#guide-query');
  const found = nav.querySelector('#guide-found');
  const groups = [...nav.querySelectorAll('.guide-group')];
  const links = [...nav.querySelectorAll('.toc-card')];
  const path = [...manual.querySelectorAll('.guide-path a')];
  const chapters = [...manual.querySelectorAll('.chapter')];
  const compact = matchMedia('(max-width: 1000px)');
  const header = document.querySelector('body > header');
  const rail = nav.closest('aside');
  const index = links.map(link => {
    const chapter = document.getElementById(link.hash.slice(1));
    // 翻页链接重复了下一章的标题，不能作为本章关键词。
    const content = [...chapter.querySelectorAll('h2, .location, ol')].map(el => el.textContent);
    return {link, chapter, group: link.closest('details'), text: content.join(' ').toLowerCase()};
  });
  let active;

  function sizeHeader() {
    const top = (header?.offsetHeight || 60) + 4;
    manual.style.setProperty('--header-height', top + 'px');
    manual.style.setProperty('--nav-offset', (top + (compact.matches ? 58 : 15)) + 'px');
  }
  function layout() {
    nav.open = !compact.matches;
    sizeHeader();
  }
  layout();
  compact.addEventListener('change', layout);
  if (header && window.ResizeObserver) new ResizeObserver(sizeHeader).observe(header);

  function filter() {
    const term = search.value.trim().toLowerCase();
    let count = 0;
    for (const {link, text} of index) {
      link.hidden = !text.includes(term);
      if (!link.hidden) count++;
    }
    for (const group of groups) {
      group.hidden = !group.querySelector('a:not([hidden])');
      group.open = term ? !group.hidden : group === active.group;
    }
    found.hidden = !term;
    found.textContent = count ? '找到 ' + count + ' 节' : '没有匹配的章节，试试“收支”或“账户”。';
    rail.scrollTop = 0;
  }
  search.addEventListener('input', filter);
  search.addEventListener('keydown', event => {
    if (event.key === 'Enter' && !event.isComposing) {
      event.preventDefault();
      const term = search.value.trim().toLowerCase();
      const match = links.find(link => link.textContent.toLowerCase().includes(term));
      (match || links.find(link => !link.hidden))?.click();
    }
    if (event.key === 'Escape' && !search.value && compact.matches) nav.open = false;
  });

  // Keep all chapters server-rendered for readers without scripting and for print.
  function showChapter(moveFocus = true) {
    const home = location.hash === '#top';
    if (!home || !active) active = index.find(item => item.link.hash === location.hash) || index[0];
    chapters.forEach(chapter => { chapter.hidden = chapter !== active.chapter; });
    for (const link of [...links, ...path]) {
      if (link.hash === active.link.hash) link.setAttribute('aria-current', 'location');
      else link.removeAttribute('aria-current');
    }
    search.value = '';
    filter();
    nav.querySelector('#guide-active').textContent = active.link.textContent;
    nav.open = home || !compact.matches;
    if (moveFocus) {
      (home ? search : active.chapter).focus({preventScroll: true});
    }
    if (!compact.matches) {
      const offset = active.link.getBoundingClientRect().bottom - rail.getBoundingClientRect().bottom;
      if (offset > 0) rail.scrollTop += offset + 14;
    }
    window.scrollTo(0, 0);
  }
  manual.addEventListener('click', event => {
    const target = event.target.closest('a[href^="#"]');
    if (target && target.hash === location.hash) {
      event.preventDefault();
      showChapter();
    }
  });
  window.addEventListener('hashchange', () => showChapter());
  showChapter(false);

  const zoom = document.querySelector('#manual-zoom');
  if (zoom.showModal) {
    manual.querySelectorAll('.fig a').forEach(link => link.addEventListener('click', event => {
      if (event.ctrlKey || event.metaKey || event.shiftKey) return;
      event.preventDefault();
      const img = link.querySelector('img');
      const large = zoom.querySelector('img');
      large.src = img.src;
      large.alt = img.alt;
      zoom.querySelector('p').textContent = img.alt;
      zoom.showModal();
      zoom.querySelector('div').scrollTo(0, 0);
    }));
    zoom.querySelector('button').onclick = () => zoom.close();
    zoom.addEventListener('click', e => { if (e.target === zoom) zoom.close(); });
  }

  const tour = manual.querySelector('[data-tour]');
  const steps = [
    ['账户簿', '工资卡', '现金 · 人民币', '先选一张常用卡', '小满开了一个家庭账本，从自己的工资卡开始。给它取个好认的名字，选好币种和主理人。', '添加账户'],
    ['第一个月', '¥20,000', '工资卡 · 期末余额', '开周期，记下起点', '在管理页开本月周期。银行里已有 2 万元，直接填在工资卡的本期余额。', '保存余额'],
    ['下个月 · 工资卡', '¥28,000', '上期 20,000 ＋ 工资 8,000', '工资到了', '小满收到 8000 元。填报时选现金收入，选工资卡，加一笔后余额随之增加。', '记支出'],
    ['本月 · 工资卡', '¥26,000', '收入 8,000 − 支出 2,000', '核对余额', '日常支出 2000 元，已从工资卡扣除。核对银行余额也是 26000 元。另有基金 6000 元、证券 8000 元。', '看仪表盘'],
    ['家庭净资产', '¥40,000', '比上期多 6,300 元', '钱是怎么增加的？', '上期全家有 33700 元，本期没有负债。工资结余 6000 元，基金和证券合计涨了 300 元。', '再试一次']
  ];
  let step = 0;
  function renderStep() {
    const [where, value, context, title, note, button] = steps[step];
    for (const [key, text] of Object.entries({place: where, value, context,
      'step-title': title, instruction: note, next: button, index: (step + 1) + ' / ' + steps.length})) {
      tour.querySelector('[data-' + key + ']').textContent = text;
    }
    tour.querySelector('[data-prev]').disabled = step === 0;
  }
  tour.querySelector('[data-next]').onclick = () => { step = (step + 1) % steps.length; renderStep(); };
  tour.querySelector('[data-prev]').onclick = () => { if (step) step--; renderStep(); };
  renderStep();
  tour.hidden = false;

  // Only synthetic examples are used. No requests or ledger writes.
  const demos = {
    order: [
      '先记工资，20000 + 8000 = 28000 元。最后和银行核对，余额正好是 28000 元。',
      '先填已含工资的 28000 元，再加 8000 元，变成 36000 元。多算了 8000 元，需核对流水并重新校准余额。'
    ],
    split: [
      [6000, 300, 0, '结余占了大头，另外 300 元来自投资。'],
      [8000, -1700, 0, '存下 8000 元，投资亏损 1700 元，净资产仍然增加。'],
      [1000, 300, 5000, '本月才登记的旧存款有 5000 元，实际新赚并留下的只有 1300 元。']
    ],
    drill: [
      [100, '示例家庭资产 40000 元。先看分布图中的高风险部分。'],
      [25, '筛到高风险资产 10000 元。交叉透视里，小满名下的股票占 6000 元。'],
      [15, '小满的证券账户里有一只示例持仓，600 股 × 10 元，占家庭资产的 15%。']
    ],
    currency: [['人民币', 1], ['美元', 0.14], ['港币', 1.1]]
  };
  for (const panel of manual.querySelectorAll('[data-sim]')) {
    const key = panel.dataset.sim;
    const buttons = [...panel.querySelectorAll('button')];
    const output = panel.querySelector('output');
    function select(i) {
      buttons.forEach((btn, n) => btn.setAttribute('aria-pressed', String(n === i)));
      const row = demos[key][i];
      if (key === 'order') output.textContent = row;
      if (key === 'split') {
        panel.querySelectorAll('b').forEach((b, n) => {
          b.textContent = row[n].toLocaleString('zh-CN') + ' 元';
          b.classList.toggle('loss', row[n] < 0);
        });
        output.textContent = row[3];
      }
      if (key === 'drill') {
        panel.querySelector('.guide-ring').style.setProperty('--share', row[0] + '%');
        panel.querySelector('b').textContent = row[0] + '%';
        output.textContent = row[1];
      }
      if (key === 'currency') {
        const [unit, rate] = row;
        output.textContent = '示例汇率为每元人民币折合 ' + rate + ' ' + unit +
          '。净资产约 ' + Math.round(40000 * rate).toLocaleString('zh-CN') +
          ' ' + unit + '，工资卡占比仍为 65%。';
      }
    }
    buttons.forEach((button, i) => { button.onclick = () => select(i); });
    select(0);
    panel.hidden = false;
  }
})();
