(() => {
  const byId = id => document.getElementById(id);
  byId('guide-open')?.addEventListener('click', () => byId('guide').showModal());
  for (const button of document.querySelectorAll('[data-copy]')) {
    button.addEventListener('click', async () => {
      const source = byId(button.dataset.copy);
      const status = byId('copy-status');
      try {
        await navigator.clipboard.writeText(source.textContent);
        status.textContent = status.dataset.copied;
      } catch {
        window.getSelection().selectAllChildren(source);
        status.textContent = status.dataset.manual;
      }
    });
  }
  for (const form of document.querySelectorAll('.order form')) {
    form.addEventListener('submit', event => {
      const question = event.submitter?.dataset.confirm;
      if (question && !confirm(question)) event.preventDefault();
    });
  }
  const form = byId('checkout');
  if (!form || !byId('quantity')) return;
  const fields = form.elements;
  const qty = fields.quantity;
  const price = Math.round(Number(byId('unit').dataset.unit) * 100);
  const format = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 });
  const submit = byId('place');
  const description = byId('method-text');
  const transferText = description.textContent;
  const buttonLabel = submit.querySelector('span');
  const transferLabel = buttonLabel.textContent;
  let sending = false;

  function showError(field, message) {
    byId(field.name + 'Error').textContent = message;
    field.setAttribute('aria-invalid', String(Boolean(message)));
    return !message;
  }

  function update() {
    const n = Number(qty.value);
    const valid = /^[1-9]\d*$/.test(qty.value) && n <= Number(qty.max);
    const cash = fields.paymentMethod.value === 'COD';
    byId('minus').disabled = !valid || n <= 1;
    byId('plus').disabled = !valid || n >= Number(qty.max);
    byId('pieces').hidden = !valid;
    byId('piece-count').textContent = valid ? n : '';
    const gross = valid ? n * price / 100 : 0;
    const net = window.updateLoyalty?.(gross) ?? gross;
    byId('amount').textContent = valid ? format.format(net) : '\u2014';
    byId('currency').hidden = !valid;
    description.textContent = valid && !net ? description.dataset.paid : cash ? description.dataset.cash : transferText;
    buttonLabel.textContent = sending ? submit.dataset.sending
      : cash || !net ? submit.dataset.cash : transferLabel;
    submit.disabled = sending || !valid || submit.dataset.ready !== 'true';
    return showError(qty, valid ? '' : qty.dataset.range);
  }

  function validate(field) {
    const value = field.value.trim();
    let error = '';
    if (field.required && !value) error = form.dataset.required;
    else if (value.length > field.maxLength) error = form.dataset.length.replace('{max}', field.maxLength);
    else if (field.name === 'receiverPhone' &&
      !/^(?:0|\+84)(?:[35789]\d{8}|2\d{9})$/.test(value.replace(/[ .-]/g, ''))) {
      error = form.dataset.phone;
    }
    return showError(field, error);
  }

  const contact = [fields.receiverName, fields.receiverPhone, fields.deliveryAddress, fields.note];
  const drafts = { self: contact.map(field => field.dataset.self || ''), relative: ['', '', '', ''] };
  let current = fields.recipient.value;
  for (const field of contact) {
    field.addEventListener('blur', () => validate(field));
    field.addEventListener('input', () => validate(field));
  }
  form.addEventListener('change', event => {
    if (event.target.name === 'recipient') {
      drafts[current] = contact.map(field => field.value);
      current = fields.recipient.value;
      contact.forEach((field, index) => {
        field.value = drafts[current][index];
        showError(field, '');
      });
      form.querySelector('details').open = !!fields.note.value;
    }
    if (event.target.name === 'paymentMethod') byId('paymentMethodError').textContent = '';
    update();
  });
  qty.addEventListener('input', update);
  byId('minus').addEventListener('click', () => { qty.stepDown(); update(); });
  byId('plus').addEventListener('click', () => { qty.stepUp(); update(); });
  form.addEventListener('submit', event => {
    const valid = update();
    contact.forEach(field => { field.value = field.value.trim(); });
    const invalid = contact.filter(field => !validate(field));
    if (sending || !valid || invalid.length || submit.disabled) {
      event.preventDefault();
      if (invalid.includes(fields.note)) form.querySelector('details').open = true;
      (valid ? invalid[0] : qty)?.focus();
      return;
    }
    sending = true;
    update();
  });
  window.addEventListener('pageshow', () => { sending = false; update(); });
  update();
})();
