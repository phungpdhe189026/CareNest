(() => {
  const offer = document.getElementById('loyaltyOffer');
  const data = offer.dataset;
  const fields = offer.closest('form').elements;
  const formatter = new Intl.NumberFormat('vi-VN');
  let original = Number(data.price || 0);
  function update(price) {
    original = price;
    const steps = Math.min(Math.floor(data.balance / data.step),
      Math.floor(Math.round(price * 100) * data.cap / (10000 * data.value)));
    const box = fields.usePoints;
    box.disabled = steps < 1;
    if (box.disabled) box.checked = false;
    const points = box.checked ? steps * data.step : 0;
    const discount = box.checked ? steps * data.value : 0;
    fields.points.value = points;
    fields.discount.value = discount;
    const net = price - discount;
    document.getElementById('pointsUnavailable').hidden = !box.disabled;
    document.getElementById('pointsAvailable').hidden = box.disabled;
    document.getElementById('redeemPoints').textContent = formatter.format(steps * data.step);
    document.getElementById('redeemValue').textContent = formatter.format(steps * data.value);
    document.getElementById('pointsSummary').hidden = !price;
    document.getElementById('pointsDiscount').textContent = formatter.format(discount);
    document.getElementById('pointsEarned').textContent = formatter.format(Math.floor(net / data.unit));
    document.getElementById('pointsPaid').hidden = net !== 0;
    const total = document.getElementById('summaryTotalAmount') || document.getElementById('paymentNet');
    if (total) total.textContent = formatter.format(net) + ' ' + data.currency;
    return net;
  }
  window.updateLoyalty = update;
  fields.usePoints.addEventListener('change', () => update(original));
  update(original);
})();
