'use strict';

document.querySelectorAll('[data-roll-setup]').forEach(form => {
  const { product, cycle, price } = form.elements;
  const offers = Array.from(form.querySelectorAll('[data-setup-offer]'));
  const prices = new Map();
  const selection = () => product.value + ':' + cycle.value;
  prices.set(selection(), price.value);
  price.addEventListener('input', () => prices.set(selection(), price.value));
  const updatePrice = () => {
    const offer = offers.find(option => option.dataset.product === product.value && option.dataset.cycle === cycle.value);
    price.value = prices.get(selection()) ?? offer?.dataset.settlement ?? '';
  };
  product.addEventListener('change', updatePrice);
  cycle.addEventListener('change', updatePrice);
});

document.querySelectorAll('[data-roll-open]').forEach(form => {
  const { product, date, kind, contract, price, fee, index } = form.elements;
  const status = form.querySelector('[data-open-quote]');
  const priceHint = form.querySelector('[data-open-price-hint]');
  const submit = form.querySelector('button[value=open]');
  const refresh = form.querySelector('[data-open-refresh]');
  const queryForForm = () => new URLSearchParams({ product: product.value, date: date.value });
  let displayedQuery = queryForForm().toString();
  let request;

  function showPriceFields() {
    const baseline = kind.value === 'BASELINE';
    const settlement = contract.selectedOptions[0]?.dataset.settlement;
    form.querySelector('[data-open-date-label]').textContent = baseline ? '起算结算日' : '交易日';
    form.querySelector('[data-open-price-label]').textContent = baseline ? '起算结算价（点）' : '成交均价（点）';
    form.querySelector('[data-open-fee]').hidden = fee.disabled = baseline;
    form.querySelector('[data-open-index]').hidden = index.disabled = baseline;
    price.required = !baseline || !settlement;
    price.placeholder = baseline && settlement ? settlement : '';
    priceHint.textContent = baseline
      ? (settlement ? `留空采用当日结算价 ${settlement} 点。` : '请填写该日券商结算价。')
      : '按券商成交回报填写。';
  }

  async function updateContracts(reload = false) {
    request?.abort();
    const controller = new AbortController();
    request = controller;
    const query = queryForForm();
    const keep = displayedQuery === query.toString() && !!contract.value;
    const previous = contract.value;
    submit.disabled = true;
    refresh.disabled = true;
    if (!keep) contract.replaceChildren(new Option('查询合约中…', ''));
    showPriceFields();
    if (!date.value || !date.validity.valid) {
      contract.replaceChildren(new Option('请选择有效日期', ''));
      displayedQuery = null;
      status.textContent = '请选择有效日期。';
      return;
    }
    status.textContent = reload ? '正在补拉行情…' : '正在查询合约…';
    try {
      const options = { signal: controller.signal };
      if (reload) {
        options.method = 'POST';
        options.body = new URLSearchParams(Array.from(form.querySelectorAll('input[type=hidden][name]'),
          input => [input.name, input.value]));
      }
      const response = await fetch(`${form.dataset.choices}?${query}`, options);
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      const { quoteDate, contracts } = await response.json();
      if (controller.signal.aborted) return;
      const choices = contracts.map(choice => {
        const option = new Option(choice.label, choice.code);
        if (choice.settlement != null) option.dataset.settlement = choice.settlement;
        return option;
      });
      contract.replaceChildren(...(choices.length ? choices : [new Option('暂无合约', '')]));
      displayedQuery = query.toString();
      if (contracts.some(choice => choice.code === previous)) contract.value = previous;
      status.textContent = quoteDate ? `行情 ${quoteDate}` : choices.length
        ? '暂无行情，按合约月份列出。请以券商成交为准。' : '该日期无可选合约。';
    } catch (error) {
      if (controller.signal.aborted) return;
      if (!keep) contract.replaceChildren(new Option('合约查询失败', ''));
      status.textContent = keep ? '补拉失败，可继续使用当前列表。' : '合约查询失败，请重试。';
    } finally {
      if (!controller.signal.aborted) {
        submit.disabled = !contract.value;
        refresh.disabled = false;
        showPriceFields();
      }
    }
  }

  [product, date].forEach(input => input.addEventListener('change', () => updateContracts()));
  refresh.addEventListener('click', () => updateContracts(true));
  contract.addEventListener('change', showPriceFields);
  const priceDrafts = { OPEN: '', BASELINE: '', [kind.value]: price.value };
  let previousKind = kind.value;
  kind.addEventListener('change', () => {
    priceDrafts[previousKind] = price.value;
    price.value = priceDrafts[kind.value];
    previousKind = kind.value;
    showPriceFields();
  });
  showPriceFields();
});
