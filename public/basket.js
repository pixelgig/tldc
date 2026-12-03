(() => {
  const basket = document.getElementById('estimate');
  if (!basket) return;
  const storageKey = 'tldc-saved-basket-v1';
  const items = new Map();
  const catalogue = new Map();
  const language = () => document.documentElement.lang === 'hi' ? 1 : 0;
  const t = (en, hi) => [en, hi][language()];
  const list = document.getElementById('basket-lines');
  const feedback = document.getElementById('basket-feedback');
  const subtotal = document.getElementById('basket-subtotal');
  const pickup = document.getElementById('basket-pickup');
  const estimateLink = document.getElementById('estimate-link');
  const save = document.getElementById('basket-save');
  const restore = document.getElementById('basket-restore');
  let saved = null;
  try { saved = JSON.parse(localStorage.getItem(storageKey)); } catch {}
  restore.hidden = !Array.isArray(saved);
  const format = new Intl.NumberFormat('en-IN', {style:'currency', currency:'INR', minimumFractionDigits:0, maximumFractionDigits:2});
  const money = paise => format.format(paise / 100);
  const name = item => t(item.en, item.hi);
  const unit = item => item.unit === 'kg' ? t('kg', 'किलो') : item.unit === 'seat' ? t('seat', 'सीट') : t('item', 'पीस');
  const validQuantity = (item, quantity) => Number.isInteger(quantity) &&
    quantity > 0 && quantity <= 999000 && (item.unit === 'kg' || quantity % 1000 === 0);

  function element(tag, text, className) {
    const node = document.createElement(tag);
    if (text) node.textContent = text;
    if (className) node.className = className;
    return node;
  }

  function amount(item, quantity) {
    return Math.round(item.rate * quantity / 1000);
  }

  function pricedSubtotal() {
    let total = 0;
    for (const [id, quantity] of items) {
      const item = catalogue.get(id);
      if (item.rate !== null) total += amount(item, quantity);
    }
    return total;
  }

  function updateSubtotal() {
    subtotal.textContent = money(pricedSubtotal());
    const anyPriced = [...items.keys()].some(id => catalogue.get(id).rate !== null);
    subtotal.parentElement.hidden = !anyPriced;
    document.getElementById('basket-empty').hidden = items.size > 0;
    save.disabled = !items.size;
    pickup.disabled = !items.size;
    estimateLink.textContent = t('View estimate', 'अनुमान देखें') + (items.size ? ' (' + items.size + ')' : '');
  }

  function render() {
    list.replaceChildren();
    for (const [id, quantity] of items) {
      const item = catalogue.get(id);
      const li = element('li');
      li.append(element('strong', name(item)));
      const controls = element('div', '', 'basket-controls');
      const remove = element('button', t('Remove', 'हटाएँ'), 'button secondary');
      remove.type = 'button';
      remove.setAttribute('aria-label', t('Remove ', 'हटाएँ ') + name(item));
      remove.addEventListener('click', () => {
        items.delete(id);
        render();
        (list.querySelector('button') ?? item.add).focus();
      });
      if (item.rate === null) {
        li.append(element('small', t('Confirm price and billing unit with shop', 'कीमत और इकाई दुकान से पूछें')));
      } else {
        const price = element('small', money(item.rate) + '/' + unit(item));
        const label = element('label', t('Quantity', 'मात्रा'), 'field');
        const input = element('input');
        input.type = 'number';
        input.inputMode = item.unit === 'kg' ? 'decimal' : 'numeric';
        input.min = item.unit === 'kg' ? '0.001' : '1';
        input.max = '999';
        input.step = input.min;
        input.value = String(quantity / 1000);
        input.setAttribute('aria-label', name(item) + ', ' + t('quantity in ', 'मात्रा ') + unit(item));
        const line = element('output', money(amount(item, quantity)));
        input.addEventListener('change', () => {
          const next = Math.round(input.valueAsNumber * 1000);
          if (!input.validity.valid || !validQuantity(item, next)) {
            input.value = String(items.get(id) / 1000);
            feedback.textContent = t('Enter a valid quantity for this service.', 'इस सेवा की सही मात्रा डालें।');
            return;
          }
          items.set(id, next);
          line.textContent = money(amount(item, next));
          feedback.textContent = '';
          updateSubtotal();
        });
        label.append(input);
        li.append(price);
        controls.append(label, line);
      }
      controls.append(remove);
      li.append(controls);
      list.append(li);
    }
    for (const [id, item] of catalogue) {
      const added = items.has(id);
      item.add.disabled = added && item.rate === null;
      item.add.textContent = item.add.disabled ? t('Added to estimate', 'अनुमान में जोड़ा गया') :
        added ? t('Add another', 'एक और जोड़ें') : t('Add to estimate', 'अनुमान में जोड़ें');
      item.add.setAttribute('aria-label', name(item) + ' · ' + item.add.textContent);
    }
    updateSubtotal();
  }

  for (const row of document.querySelectorAll('.rate-row')) {
    const id = row.dataset.name;
    const price = row.querySelector('dd').textContent;
    const value = price.match(/₹([0-9,]+)/);
    const declaredUnit = row.querySelector('dd small span');
    const add = element('button', '', 'basket-add');
    const item = {
      en: id, hi: row.dataset.hindi, add,
      rate: value && declaredUnit ? Number(value[1].replaceAll(',', '')) * 100 : null,
      unit: declaredUnit?.dataset.en ?? declaredUnit?.textContent
    };
    catalogue.set(id, item);
    add.type = 'button';
    add.addEventListener('click', () => {
      const current = items.get(id) ?? 0;
      if (current >= 999000 || (item.rate === null && current)) return;
      const next = Math.min(999000, current + 1000);
      items.set(id, next);
      render();
      feedback.textContent = name(item) + t(' added to your estimate.', ' अनुमान में जोड़ा गया।');
    });
    row.querySelector('dt').append(document.createElement('br'), add);
  }

  save.addEventListener('click', () => {
    try {
      const entries = [...items];
      localStorage.setItem(storageKey, JSON.stringify(entries));
      saved = entries;
      restore.hidden = false;
      feedback.textContent = t('Basket saved on this phone.', 'सूची इस फ़ोन पर सहेज ली गई।');
    } catch {
      feedback.textContent = t('This browser could not save the basket.', 'इस ब्राउज़र में सूची सहेजी नहीं जा सकी।');
    }
  });
  restore.addEventListener('click', () => {
    items.clear();
    for (const entry of saved) {
      if (!Array.isArray(entry)) continue;
      const [id, quantity] = entry;
      const item = catalogue.get(id);
      if (item && validQuantity(item, quantity)) items.set(id, quantity);
    }
    render();
    feedback.textContent = items.size ? t('Saved basket loaded at today’s rates.', 'सहेजी गई सूची आज की दरों पर खुल गई।') :
      t('No saved items match the current rate card.', 'सहेजी गई कोई सेवा मौजूदा दर कार्ड में नहीं मिली।');
  });
  pickup.addEventListener('click', () => {
    const lines = [];
    for (const [id, quantity] of items) {
      const item = catalogue.get(id);
      lines.push(item.rate === null
        ? name(item) + t(' · please quote', ' · कृपया कीमत बताएं')
        : name(item) + ' × ' + quantity / 1000 + ' ' + unit(item) + ' · ' + money(amount(item, quantity)));
    }
    if ([...items.keys()].some(id => catalogue.get(id).rate !== null)) {
      lines.push(t('Estimated subtotal: ', 'अनुमानित उप-योग: ') + money(pricedSubtotal()));
    }
    document.dispatchEvent(new CustomEvent('tldc-basket-pickup', {detail: lines.join('\n')}));
  });
  document.addEventListener('tldc-storefront-language', () => {
    feedback.textContent = '';
    render();
  });
  basket.hidden = false;
  estimateLink.hidden = false;
  render();
})();
