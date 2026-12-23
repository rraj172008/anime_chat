/* Small game sounds made in the browser (no audio files). SFX.play('star'). Remembered on/off switch. */
(function () {
  'use strict';
  let on = true, ctx;
  try { on = localStorage.getItem('anime-chat:sfx') !== 'off'; } catch (e) { /* storage blocked */ }
  function tone(f, t, d, type, v, to) {
    const o = ctx.createOscillator(), g = ctx.createGain(), s = ctx.currentTime + t;
    o.type = type || 'triangle'; o.frequency.setValueAtTime(f, s); if (to) o.frequency.exponentialRampToValueAtTime(to, s + d);
    g.gain.setValueAtTime(0.0001, s); g.gain.exponentialRampToValueAtTime(v || .12, s + .012); g.gain.exponentialRampToValueAtTime(.0001, s + d);
    o.connect(g).connect(ctx.destination); o.start(s); o.stop(s + d + .03);
  }
  function noise(t, d, v, f) {
    const n = ctx.sampleRate * d | 0, b = ctx.createBuffer(1, n, ctx.sampleRate), a = b.getChannelData(0); for (let i = 0; i < n; i++) a[i] = (Math.random() * 2 - 1) * (1 - i / n);
    const s = ctx.createBufferSource(), g = ctx.createGain(), q = ctx.createBiquadFilter(); q.type = 'bandpass'; q.frequency.value = f || 900; s.buffer = b; g.gain.value = v; s.connect(q).connect(g).connect(ctx.destination); s.start(ctx.currentTime + t);
  }
  const S = {
    tap: () => tone(520, 0, .07, 'triangle', .07), next: () => { tone(392, 0, .09, 'triangle', .06); tone(588, .05, .1, 'triangle', .05); },
    pick: () => { tone(330, 0, .1, 'square', .035); tone(495, .07, .16, 'triangle', .09); }, beat: () => tone(170, 0, .06, 'square', .05),
    hit: () => { noise(0, .22, .5, 1400); tone(190, 0, .28, 'sawtooth', .1, 60); tone(880, .06, .25, 'triangle', .1); }, miss: () => { noise(0, .2, .22, 320); tone(220, 0, .34, 'sawtooth', .07, 90); },
    star: (i) => { const f = [659, 784, 1047][i || 0]; tone(f, 0, .32, 'triangle', .13); tone(f * 2, .02, .4, 'sine', .05); },
    win: () => [523, 659, 784, 1047].forEach((f, i) => tone(f, i * .1, .42, 'triangle', .1)), open: () => { noise(0, .5, .16, 600); tone(130, 0, .5, 'sine', .12, 260); },
  };
  window.SFX = {
    get on() { return on; },
    toggle() { on = !on; try { localStorage.setItem('anime-chat:sfx', on ? 'on' : 'off'); } catch (e) { /* ignore */ } if (on) this.play('tap'); return on; },
    play(n, a) { if (!on) return; try { ctx = ctx || new (window.AudioContext || window.webkitAudioContext)(); if (ctx.state === 'suspended') ctx.resume(); S[n](a); } catch (e) { /* no audio here */ } },
  };
  document.addEventListener('click', (e) => { if (e.target.closest('.btn, .boxed, .navlink, .node, .chip, .icon')) window.SFX.play('tap'); });
})();
