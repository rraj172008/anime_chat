/* The three quick challenges. DUEL(box, type, label) resolves true (success) or false (missed). */
(function () {
  'use strict';
  const { el, calm } = window.X;
  const RULES = { timing: 'Stop the marker inside the bright zone. Press Space or tap.', mash: 'Tap fast to fill the bar before time runs out. Space works too.', sequence: 'Repeat the arrows in order. Use the arrow keys or the buttons.' };

  window.DUEL = function (box, type, label) {
    return new Promise((resolve) => {
      let over = false, raf = 0, off = () => {};
      const wrap = el('div', { class: 'duel' }), body = el('div');
      wrap.append(el('h2', { text: label }), el('p', { text: RULES[type] }), body); box.append(wrap);
      const start = el('button', { class: 'btn btn-primary', type: 'button', text: 'Ready', onclick: () => GAMES[type]() });
      body.append(start, el('div', {}, el('button', { class: 'quit', type: 'button', text: 'Skip the challenge', onclick: () => end(false) })));
      start.focus({ preventScroll: true });

      function end(ok) {
        if (over) return; over = true; cancelAnimationFrame(raf); off();
        window.SFX.play(ok ? 'hit' : 'miss');
        wrap.replaceChildren(el('div', { class: 'verdict' + (ok ? ' good' : ''), role: 'status', text: ok ? 'Success!' : 'Missed!' }));
        setTimeout(() => resolve(ok), 850);
      }
      function keys(fn) { const h = (e) => fn(e); window.addEventListener('keydown', h); off = () => window.removeEventListener('keydown', h); }

      const GAMES = {
        timing() {
          const zone = el('div', { class: 'zone' }), mark = el('div', { class: 'mark' }), lane = el('div', { class: 'lane' }, [zone, mark]);
          const zw = calm ? 30 : 22, z = 18 + Math.random() * (64 - zw); zone.style.left = z + '%'; zone.style.width = zw + '%';
          let p = 0; const t0 = performance.now(), speed = calm ? 2600 : 1500;
          const stop = () => end(p >= z - .8 && p <= z + zw + .8);
          body.replaceChildren(lane, el('button', { class: 'btn btn-primary', type: 'button', text: 'Now!', onpointerdown: (e) => { e.preventDefault(); stop(); }, onclick: stop }));
          keys((e) => { if ((e.code === 'Space' || e.key === 'Enter') && !e.repeat) { e.preventDefault(); stop(); } });
          (function run(now) { const c = ((now - t0) % speed + speed) % speed / speed; p = (c < .5 ? c * 2 : 2 - c * 2) * 100; mark.style.left = p + '%'; if (now - t0 > 12000) { end(false); return; } raf = requestAnimationFrame(run); })(performance.now());
        },
        mash() {
          const fill = el('div', { class: 'fill' }), clock = el('i'); let v = 0, last = performance.now(); const t0 = last, T = calm ? 9000 : 6000;
          const hit = () => { if (over) return; v += 6.4; window.SFX.play('beat'); fill.style.width = Math.min(100, v) + '%'; if (v >= 100) end(true); };
          body.replaceChildren(el('div', { class: 'clock' }, clock), el('div', { class: 'lane' }, fill), el('button', { class: 'btn btn-primary btn-block', type: 'button', text: 'Tap! Tap! Tap!', onpointerdown: (e) => { e.preventDefault(); hit(); } }));
          keys((e) => { if ((e.code === 'Space' || e.key === 'Enter') && !e.repeat) { e.preventDefault(); hit(); } else if (e.code === 'Space') e.preventDefault(); });
          (function run(now) { v = Math.max(0, v - Math.max(0, now - last) * .0085); last = now; fill.style.width = Math.min(100, v) + '%'; const left = 1 - (now - t0) / T; clock.style.width = Math.max(0, left * 100) + '%'; if (left <= 0) { end(false); return; } raf = requestAnimationFrame(run); })(performance.now());
        },
        sequence() {
          const D = { up: '\u2191', down: '\u2193', left: '\u2190', right: '\u2192' }, names = Object.keys(D), seq = Array.from({ length: 5 }, () => names[Math.random() * 4 | 0]);
          const row = seq.map((d) => el('span', { class: 'key', text: D[d], 'aria-label': d })), clock = el('i'); let at = 0; const t0 = performance.now(), T = calm ? 15000 : 8500; row[0].classList.add('now');
          const press = (d) => { if (over) return; if (d !== seq[at]) { end(false); return; } window.SFX.play('beat'); row[at].className = 'key ok'; at++; if (at === seq.length) end(true); else row[at].classList.add('now'); };
          body.replaceChildren(el('div', { class: 'clock' }, clock), el('div', { class: 'keys' }, row), el('div', { class: 'pad' }, names.map((d) => el('button', { type: 'button', 'data-k': d, 'aria-label': d, text: D[d], onpointerdown: (e) => { e.preventDefault(); press(d); } }))));
          keys((e) => { const d = { ArrowUp: 'up', ArrowDown: 'down', ArrowLeft: 'left', ArrowRight: 'right' }[e.key]; if (d) { e.preventDefault(); if (!e.repeat) press(d); } });
          (function run(now) { const left = 1 - (now - t0) / T; clock.style.width = Math.max(0, left * 100) + '%'; if (left <= 0) { end(false); return; } raf = requestAnimationFrame(run); })(performance.now());
        },
      };
    });
  };
})();
