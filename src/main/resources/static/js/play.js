/* The play screen: picture on one side, story on the other. The server owns the rules; this only draws and sends choices. */
(function () {
  'use strict';
  const { $, el, svg, star, face, show, toast, fail, state, calm } = window.X;
  const q = new URLSearchParams(location.search), slug = q.get('s') || '', url = '/api/stories/' + encodeURIComponent(slug);
  const tale = $('#tale'), pane = $('#pane'), painting = $('#painting'), meter = $('#meter');
  let st = null, busy = false, typing = null, u = null, fx = null, poll = 0, tries = 0;
  if (!slug) { location.replace('/story-mode.html'); return; }

  // ---- sound switch
  const snd = $('#snd');
  function sound() { snd.setAttribute('aria-pressed', String(window.SFX.on)); snd.replaceChildren(svg('svg', { viewBox: '0 0 24 24', 'aria-hidden': 'true' }, [svg('path', { d: window.SFX.on ? 'M4 10v4h4l5 4V6L8 10zM16.5 9a4.5 4.5 0 0 1 0 6M19 6.5a8 8 0 0 1 0 11' : 'M4 10v4h4l5 4V6L8 10zM17 9.5l5 5M22 9.5l-5 5' })])); }
  snd.addEventListener('click', () => { window.SFX.toggle(); sound(); }); sound();

  // ---- pictures: show the best one we have now, and swap in a freshly painted one when it arrives
  function picture(sc) {
    show(pane, sc.imageUrl || sc.builtInUrl, sc.builtInUrl);
    painting.hidden = !sc.imagePending;
    if (sc.imagePending && !poll && tries < 30) poll = setTimeout(look, 3500);
  }
  async function look() {
    poll = 0; tries++;
    try {
      const m = (await window.api.get(url + '/images')).images;
      if (st && st.scene.imageKey && m[st.scene.imageKey]) { st.scene.imageUrl = m[st.scene.imageKey].url; st.scene.imagePending = m[st.scene.imageKey].pending; picture(st.scene); }
      Object.values(m).forEach((v) => { new Image().src = v.url; });
      if (Object.values(m).some((v) => v.pending) && !poll && tries < 30) poll = setTimeout(look, 3500);
    } catch (e) { painting.hidden = true; }
  }

  // ---- text that writes itself; a tap or Space shows the rest
  function write(node, text, done) {
    const a = el('span'), b = el('span', { class: 'rest', 'aria-hidden': 'true' }); node.append(a, b);
    const finish = () => { if (!typing) return; clearInterval(typing.t); typing = null; node.textContent = text; done(); };
    if (calm) { typing = { t: 0 }; finish(); return; }
    let i = 0; b.textContent = text;
    typing = { finish, t: setInterval(() => { i += 2; a.textContent = text.slice(0, i); b.textContent = text.slice(i); if (i >= text.length) finish(); }, 22) };
  }

  async function send(path, body) {
    if (busy) return; busy = true;
    tale.querySelectorAll('button').forEach((b) => { b.disabled = true; });
    try { st = await window.api.post(url + path, body); busy = false; draw(); }
    catch (e) {
      busy = false;
      if (e.status === 401) { fail(e); return; }
      toast(e.message, true);
      if (e.status === 409) { try { st = await window.api.get(url + '/state'); draw(); return; } catch (x) { /* keep the current screen */ } }
      tale.querySelectorAll('button').forEach((b) => { b.disabled = false; });
      if (st && st.scene.action) draw();
    }
  }
  const next = () => { window.SFX.play('next'); send('/advance', { scene: st.scene.key }); };
  const choose = (i) => { window.SFX.play('pick'); send('/choose', { scene: st.scene.key, choice: i }); };

  function draw() {
    if (typing) { clearInterval(typing.t); typing = null; }
    const sc = st.scene;
    if (!u) {
      u = window.UNIVERSES.find((x) => x.key === st.universe) || window.UNIVERSES[0];
      document.documentElement.style.setProperty('--accent', u.color); fx = window.FX($('#fx'), u.fx);
      $('#back').href = '/map.html?u=' + u.key;
    }
    document.title = 'Anime Chat | ' + st.title;
    $('#h-title').textContent = st.title;
    $('#h-sub').textContent = u.name + (st.episodes > 1 ? ', chapter ' + st.episode + ' of ' + st.episodes : ', part ' + st.part);
    meter.firstElementChild.style.width = st.percent + '%'; meter.setAttribute('aria-valuenow', String(st.percent));
    picture(sc);
    tale.replaceChildren(); tale.parentElement.scrollTop = 0;
    if (st.notice) toast(st.notice);
    ({ NARRATION: say, DIALOGUE: say, END_EPISODE: say, CHOICE: sc.action ? duel : ask, AI_TALK: talk, END_STORY: finale }[sc.kind] || say)(sc);
  }

  function who(sc) { return sc.speaker ? el('div', { class: 'who' }, [face(sc.speaker, sc.portraitUrl), el('b', { text: sc.speaker })]) : null; }

  function say(sc) {
    const p = el('p', { class: 'said' + (sc.speaker ? ' line' : '') }), b = el('button', { class: 'btn btn-primary', type: 'button', text: 'Continue', 'data-next': true, onclick: () => (typing ? typing.finish() : next()) });
    const w = who(sc); if (w) tale.append(w);
    tale.append(p, el('div', { class: 'go' }, [el('small', { class: 'keys-only', text: 'Press Space' }), b]));
    b.focus({ preventScroll: true }); write(p, sc.text || '', () => {});
  }
  function ask(sc) {
    tale.append(el('p', { class: 'said ask', text: sc.text }), el('div', { class: 'picks' }, sc.choices.map((c, i) => el('button', { class: 'pick', type: 'button', onclick: () => choose(c.index) }, [el('span', { class: 'gem', text: String(i + 1) }), c.label]))));
  }
  function duel(sc) {
    window.DUEL(tale, sc.action.type, sc.action.label).then((ok) => { if (ok && !calm) { pane.classList.remove('shake'); void pane.offsetWidth; pane.classList.add('shake'); } send('/choose', { scene: sc.key, choice: ok ? 0 : 1 }); });
  }
  function talk(sc) {
    const log = el('div', { class: 'talk', 'aria-live': 'polite' }, st.aiLines.map((l) => el('p', { class: l.role === 'USER' ? 'me' : '', text: l.text })));
    const input = el('input', { class: 'input', maxlength: '400', placeholder: 'Say something to ' + sc.speaker, 'aria-label': 'Your words', autocomplete: 'off' }), go = el('button', { class: 'btn', type: 'submit', text: 'Say it' });
    const f = el('form', { class: 'talk-form' }, [input, go]);
    f.addEventListener('submit', (e) => {
      e.preventDefault(); const t = input.value.trim(); if (!t || busy) return;
      log.append(el('p', { class: 'me', text: t }), el('p', { text: '...' })); input.value = ''; input.disabled = true;
      send('/talk', { scene: sc.key, text: t }).then(() => { if (st.scene.key === sc.key && input.isConnected) { log.lastChild.remove(); log.lastChild.remove(); input.disabled = false; input.value = t; } });
    });
    tale.append(who(sc), el('p', { class: 'said line', text: sc.text }), log, st.aiTurnsLeft > 0 ? f : '', el('div', { class: 'go' }, [el('small', { text: st.aiTurnsLeft > 0 ? 'You can answer ' + (st.aiTurnsLeft === 1 ? 'once more' : st.aiTurnsLeft + ' times') + ', or move on.' : '' }), el('button', { class: 'btn btn-primary', type: 'button', text: 'Continue', onclick: next })]));
    if (st.aiTurnsLeft > 0 && window.matchMedia('(pointer: fine)').matches) input.focus({ preventScroll: true });
  }
  function finale(sc) {
    const r = st.recap, big = el('div', { class: 'big', role: 'img', 'aria-label': r.stars + ' of 3 stars' }, [1, 2, 3].map((i) => star(i <= r.stars)));
    for (let i = 0; i < r.stars; i++) setTimeout(() => window.SFX.play('star', i), calm ? 0 : 200 + i * 350);
    if (r.gained) setTimeout(() => window.SFX.play('win'), 1300);
    const s = r.score, bar = el('div', { class: 'meter' }, el('i')), pct = s.nextAt == null ? 100 : 100 * (s.points - s.rankAt) / (s.nextAt - s.rankAt);
    setTimeout(() => { bar.firstChild.style.width = Math.max(3, pct) + '%'; }, 300);
    const gain = el('b', { text: '0' }), restart = () => send('/start', { restart: true });
    const nextBtn = r.nextSlug ? el('a', { class: 'btn btn-primary', href: '/play.html?s=' + encodeURIComponent(r.nextSlug), text: 'Next part' }) : el('a', { class: 'btn btn-primary', href: '/map.html?u=' + u.key, text: 'Back to the map' });
    tale.append(el('div', { class: 'finale' }, [big, el('h2', { text: r.endingTitle }), el('p', { class: 'said', text: sc.text }),
      r.gained ? el('div', { class: 'gain' }, [gain, el('span', { text: 'points earned' })]) : el('p', { class: 'hint', text: 'You have already seen this ending, so there are no new points.' }),
      el('div', { class: 'rankbar' }, [bar, el('small', { text: s.rank + ', ' + s.points + ' points' + (s.nextRank ? '. ' + (s.nextAt - s.points) + ' to ' + s.nextRank : '. The highest rank') })]),
      el('p', { class: 'hint', text: r.endingsFound < r.endingsTotal ? r.endingsFound + ' of ' + r.endingsTotal + ' endings found. ' + (r.bestStars < 3 ? 'Another path leads to three stars.' : 'More are hidden here.') : 'You have found every ending of this part.' }),
      el('div', { class: 'row' }, [nextBtn, el('button', { class: 'btn', type: 'button', text: 'Play again', onclick: restart }), r.nextSlug ? el('a', { class: 'btn', href: '/map.html?u=' + u.key, text: 'Map' }) : null])]));
    if (r.gained) { if (calm) gain.textContent = '+' + r.gained; else { const t0 = performance.now(); (function up(n) { const k = Math.min(1, Math.max(0, (n - t0 - 700) / 900)); gain.textContent = '+' + Math.round(r.gained * k); if (k < 1) requestAnimationFrame(up); })(t0); } }
  }

  $('#restart').addEventListener('click', () => {
    const b = $('#restart'); if (b.dataset.sure !== '1') { b.dataset.sure = '1'; toast('Press again to start this part from the beginning'); setTimeout(() => { b.dataset.sure = ''; }, 3500); return; }
    b.dataset.sure = ''; busy = false; send('/start', { restart: true });
  });
  pane.addEventListener('click', () => { if (typing) typing.finish(); });
  window.addEventListener('keydown', (e) => {
    if (!st || busy || e.repeat || e.ctrlKey || e.metaKey || e.altKey || /INPUT|TEXTAREA/.test(e.target.tagName)) return;
    const k = st.scene.kind;
    if (k === 'CHOICE' && !st.scene.action && /^[1-4]$/.test(e.key) && st.scene.choices[e.key - 1]) choose(st.scene.choices[e.key - 1].index);
    else if (e.code === 'Space' && /NARRATION|DIALOGUE|END_EPISODE/.test(k)) { e.preventDefault(); if (typing) typing.finish(); else next(); }
  });

  async function begin() {
    tale.replaceChildren(el('p', { class: 'hint', text: 'Opening the story...' }));
    try {
      const again = q.has('again');
      st = await window.api.post(url + '/start', { restart: again });
      if (again) history.replaceState(null, '', '/play.html?s=' + encodeURIComponent(slug));   // a reload must not restart the story
      draw(); look();
    } catch (e) {
      if (e.status === 401) { fail(e); return; }
      tale.replaceChildren(state(e.status === 403 ? 'Locked' : 'This page is torn', e.message, 'Choose a universe', () => { location.href = '/story-mode.html'; }));
    }
  }
  begin();
})();
