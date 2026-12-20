// Runs only on the user-selected kfc.by page. Return names and prices, never HTML.
(() => {
  const found = new Map();
  const currency = /^(?:byn|br|руб(?:\.|ля|лей)?|р\.?|бел\.\s*руб\.?)(?![а-яa-z])/i;
  const amount = /(?:^|\s)(?:от\s*)?(\d{1,3}(?:[.,]\d{1,2})?)\s*(?:byn|br|руб(?:\.|ля|лей)?|р\.?|бел\.\s*руб\.?)(?![а-яa-z])/i;
  const clean = s => String(s || '').replace(/\s+/g, ' ').trim();
  function add(name, value) {
    name = clean(name);
    const cents = Math.round(Number(clean(value).replace(',', '.')) * 100);
    if (name.length < 2 || name.length > 90 || !/[a-zа-яё]/i.test(name)
        || /^(корзина|скидка|итого|доставка|заказать|добавить|сумма|оплатить|в корзину|купить|всего)/i.test(name)
        || amount.test(name) || !(cents > 0 && cents < 100000)) return;
    if (found.size < 300) found.set(name.toLowerCase(), {name, cents});
  }

  function structured(item) {
    if (!item || typeof item !== 'object') return;
    if (item.name && item.offers) {
      for (const offer of [].concat(item.offers)) {
        if (offer && (!offer.priceCurrency || offer.priceCurrency === 'BYN')) add(item.name, offer.price);
      }
    }
    Object.values(item).forEach(structured);
  }
  for (const node of document.querySelectorAll('script[type="application/ld+json"]')) {
    try { structured(JSON.parse(node.textContent)); } catch (_) { /* malformed metadata */ }
  }

  for (const node of document.querySelectorAll('[itemprop="price"], [class*="price" i], span, b, strong, p, button, div')) {
    if (node.childElementCount > 6 || !node.getClientRects().length || node.closest('del,s,strike')) continue;
    const text = clean(node.innerText)
      .replace(/(\d{1,3})\s*(?:руб|р)\.?\s*(\d{1,2})\s*коп\.?/i,
        (_, rubles, kopecks) => rubles + '.' + kopecks.padStart(2, '0') + ' BYN');
    if (!text || text.length > 46) continue;
    const match = text.match(amount);
    const isPrice = node.matches('[itemprop="price"], [class*="price" i]');
    const value = match ? match[1] : (isPrice && /^\d{1,3}(?:[.,]\d{1,2})?$/.test(text) ? text : null);
    if (!value) continue;
    let card = node;
    for (let depth = 0; card && depth < 8; depth++, card = card.parentElement) {
      const lines = card.innerText.split('\n').map(clean).filter(Boolean);
      if (lines.length > 22 || lines.filter(l => amount.test(l)).length > 2) break;
      const title = card.querySelector('[itemprop="name"], h1, h2, h3, h4, h5, [class*="title" i], [class*="name" i]');
      const before = lines.slice(0, lines.findIndex(l => l.includes(text) || amount.test(l)));
      const candidate = clean(title && title.innerText) ||
        before.find(l => /[a-zа-яё]{2}/i.test(l) && !currency.test(l) && !/^(хит|новинка|от|\d)/i.test(l)) ||
        (match && text.slice(0, match.index).trim());
      if (candidate) {
        add(candidate, value);
        break;
      }
    }
  }
  return Array.from(found.values());
})()
