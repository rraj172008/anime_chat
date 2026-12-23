/* The level map of one universe: a path with a stop for every part. */
(function () {
  'use strict';
  const { $, el, svg, stars, face, show, state, toast, fail } = window.X;
  const key = new URLSearchParams(location.search).get('u');
  const u = window.UNIVERSES.find((x) => x.key === key);
  if (!u) { location.replace('/story-mode.html'); return; }
  document.documentElement.style.setProperty('--accent', u.color);
  document.title = 'Anime Chat | ' + u.name;
  $('#u-name').textContent = u.name; $('#u-tag').textContent = u.tag;
  window.FX($('#fx'), u.fx);
  const scene = $('#scene'), track = $('#track'), brief = $('#brief'), wild = key === 'wild';
  show(scene, window.artUrl(u.map));
  let parts = [], sel = null, info = {}, writing = false;
  const LOCK = () => svg('svg', { viewBox: '0 0 24 24', 'aria-hidden': 'true' }, [svg('path', { d: 'M7 10V7a5 5 0 0 1 10 0v3h2v12H5V10zm2.5 0h5V7a2.5 2.5 0 0 0-5 0z', 'fill-rule': 'evenodd' })]);

  // heights follow the climbing line from the plan: up, up, higher, a small dip, then the summit
  const RISE = [.80, .56, .30, .47, .20, .42, .68, .40];
  function layout() {
    const n = parts.length + (wild ? 1 : 0), narrow = track.clientWidth < 760;
    const w = Math.max(track.clientWidth, narrow ? 40 + n * 178 : 120 + n * 190), h = Math.max(300, track.clientHeight);
    const pad = narrow ? 104 : Math.max(120, w * .09);
    return { w, h, pts: Array.from({ length: n }, (_, i) => ({ x: n === 1 ? w / 2 : pad + (w - pad * 2) * i / (n - 1), y: 66 + (h - 200) * RISE[i % RISE.length] + 10 })) };
  }
  const line = (p) => p.map((q, i) => { if (!i) return 'M' + q.x + ' ' + q.y; const a = p[i - 1], m = (a.x + q.x) / 2; return 'C' + m + ' ' + a.y + ' ' + m + ' ' + q.y + ' ' + q.x + ' ' + q.y; }).join(' ');

  function render() {
    const keep = track.scrollLeft; track.replaceChildren();          // empty first, so the free height is measured correctly
    const { w, h, pts } = layout();
    const inner = el('div', { class: 'track-in' }); inner.style.width = w + 'px';
    const s = svg('svg', { class: 'path', 'aria-hidden': 'true' });
    let reach = 0; while (reach < parts.length && parts[reach].stars > 0) reach++;
    if (pts.length > 1) { s.append(svg('path', { class: 'base', d: line(pts) })); if (reach > 0 && !wild) s.append(svg('path', { class: 'done', d: line(pts.slice(0, Math.min(reach + 1, parts.length))) })); }
    inner.append(s);
    parts.forEach((p, i) => {
      const cls = 'node' + (p.stars ? ' done' : '') + (!p.unlocked ? ' locked' : '') + (p.unlocked && !p.stars ? ' next' : '') + (sel === p.slug ? ' sel' : '');
      const b = el('button', { class: cls, type: 'button', 'aria-pressed': String(sel === p.slug), 'aria-label': 'Part ' + (i + 1) + ': ' + p.title + (p.unlocked ? '' : ', locked'), onclick: () => pick(p.slug) },
        [el('span', { class: 'disc' }, p.unlocked ? String(i + 1) : LOCK()), el('b', { text: key === 'aot' && p.part === 6 ? 'Bonus' : 'Part ' + (i + 1) }), p.stars ? stars(p.stars) : null, el('small', { text: p.title })]);
      b.style.left = pts[i].x + 'px'; b.style.top = pts[i].y + 'px'; inner.append(b);
    });
    if (wild) {
      const q = pts[pts.length - 1], b = el('button', { class: 'node next' + (sel === '+' ? ' sel' : ''), type: 'button', 'aria-label': 'Write a new story', onclick: () => pick('+') }, [el('span', { class: 'disc', text: '+' }), el('b', { text: 'New story' })]);
      b.style.left = q.x + 'px'; b.style.top = q.y + 'px'; inner.append(b);
    }
    track.replaceChildren(inner); track.scrollLeft = keep;
  }
  function pick(slug, quiet) {
    sel = slug; if (slug === '+') { form(); render(); return; }
    const p = parts.find((x) => x.slug === slug), open = p.unlocked;
    const label = p.status === 'COMPLETED' ? 'Play again' : p.status === 'NEW' ? 'Play' : 'Continue';
    const go = (again) => { window.SFX.play('open'); location.href = '/play.html?s=' + encodeURIComponent(p.slug) + (again ? '&again=1' : ''); };
    const cast = el('span', { class: 'cast' }, p.cast.slice(0, 5).map((c) => { const f = face(c.name, c.imageUrl); f.title = c.name; return f; }));
    brief.replaceChildren(
      el('div', { class: 'shot', bg: p.imageUrl }),
      el('div', {}, [el('h2', { text: p.title }), el('p', { text: open ? p.description : 'Finish the part before this one to open it.' }),
        el('div', { class: 'meta' }, [stars(p.stars), p.endingsFound ? p.endingsFound + ' of ' + p.endingsTotal + ' endings found' : p.endingsTotal + ' endings to find', cast])]),
      el('div', { class: 'acts' }, [el('button', { class: 'btn btn-primary', type: 'button', disabled: !open, text: open ? label : 'Locked', onclick: () => go(p.status === 'COMPLETED') }),
        open && (p.status === 'IN_PROGRESS' || p.status === 'REPLAYING') ? el('button', { class: 'btn btn-sm', type: 'button', text: 'Start over', onclick: () => go(true) }) : null,
        wild ? el('button', { class: 'btn btn-sm btn-danger', type: 'button', text: 'Delete', onclick: (e) => drop(p, e.currentTarget) }) : null]));
    render();
    if (!quiet) brief.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
  }
  async function drop(p, b) {
    if (b.dataset.sure !== '1') { b.dataset.sure = '1'; b.textContent = 'Really delete?'; setTimeout(() => { b.dataset.sure = ''; b.textContent = 'Delete'; }, 3500); return; }
    try { await window.api.del('/api/stories/' + p.slug); toast('Story deleted'); await load(); } catch (e) { fail(e); }
  }
  function form(idea) {
    if (!info.aiStories) { brief.replaceChildren(el('div', {}, [el('h2', { text: 'The storyteller is away' }), el('p', { text: 'Wild Card stories need the AI key to be set up. The other five universes are ready to play.' })])); return; }
    const input = el('input', { class: 'input', id: 'idea', maxlength: '300', placeholder: 'A cooking contest on a pirate ship in a storm', autocomplete: 'off' }); input.value = idea || '';
    const go = el('button', { class: 'btn btn-primary', type: 'submit', text: 'Write my story' });
    const f = el('form', { class: 'wild-form' }, [el('div', { class: 'field' }, [el('label', { for: 'idea', text: 'What should your story be about?' }), input]), go]);
    f.addEventListener('submit', async (e) => {
      e.preventDefault(); const v = input.value.trim(); if (writing) return; if (v.length < 3) { input.focus(); toast('Give the storyteller an idea first', true); return; }
      writing = true; go.disabled = input.disabled = true; go.textContent = 'Writing...';
      try { const s = await window.api.post('/api/stories/wildcard', { idea: v }); window.SFX.play('win'); await load(s.slug); toast('"' + s.title + '" is ready'); }
      catch (err) { if (err.status === 401) { fail(err); return; } toast(err.message, true); go.disabled = input.disabled = false; go.textContent = 'Write my story'; }
      finally { writing = false; }
    });
    const ideas = ['A ninja who is afraid of the dark', 'The last ramen shop at the edge of the world', 'Two rivals stuck in the same dream', 'A school club that hunts lost umbrellas'];
    const box = el('div', {}, [el('h2', { text: 'Wild Card' }), el('p', { text: 'Give the AI an idea and it writes a full part with choices, a challenge and three endings. Up to ' + info.maxAiStoriesPerDay + ' a day.' }), f, el('div', { class: 'chips' }, ideas.map((t) => el('button', { class: 'chip', type: 'button', text: t, onclick: () => { if (!writing) input.value = t; } })))]);
    box.style.gridColumn = '1 / -1'; brief.replaceChildren(box);
  }
  async function load(want) {
    try {
      info = await window.api.get('/api/stories');
      parts = info.stories.filter((s) => s.universe === key).sort((a, b) => a.part - b.part);
      if (!parts.length && !wild) throw new Error('This universe has no parts yet.');
      const next = parts.find((p) => p.unlocked && !p.stars) || parts[parts.length - 1];
      pick(want || (next ? next.slug : '+'), true);
      const n = track.querySelector('.sel'); if (n) track.scrollLeft = n.offsetLeft - track.clientWidth / 2;
    } catch (e) { if (e.status === 401) { fail(e); return; } track.replaceChildren(state('The path is hidden', e.message, 'Try again', () => load())); brief.replaceChildren(); }
  }
  let rt; window.addEventListener('resize', () => { clearTimeout(rt); rt = setTimeout(() => { if (parts.length || wild) render(); }, 120); });
  load();
})();
