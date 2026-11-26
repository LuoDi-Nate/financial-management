'use strict';

document.querySelectorAll('[data-roll-open]').forEach(form => {
  const { product, date, kind, contract, price, fee, index } = form.elements;
  const status = form.querySelector('[data-open-quote]');
  const priceHint = form.querySelector('[data-open-price-hint]');
  const submit = form.querySelector('button[value=open]');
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

  async function updateContracts() {
    request?.abort();
    const controller = new AbortController();
    request = controller;
    const previous = contract.value;
    submit.disabled = true;
    contract.replaceChildren(new Option('查询合约中…', ''));
    status.textContent = '';
    showPriceFields();
    if (!date.value || !date.validity.valid) {
      contract.replaceChildren(new Option('请选择有效日期', ''));
      return;
    }
    try {
      const query = new URLSearchParams({ product: product.value, date: date.value });
      const response = await fetch(`${form.dataset.choices}?${query}`, { signal: controller.signal });
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      const { quoteDate, contracts } = await response.json();
      if (controller.signal.aborted) return;
      const options = contracts.map(choice => {
        const option = new Option(choice.label, choice.code);
        if (choice.settlement != null) option.dataset.settlement = choice.settlement;
        return option;
      });
      contract.replaceChildren(...(options.length ? options : [new Option('暂无合约', '')]));
      if (contracts.some(choice => choice.code === previous)) contract.value = previous;
      status.textContent = quoteDate ? `行情 ${quoteDate}` : '暂无可用行情';
      submit.disabled = options.length === 0;
    } catch (error) {
      if (controller.signal.aborted) return;
      contract.replaceChildren(new Option('合约查询失败', ''));
      status.textContent = '请重选日期或标的再试。';
    }
    showPriceFields();
  }

  [product, date].forEach(input => input.addEventListener('change', updateContracts));
  contract.addEventListener('change', showPriceFields);
  const priceDrafts = { OPEN: price.value, BASELINE: '' };
  let previousKind = kind.value;
  kind.addEventListener('change', () => {
    priceDrafts[previousKind] = price.value;
    price.value = priceDrafts[kind.value];
    previousKind = kind.value;
    showPriceFields();
  });
  showPriceFields();
});
