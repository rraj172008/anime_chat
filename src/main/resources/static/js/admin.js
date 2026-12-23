(function () {
  'use strict';

  const $ = (s) => document.querySelector(s);
  function el(tag, cls, text) {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text !== undefined) e.textContent = text;
    return e;
  }

  const FIELDS = [
    { k: 'name', label: 'Name', max: 100 },
    { k: 'animeTitle', label: 'Anime / show title', max: 150 },
    { k: 'shortDescription', label: 'Short description (shown on the card)', max: 300, rows: 2 },
    { k: 'personalityTraits', label: 'Personality traits', max: 3000, rows: 3 },
    { k: 'background', label: 'Background and history', max: 6000, rows: 5 },
    { k: 'speakingStyle', label: 'Speaking style', max: 3000, rows: 3 },
    { k: 'behaviourInstructions', label: 'Behaviour instructions', max: 4000, rows: 4 },
    { k: 'exampleDialogue', label: 'Example dialogue', max: 6000, rows: 5 },
    { k: 'systemPrompt', label: 'AI system prompt', max: 8000, rows: 7,
      hint: 'The core instruction sent to the AI. Never shown to normal users.' },
  ];

  let characters = [];
  let current = null;     // character being edited, or null for a new one
  let pendingDelete = null;
  let toastTimer;

  // ---------- helpers ----------
  function toast(msg, isErr) {
    const t = $('#toast');
    t.textContent = msg;
    t.classList.toggle('err', Boolean(isErr));
    t.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => t.classList.remove('show'), 3200);
  }

  function fail(err) {
    if (err.status === 401 || err.status === 403) {
      window.location.replace('/admin/login.html');
      return;
    }
    toast(err.message, true);
  }

  function csrf() {
    const m = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
    return m ? decodeURIComponent(m[1]) : '';
  }

  function show(view) {
    ['stats', 'list', 'edit'].forEach((v) => $('#view-' + v).classList.toggle('hidden', v !== view));
    document.querySelectorAll('.adm-tab').forEach((b) =>
      b.classList.toggle('active', b.dataset.view === (view === 'edit' ? 'list' : view)));
  }

  function avatar(c) {
    const a = el('div', 'avatar');
    if (c.imageUrl) {
      const img = el('img');
      img.src = c.imageUrl;
      img.alt = '';
      a.appendChild(img);
    } else {
      a.textContent = c.name.charAt(0).toUpperCase();
    }
    return a;
  }

  // ---------- stats ----------
  async function loadStats() {
    try {
      const s = await api.get('/api/admin/stats');
      const grid = $('#stat-grid');
      grid.replaceChildren();
      [['Users', s.users], ['New users (7 days)', s.newUsers7d], ['Characters', s.characters],
       ['Conversations', s.conversations], ['Messages', s.messages], ['Memories stored', s.memories]]
        .forEach(([label, n]) => {
          const d = el('div', 'stat');
          d.append(el('b', null, String(n)), el('span', null, label));
          grid.appendChild(d);
        });
      const list = $('#top-list');
      list.replaceChildren();
      if (!s.topCharacters.length) list.appendChild(el('div', 'hint', 'No characters yet.'));
      s.topCharacters.forEach((t) => {
        const r = el('div', 'top-row');
        r.append(el('span', null, t.name), el('b', null, t.conversations + ' chats'));
        list.appendChild(r);
      });
    } catch (e) { fail(e); }
  }

  // ---------- list ----------
  async function loadList() {
    try {
      characters = await api.get('/api/admin/characters');
      const box = $('#char-list');
      box.replaceChildren();
      if (!characters.length) {
        box.appendChild(el('div', 'empty', 'No characters yet. Create the first one.'));
        return;
      }
      characters.forEach((c) => {
        const row = el('div', 'char-row');
        const info = el('div', 'char-info');
        info.append(el('strong', null, c.name), el('small', null, c.animeTitle));
        const edit = el('button', 'btn btn-sm', 'Edit');
        edit.type = 'button';
        edit.addEventListener('click', () => openForm(c));
        const del = el('button', 'btn btn-sm btn-danger', 'Delete');
        del.type = 'button';
        del.addEventListener('click', () => askDelete(c));
        row.append(avatar(c), info, el('span', c.active ? 'badge' : 'badge off', c.active ? 'Visible' : 'Hidden'), edit, del);
        box.appendChild(row);
      });
    } catch (e) { fail(e); }
  }

  // ---------- form ----------
  function buildFields() {
    const wrap = $('#fields');
    FIELDS.forEach((f) => {
      const g = el('div', 'field');
      const label = el('label', null, f.label);
      label.htmlFor = 'f-' + f.k;
      const input = f.rows ? el('textarea', 'input') : el('input', 'input');
      input.id = 'f-' + f.k;
      input.name = f.k;
      input.maxLength = f.max;
      if (f.rows) input.rows = f.rows; else input.type = 'text';
      input.addEventListener('input', () => setError(f.k, ''));
      const err = el('div', 'field-error');
      err.dataset.errorFor = f.k;
      g.append(label, input);
      if (f.hint) g.appendChild(el('div', 'hint', f.hint));
      g.appendChild(err);
      wrap.appendChild(g);
    });
    buildVoiceFields(wrap);
  }

  // ---------- voice (optional) ----------
  let voiceCtx = null;
  let voiceSrc = null;
  let voicesReady = Promise.resolve();

  function buildVoiceFields(wrap) {
    const g = el('div', 'field');
    g.appendChild(el('label', null, 'Voice (optional)'));
    const sel = el('select', 'input');
    sel.id = 'f-voiceName';
    sel.appendChild(new Option('No voice (text only)', ''));
    g.appendChild(sel);
    g.appendChild(el('div', 'hint', 'Built-in voices. Leave on "No voice" to keep this character text only.'));

    const gc = el('div', 'field');
    gc.appendChild(el('label', null, 'Custom voice ID (optional)'));
    const custom = el('input', 'input');
    custom.id = 'f-voiceCustom';
    custom.type = 'text';
    custom.maxLength = 120;
    custom.placeholder = 'e.g. voice_abc123 (from Google AI Studio)';
    gc.appendChild(custom);
    gc.appendChild(el('div', 'hint', 'A designed or library voice. If filled in, it is used instead of the dropdown.'));

    const g2 = el('div', 'field');
    g2.appendChild(el('label', null, 'Voice style (optional)'));
    const style = el('input', 'input');
    style.id = 'f-voiceStyle';
    style.type = 'text';
    style.maxLength = 200;
    style.placeholder = 'e.g. calm, low, serious, few words';
    g2.appendChild(style);

    const row = el('div', 'field');
    const prev = el('button', 'btn btn-sm', 'Preview voice');
    prev.type = 'button';
    prev.id = 'voice-preview';
    prev.addEventListener('click', previewVoice);
    row.appendChild(prev);

    wrap.append(g, gc, g2, row);

    voicesReady = api.get('/api/voice/voices').then((list) => {
      list.forEach((v) => sel.appendChild(new Option(v.name + ' - ' + v.tone, v.name)));
    }).catch(() => { /* the form still works without the list */ });
  }

  /** Shows a saved voice: a built-in name goes in the dropdown, anything else in the custom ID box. */
  function showVoice(name) {
    const sel = $('#f-voiceName');
    const known = name && Array.from(sel.options).some((o) => o.value === name);
    sel.value = known ? name : '';
    $('#f-voiceCustom').value = name && !known ? name : '';
  }

  function chosenVoice() {
    return $('#f-voiceCustom').value.trim() || $('#f-voiceName').value;
  }

  async function previewVoice() {
    const voice = chosenVoice();
    if (!voice) { toast('Choose a voice first', true); return; }
    const btn = $('#voice-preview');
    btn.disabled = true;
    try {
      const q = 'voice=' + encodeURIComponent(voice) + '&style=' + encodeURIComponent($('#f-voiceStyle').value.trim());
      const res = await fetch('/api/admin/voice/preview?' + q, { credentials: 'same-origin' });
      if (!res.ok) {
        const j = await res.json().catch(() => null);
        throw new api.ApiError(res.status, (j && j.error) || 'Could not create the preview');
      }
      const data = await res.arrayBuffer();
      const AC = window.AudioContext || window.webkitAudioContext;
      voiceCtx = voiceCtx || new AC();
      if (voiceCtx.state === 'suspended') await voiceCtx.resume();
      const buf = await new Promise((ok, bad) => voiceCtx.decodeAudioData(data, ok, bad));
      if (voiceSrc) { try { voiceSrc.stop(); } catch (_) { /* done */ } }
      voiceSrc = voiceCtx.createBufferSource();
      voiceSrc.buffer = buf;
      voiceSrc.connect(voiceCtx.destination);
      voiceSrc.start();
    } catch (e) { fail(e); }
    finally { btn.disabled = false; }
  }

  function setError(k, msg) {
    const slot = document.querySelector('[data-error-for="' + k + '"]');
    const input = $('#f-' + k);
    if (slot) slot.textContent = msg || '';
    if (input) input.classList.toggle('invalid', Boolean(msg));
  }

  function openForm(c) {
    current = c || null;
    $('#edit-title').textContent = c ? 'Edit ' + c.name : 'New character';
    $('#form-error').classList.add('hidden');
    FIELDS.forEach((f) => { setError(f.k, ''); $('#f-' + f.k).value = c ? c[f.k] : ''; });
    $('#f-active').checked = c ? c.active : true;
    voicesReady.then(() => showVoice(c && c.voiceName ? c.voiceName : ''));
    $('#f-voiceStyle').value = c && c.voiceStyle ? c.voiceStyle : '';
    renderImage();
    show('edit');
    window.scrollTo(0, 0);
  }

  function renderImage() {
    const box = $('#img-preview');
    box.replaceChildren();
    const saved = Boolean(current);
    $('#img-pick').disabled = !saved;
    $('#img-remove').disabled = !saved || !current.imageUrl;
    if (!saved) { box.textContent = 'Save the character first, then upload an image.'; return; }
    if (current.imageUrl) {
      const img = el('img');
      img.src = current.imageUrl;   // every upload gets a new unique URL, so no cache busting is needed
      img.alt = 'Profile image preview';
      box.appendChild(img);
    } else {
      box.textContent = 'No image yet';
    }
  }

  $('#char-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    $('#form-error').classList.add('hidden');
    const body = { active: $('#f-active').checked, voiceName: chosenVoice(), voiceStyle: $('#f-voiceStyle').value.trim() };
    let ok = true;
    FIELDS.forEach((f) => {
      const v = $('#f-' + f.k).value.trim();
      body[f.k] = v;
      if (!v) { setError(f.k, f.label.split(' (')[0] + ' is required'); ok = false; }
    });
    if (!ok) return;

    const btn = $('#save-btn');
    btn.disabled = true;
    try {
      const wasNew = !current;
      const saved = current
        ? await api.put('/api/admin/characters/' + current.id, body)
        : await api.post('/api/admin/characters', body);
      current = saved;
      $('#edit-title').textContent = 'Edit ' + saved.name;
      renderImage();
      toast(wasNew ? 'Character created. You can now upload an image.' : 'Changes saved');
    } catch (err) {
      if (err.fields && Object.keys(err.fields).length) {
        Object.entries(err.fields).forEach(([k, m]) => setError(k, m));
        $('#form-error').textContent = err.message;
        $('#form-error').classList.remove('hidden');
      } else { fail(err); }
    } finally {
      btn.disabled = false;
    }
  });

  // ---------- image ----------
  $('#img-pick').addEventListener('click', () => $('#img-file').click());

  $('#img-file').addEventListener('change', async (e) => {
    const file = e.target.files[0];
    e.target.value = '';
    if (!file || !current) return;
    if (file.size > 2 * 1024 * 1024) { toast('Image must be 2 MB or smaller', true); return; }
    const fd = new FormData();
    fd.append('file', file);
    try {
      const res = await fetch('/api/admin/characters/' + current.id + '/image', {
        method: 'POST', credentials: 'same-origin', headers: { 'X-XSRF-TOKEN': csrf() }, body: fd,
      });
      const data = await res.json().catch(() => null);
      if (!res.ok) throw new api.ApiError(res.status, (data && data.error) || 'Upload failed');
      current = data;
      renderImage();
      toast('Image updated');
    } catch (err) { fail(err); }
  });

  $('#img-remove').addEventListener('click', async () => {
    if (!current) return;
    try {
      current = await api.del('/api/admin/characters/' + current.id + '/image');
      renderImage();
      toast('Image removed');
    } catch (err) { fail(err); }
  });

  // ---------- delete ----------
  function askDelete(c) {
    pendingDelete = c;
    $('#dlg-text').textContent = 'This permanently deletes ' + c.name +
      ' together with every user\'s conversations and memories with this character. This cannot be undone.' +
      ' To hide the character without deleting anything, uncheck "Visible in the public gallery" instead.';
    $('#dlg').showModal();
  }
  $('#dlg-cancel').addEventListener('click', () => $('#dlg').close());
  $('#dlg-ok').addEventListener('click', async () => {
    const c = pendingDelete;
    $('#dlg').close();
    if (!c) return;
    try {
      await api.del('/api/admin/characters/' + c.id);
      toast(c.name + ' deleted');
      loadList();
    } catch (err) { fail(err); }
  });

  // ---------- navigation ----------
  document.querySelectorAll('.adm-tab').forEach((b) => b.addEventListener('click', () => {
    show(b.dataset.view);
    if (b.dataset.view === 'stats') loadStats(); else loadList();
  }));
  $('#new-char').addEventListener('click', () => openForm(null));
  $('#back').addEventListener('click', () => { show('list'); loadList(); });
  $('#logout').addEventListener('click', async () => {
    try { await api.post('/api/auth/logout'); } finally { window.location.replace('/admin/login.html'); }
  });

  // ---------- start ----------
  buildFields();
  api.get('/api/auth/me')
    .then((me) => {
      if (me.role !== 'ADMIN') { window.location.replace('/admin/login.html'); return; }
      loadStats();
    })
    .catch(() => window.location.replace('/admin/login.html'));

  // Link to the story pictures page, next to the tabs.
  const lastTab = [...document.querySelectorAll('.adm-tab')].pop();
  if (lastTab) {
    const go = el('a', 'adm-tab', 'Story pictures');
    go.href = '/admin/stories.html';
    go.style.textDecoration = 'none';
    lastTab.after(go);
  }
})();
