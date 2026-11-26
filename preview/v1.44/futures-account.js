'use strict';

const get = id => document.getElementById(id);
const labels = { other: '其他', stock: '股票', futures: '期货' };
const previewKey = 'v144-futures-accounts';
const accounts = JSON.parse(sessionStorage.getItem(previewKey)) ?? [
  { id: 1, name: '股指期货专用账户', type: 'other', owner: '本人', balance: 700000, sampleBook: true },
  { id: 2, name: '证券账户', type: 'stock', owner: '共同', balance: 120000, mixed: true },
  { id: 3, name: '期货账户', type: 'futures', owner: '本人', balance: null },
];
const sectionLabels = { directory: '账户簿', 'account-form': '', 'account-detail': '', entry: '本期填报' };
const currency = new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY', minimumFractionDigits: 0 });
let activeAccount = null;
let editing = false;
let confirming = false;
let filter = 'all';

function saveAccounts() {
  sessionStorage.setItem(previewKey, JSON.stringify(accounts));
}

function setBookLink(link, account) {
  const opened = account.sampleBook || account.opening;
  link.href = `futures-roll.html?account=${account.id}`;
  link.textContent = opened ? '滚贴水账本' : '开启滚贴水';
}

function show(section, label = sectionLabels[section]) {
  for (const id of Object.keys(sectionLabels)) get(id).hidden = id !== section;
  get('location-label').textContent = label;
  get('account-feedback').hidden = true;
  get(section).querySelector('h1').focus();
}

function renderDirectory() {
  const rows = get('account-rows');
  rows.replaceChildren();
  for (const account of accounts) {
    if (filter !== 'all' && filter !== account.type) continue;
    const row = document.createElement('div');
    row.className = 'account-preview-row';
    const heading = document.createElement('div');
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'btn-ghost';
    button.textContent = account.name;
    button.addEventListener('click', () => openDetail(account));
    const meta = document.createElement('p');
    meta.className = 'roll-muted';
    meta.textContent = `${labels[account.type]} · 人民币`;
    heading.append(button, meta);
    const balance = document.createElement('span');
    balance.className = 'font-mono tnum';
    balance.textContent = account.balance == null ? '待填报' : currency.format(account.balance);
    const actions = document.createElement('div');
    actions.className = 'account-preview-actions';
    actions.append(balance);
    if (account.type === 'futures' || account.sampleBook || account.opening) {
      const book = document.createElement('a');
      book.className = 'btn-paper';
      setBookLink(book, account);
      actions.append(book);
    }
    row.append(heading, actions);
    rows.append(row);
  }
  get('account-empty').hidden = rows.childElementCount > 0;
}

function openDetail(account) {
  activeAccount = account;
  get('detail-title').textContent = account.name;
  get('detail-type').textContent = labels[account.type];
  get('detail-amount').textContent = account.balance == null ? '待填报' : currency.format(account.balance);
  get('detail-history').hidden = !account.sampleBook;
  get('detail-funds').hidden = !account.sampleBook;
  const book = get('roll-book-link');
  book.hidden = account.type !== 'futures' && !account.sampleBook && !account.opening;
  setBookLink(book, account);
  show('account-detail', account.name);
}

function updateTypeChange() {
  confirming = false;
  const future = get('account-type').value === 'futures';
  const converting = editing && activeAccount.type !== 'futures' && future;
  const blocked = converting && activeAccount.mixed;
  get('type-change').hidden = !converting;
  get('type-change-note').textContent = blocked ? '这个账户还有股票持仓，暂不能转换。' : '将此账户改为期货账户。';
  get('type-change-detail').textContent = blocked ? '请选择专门记录期货的账户。' : '保留余额、划转与滚贴水记录。转换后按高风险投资账户归类。';
  get('save-account').disabled = blocked;
  get('save-account').textContent = converting && !blocked ? '检查转换' : '保存账户';
}

function openForm(account) {
  activeAccount = account;
  editing = Boolean(account);
  const title = editing ? '编辑账户' : '添加账户';
  show('account-form', title);
  get('form-title').textContent = title;
  get('account-name').value = account?.name ?? '';
  get('account-type').value = account?.type ?? 'other';
  get('account-owner').value = account?.owner ?? '共同';
  for (const id of ['account-type', 'account-owner']) get(id).dispatchEvent(new Event('change'));
  get('account-name').focus();
}

function notice(text) {
  get('account-feedback').textContent = text;
  get('account-feedback').hidden = false;
}

get('add-account').addEventListener('click', () => openForm(null));
get('edit-profile').addEventListener('click', () => openForm(activeAccount));
get('account-type').addEventListener('change', updateTypeChange);
get('cancel-account').addEventListener('click', () => {
  if (editing) openDetail(activeAccount);
  else show('directory');
});

for (const button of document.querySelectorAll('[data-filter]')) {
  button.addEventListener('click', () => {
    filter = button.dataset.filter;
    for (const item of button.parentElement.children) item.setAttribute('aria-pressed', item === button);
    renderDirectory();
  });
}

for (const button of document.querySelectorAll('[data-show]')) {
  button.addEventListener('click', () => {
    const section = button.dataset.show;
    if (section === 'account-detail') return openDetail(activeAccount);
    if (section === 'entry') {
      get('entry-account').textContent = activeAccount.name;
      get('entry-type').textContent = labels[activeAccount.type];
      get('entry-note').textContent = activeAccount.type === 'futures' ? '按券商结算后的全账户权益填报。' : '';
      get('entry-balance').value = activeAccount.balance ?? '';
    }
    show(section);
  });
}

get('profile-form').addEventListener('submit', event => {
  event.preventDefault();
  const name = get('account-name').value.trim();
  const type = get('account-type').value;
  if (!name) return get('account-name').focus();
  const converting = editing && activeAccount.type !== 'futures' && type === 'futures';
  if (converting && activeAccount.mixed) return;
  if (converting && !confirming) {
    confirming = true;
    get('type-change-note').textContent = '确认将此账户改为期货账户？';
    get('save-account').textContent = '确认转换';
    return;
  }
  const fields = { name, type, owner: get('account-owner').value };
  if (editing) Object.assign(activeAccount, fields);
  else {
    activeAccount = { ...fields, id: accounts.at(-1).id + 1, balance: null };
    accounts.push(activeAccount);
  }
  saveAccounts();
  renderDirectory();
  openDetail(activeAccount);
  notice(converting ? '已转换为期货账户' : '账户已保存');
});

get('preview-balance-form').addEventListener('submit', event => {
  event.preventDefault();
  activeAccount.balance = get('entry-balance').valueAsNumber;
  saveAccounts();
  renderDirectory();
  openDetail(activeAccount);
  notice('本期余额已填报');
});

saveAccounts();
window.addEventListener('pageshow', event => { if (event.persisted) location.reload(); });
renderDirectory();
