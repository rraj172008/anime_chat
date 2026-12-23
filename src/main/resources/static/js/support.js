/*
 * "Support the developer" button. It opens a small box with your UPI QR code.
 *
 * 1. Save your QR picture as  src/main/resources/static/img/support-qr.png  (support-qr.jpg also works).
 *    The button stays hidden until that picture exists.
 * 2. Optional: put your UPI ID between the quotes. People on a phone cannot scan their own screen,
 *    so this gives them a "Pay with a UPI app" button and a copy button.
 */
window.SUPPORT = {
  upiId: '',
  payeeName: 'Rishu Raj',
  title: 'Enjoying Anime Chat?',
  message: 'If you like this website, your support will mean a lot to me. Even a small amount helps me keep it running and add new stories.',
  thanks: 'Thank you for being here!',
};

(function () {
  'use strict';
  const S = window.SUPPORT, boxes = [...document.querySelectorAll('[data-support]')];
  if (!boxes.length) return;
  const upi = /^[\w.\-]{2,}@[a-z][a-z0-9.\-]+$/i.test(S.upiId.trim()) ? S.upiId.trim() : '';
  if (S.upiId.trim() && !upi) console.warn('support.js: that UPI ID does not look right, so it is not shown');

  function make(tag, cls, text) { const n = document.createElement(tag); if (cls) n.className = cls; if (text) n.textContent = text; return n; }
  const NS = 'http://www.w3.org/2000/svg';
  function cup() {
    const s = document.createElementNS(NS, 'svg'); s.setAttribute('viewBox', '0 0 32 32'); s.setAttribute('aria-hidden', 'true');
    [['steam', 'M11 9c-2-2 2-3 0-6M17 9c-2-2 2-3 0-6'], ['', 'M5 13h18v8a7 7 0 0 1-7 7h-4a7 7 0 0 1-7-7zM23 15h2.500a3.500 3.500 0 0 1 0 7H23']].forEach(([c, d]) => {
      const p = document.createElementNS(NS, 'path'); p.setAttribute('d', d); if (c) p.setAttribute('class', c); s.append(p);
    });
    return s;
  }

  function build(src) {
    const d = make('dialog', 'tip'), qr = make('img', 'tip-qr'), close = make('button', 'tip-x', '\u00D7');
    d.setAttribute('aria-labelledby', 'tip-title');
    close.type = 'button'; close.setAttribute('aria-label', 'Close'); close.addEventListener('click', () => d.close());
    qr.src = src; qr.alt = 'UPI QR code to support the developer';
    const title = make('h2', '', S.title); title.id = 'tip-title';
    d.append(close, title, make('p', 'tip-msg', S.message), qr, make('p', 'tip-how', 'Scan with PhonePe, Google Pay, Paytm or any UPI app'));

    const row = make('div', 'tip-row');
    if (upi) {
      const pay = make('a', 'tip-btn main phone-only', 'Pay with a UPI app');
      pay.href = 'upi://pay?pa=' + encodeURIComponent(upi).replace('%40', '@') + '&pn=' + encodeURIComponent(S.payeeName) + '&cu=INR&tn=' + encodeURIComponent('Support Anime Chat');
      const copy = make('button', 'tip-btn', 'Copy UPI ID'); copy.type = 'button';
      copy.addEventListener('click', async () => {
        try { await navigator.clipboard.writeText(upi); copy.textContent = 'Copied'; } catch (e) { copy.textContent = upi; }
        setTimeout(() => { copy.textContent = 'Copy UPI ID'; }, 2500);
      });
      row.append(pay, copy);
    }
    const save = make('a', 'tip-btn phone-only', 'Save QR'); save.href = src; save.download = 'anime-chat-support-qr'; row.append(save);
    d.append(row, make('p', 'tip-thanks', S.thanks));
    d.addEventListener('click', (e) => { if (e.target === d) d.close(); });           // a click outside the box
    document.body.append(d);
    return d;
  }

  /** Drops down from the button; opens upwards when there is no room below, and is centred on small screens. */
  function place(d, btn) {
    d.style.left = d.style.top = '';
    d.classList.remove('free');
    if (innerWidth <= 620) return;
    const b = btn.getBoundingClientRect(), w = d.offsetWidth, h = d.offsetHeight, gap = 12;
    let top = b.bottom + gap;
    if (top + h > innerHeight - gap) top = b.top - gap - h >= gap ? b.top - gap - h : Math.max(gap, innerHeight - gap - h);
    d.classList.add('free');
    d.style.top = top + 'px';
    d.style.left = Math.min(innerWidth - w - gap, Math.max(gap, b.left + b.width / 2 - w / 2)) + 'px';
  }

  function start(src) {
    let d = null, from = null;
    boxes.forEach((box) => {
      const a = make('button', 'coffee'); a.type = 'button'; a.setAttribute('aria-haspopup', 'dialog');
      const label = box.dataset.support || 'Support the developer'; a.setAttribute('aria-label', label);
      a.append(cup(), make('span', '', label));
      a.addEventListener('click', () => { d = d || build(src); from = a; d.showModal(); place(d, a); });
      (box.querySelector('.support-line') || box).append(a); box.hidden = false;
    });
    window.addEventListener('resize', () => { if (d && d.open) place(d, from); });
  }

  (function find(list) {
    if (!list.length) { console.info('support.js: add img/support-qr.png to show the support button'); return; }
    const i = new Image(); i.onload = () => start(list[0]); i.onerror = () => find(list.slice(1)); i.src = list[0];
  })(['/img/support-qr.png', '/img/support-qr.jpg', '/img/support-qr.jpeg']);
})();
