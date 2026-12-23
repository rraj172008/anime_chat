/* Admin: the picture of every story scene. Upload, paint again, or go back to the built-in artwork. */
(function () {
  'use strict';
  const { $, el, toast, state } = window.X;
  const box = $('#shots'), file = $('#file'), NAMES = Object.fromEntries(window.UNIVERSES.map((u) => [u.key, u.name]));
  let page = null, filter = 'aot', target = null, timer = 0;
  const fail = (e) => { if (e.status === 401 || e.status === 403) location.replace('/admin/login.html'); else toast(e.message, true); };
  const cookie = () => { const m = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/); return m ? decodeURIComponent(m[1]) : ''; };
  const put = (v) => { const i = page.items.findIndex((x) => x.key === v.key); if (i >= 0) page.items[i] = v; draw(); };

  file.addEventListener('change', async () => {
    const f = file.files[0]; file.value = ''; if (!f || !target) return;
    if (f.size > 2 * 1024 * 1024) { toast('Pictures must be 2 MB or smaller', true); return; }
    const d = new FormData(); d.append('file', f); toast('Uploading...');
    try {
      const r = await fetch('/api/admin/story-assets/' + encodeURIComponent(target) + '/image', { method: 'POST', body: d, credentials: 'same-origin', headers: { 'X-XSRF-TOKEN': cookie() } }), j = await r.json().catch(() => ({}));
      if (!r.ok) throw new window.api.ApiError(r.status, j.error || 'Upload failed'); put(j); toast('Picture saved');
    } catch (e) { fail(e); }
  });
  async function paint(a) { try { put(await window.api.post('/api/admin/story-assets/' + a.key + '/paint')); toast('Painting. It appears here in a moment.'); later(); } catch (e) { fail(e); } }
  async function reset(a) { try { await window.api.del('/api/admin/story-assets/' + a.key); put(Object.assign({}, a, { url: null, credit: null, pending: false })); toast('Back to the built-in artwork'); } catch (e) { fail(e); } }
  function later() { clearTimeout(timer); timer = setTimeout(load, 5000); }

  function card(a) {
    return el('article', { class: 'shotcard' }, [el('div', { class: 'im', bg: a.url || a.builtInUrl }), el('div', { class: 'tx' }, [
      el('b', { text: 'Part ' + a.part + ': ' + a.storyTitle }), el('small', { text: a.prompt }), el('small', { text: a.pending ? 'Painting now...' : a.url ? (a.credit || 'Your upload') : 'Built-in artwork' }),
      el('div', { class: 'row' }, [el('button', { class: 'btn btn-primary', type: 'button', text: 'Upload', onclick: () => { target = a.key; file.click(); } }), page.autoReady ? el('button', { class: 'btn', type: 'button', disabled: a.pending, text: a.url ? 'Repaint' : 'Paint', onclick: () => paint(a) }) : null, a.url ? el('button', { class: 'btn', type: 'button', text: 'Remove', onclick: () => reset(a) }) : null])])]);
  }
  function draw() {
    $('#auto').hidden = false; $('#auto').textContent = 'Automatic pictures: ' + page.autoStatus + (page.autoReady ? ' Today: ' + page.madeToday + ' of ' + page.perDay + '.' : '');
    const keys = [...new Set(page.items.map((i) => i.universe))].sort((a, b) => window.UNIVERSES.findIndex((u) => u.key === a) - window.UNIVERSES.findIndex((u) => u.key === b));
    $('#filters').replaceChildren(...keys.map((k) => el('button', { class: 'btn btn-sm' + (k === filter ? ' btn-primary' : ''), type: 'button', 'aria-pressed': String(k === filter), text: NAMES[k] || k, onclick: () => { filter = k; draw(); } })));
    box.replaceChildren(...page.items.filter((i) => i.universe === filter).sort((a, b) => a.part - b.part).map(card));
  }
  async function load() {
    try { page = await window.api.get('/api/admin/story-assets'); draw(); if (page.items.some((i) => i.pending)) later(); }
    catch (e) { if (e.status === 401 || e.status === 403) { fail(e); return; } box.replaceChildren(state('Could not load the pictures', e.message, 'Try again', load)); }
  }
  load();
})();
