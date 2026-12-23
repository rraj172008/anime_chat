/* Shared helpers for the game pages. Plain DOM, no framework. Text always goes through textContent. */
(function () {
  'use strict';
  const X = (window.X = {});
  X.$ = (s, r) => (r || document).querySelector(s);
  X.el = function (tag, attrs, kids) {
    const n = document.createElement(tag);
    Object.entries(attrs || {}).forEach(([k, v]) => {
      if (v == null || v === false) return;
      if (k === 'class') n.className = v;
      else if (k === 'text') n.textContent = v;
      else if (k === 'bg') n.style.backgroundImage = 'url("' + String(v).replace(/["\\\n]/g, '') + '")';
      else if (k.startsWith('on')) n.addEventListener(k.slice(2), v);
      else n.setAttribute(k, v === true ? '' : v);
    });
    [].concat(kids == null ? [] : kids).forEach((c) => { if (c != null && c !== false) n.append(c.nodeType ? c : document.createTextNode(c)); });
    return n;
  };
  const NS = 'http://www.w3.org/2000/svg';
  X.svg = function (tag, attrs, kids) {
    const n = document.createElementNS(NS, tag);
    Object.entries(attrs || {}).forEach(([k, v]) => n.setAttribute(k, v));
    (kids || []).forEach((c) => n.append(c));
    return n;
  };
  X.star = (on) => X.svg('svg', { viewBox: '0 0 24 24', class: 'star' + (on ? ' on' : ''), 'aria-hidden': 'true' }, [X.svg('path', { d: 'M12 1.5l2.9 6.9 7.4.6-5.6 4.9 1.7 7.3L12 17.3l-6.4 3.9 1.7-7.3L1.7 9l7.4-.6z' })]);
  X.stars = (n) => { const s = X.el('span', { class: 'stars', role: 'img', 'aria-label': n + ' of 3 stars' }); for (let i = 1; i <= 3; i++) s.append(X.star(i <= n)); return s; };
  X.face = function (name, url) {
    const f = X.el('span', { class: 'face', 'aria-hidden': 'true' });
    const letter = () => { f.replaceChildren((name || '?').trim().charAt(0).toUpperCase()); };
    if (url) { const i = X.el('img', { src: url, alt: '' }); i.addEventListener('error', letter); f.append(i); } else letter();
    return f;
  };
  let t;
  X.toast = function (msg, bad) {
    const b = X.$('#toast'); if (!b) return;
    b.textContent = msg; b.classList.toggle('err', Boolean(bad)); b.classList.add('show');
    clearTimeout(t); t = setTimeout(() => b.classList.remove('show'), 3800);
  };
  X.fail = function (e) {
    if (e && e.status === 401) { window.location.replace('/login.html'); return; }
    X.toast((e && e.message) || 'Something went wrong', true);
  };
  X.logout = async function () { try { await window.api.post('/api/auth/logout'); } catch (e) { /* session already gone */ } window.location.replace('/'); };
  /** Shows a picture in a box, fading from the one before. Waits until it has loaded, so there is never a blank flash. */
  X.show = function (box, url, spare) {
    if (!url || box.dataset.url === url) return;
    box.dataset.url = url;
    const img = new Image();
    img.onload = () => {
      if (box.dataset.url !== url) return;
      const old = box.querySelectorAll('.pic');
      const p = X.el('div', { class: 'pic', bg: url });
      const first = box.querySelector('canvas');
      box.insertBefore(p, first);
      requestAnimationFrame(() => requestAnimationFrame(() => { p.classList.add('on'); }));
      setTimeout(() => old.forEach((o) => o.remove()), 1300);
    };
    img.onerror = () => { if (box.dataset.url !== url) return; box.dataset.url = ''; if (spare && spare !== url) X.show(box, spare); };
    img.src = url;
  };
  X.state = (title, text, label, go) => X.el('div', { class: 'state' }, [X.el('h2', { text: title }), X.el('p', { text }), label ? X.el('button', { class: 'btn btn-primary', type: 'button', text: label, onclick: go }) : null]);
  X.calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  /** <a data-emblem> becomes the logo. */
  X.emblem = () => X.svg('svg', { viewBox: '0 0 68 76', 'aria-hidden': 'true' }, [
    X.svg('path', { d: 'M34 2 64 19v30L46 59l-4 15-9-10L4 49V19z', fill: 'none', stroke: 'currentColor', 'stroke-width': '4', 'stroke-linejoin': 'miter' }),
    X.svg('path', { d: 'M34 13 21 48h7l2-7h8l2 7h7zM34 25l2.6 10h-5.2z', fill: 'currentColor', 'fill-rule': 'evenodd' })]);
  document.querySelectorAll('[data-emblem]').forEach((a) => { a.prepend(X.emblem()); });
  document.querySelectorAll('[data-logout]').forEach((b) => b.addEventListener('click', X.logout));
})();
