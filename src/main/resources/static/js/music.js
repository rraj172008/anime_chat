/*
 * Background song with a Play / Mute button.
 * Put the song at  src/main/resources/static/audio/wonderland.mp3
 * If the file is missing the button stays hidden and nothing breaks.
 *
 * Browsers do not allow sound before the visitor interacts with the page, so the
 * song starts on the first click, tap or key press. A choice to mute is remembered.
 */
(function () {
  'use strict';

  const SRC = '/audio/wonderland.mp3';
  const KEY = 'anime-chat:music';

  let saved = { muted: false, t: 0 };
  try { saved = Object.assign(saved, JSON.parse(localStorage.getItem(KEY) || '{}')); } catch (e) { /* storage blocked */ }

  const audio = new Audio();
  audio.loop = true;
  audio.preload = 'auto';
  audio.volume = 0.5;
  audio.src = SRC;

  // ---- button ----
  const btn = document.createElement('button');
  btn.type = 'button';
  btn.className = 'music-btn';
  btn.hidden = true;
  const bars = document.createElement('span');
  bars.className = 'music-bars';
  bars.setAttribute('aria-hidden', 'true');
  bars.append(document.createElement('i'), document.createElement('i'), document.createElement('i'));
  const label = document.createElement('span');
  label.className = 'music-label';
  btn.append(bars, label);
  document.body.appendChild(btn);

  function render() {
    const on = !audio.paused;
    btn.classList.toggle('on', on);
    label.textContent = on ? 'Mute' : 'Play music';
    btn.setAttribute('aria-pressed', String(on));
    btn.setAttribute('aria-label', on ? 'Mute the background song' : 'Play the background song');
  }

  function save() {
    try {
      localStorage.setItem(KEY, JSON.stringify({ muted: saved.muted, t: audio.currentTime || saved.t || 0 }));
    } catch (e) { /* ignore */ }
  }

  async function start() {
    try { await audio.play(); } catch (e) { /* blocked until the visitor interacts */ }
    render();
  }

  // ---- start on first interaction when autoplay is blocked ----
  const UNLOCK = ['pointerdown', 'keydown', 'touchstart'];

  function unlock(e) {
    if (btn.contains(e.target)) return;      // the button handles its own clicks
    disarm();
    if (!saved.muted) start();
  }
  function arm() { UNLOCK.forEach((ev) => window.addEventListener(ev, unlock, { passive: true })); }
  function disarm() { UNLOCK.forEach((ev) => window.removeEventListener(ev, unlock)); }

  btn.addEventListener('click', () => {
    disarm();
    if (audio.paused) { saved.muted = false; start(); }
    else { saved.muted = true; audio.pause(); render(); }
    save();
  });

  audio.addEventListener('loadedmetadata', () => {
    try {
      if (saved.t > 0 && isFinite(audio.duration) && saved.t < audio.duration) audio.currentTime = saved.t;
    } catch (e) { /* ignore */ }
    btn.hidden = false;
    render();
    if (!saved.muted) start().then(() => { if (audio.paused) arm(); });
  });
  audio.addEventListener('error', () => btn.remove());   // file missing: no button, no noise
  audio.addEventListener('play', render);
  audio.addEventListener('pause', render);

  // ---- keep position between pages, and stay quiet while the tab is hidden ----
  setInterval(() => { if (!audio.paused) save(); }, 1500);
  window.addEventListener('pagehide', save);

  let resume = false;
  document.addEventListener('visibilitychange', () => {
    if (document.hidden) {
      if (!audio.paused) { resume = true; audio.pause(); }
    } else if (resume && !saved.muted) {
      resume = false;
      start();
    }
  });
})();
