/* Voice for the chat page: speak your message with the mic, and hear the character's reply. */
(function () {
  'use strict';

  const App = window.App;
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const KEY = 'anime-chat:voice-replies-v2';
  const MAX_CACHE = 20;

  let ctx = null;            // one AudioContext, unlocked by the first tap or key press
  let source = null;         // the clip that is playing now
  let playing = null;        // { id, btn }
  let playToken = 0;         // changes on every stop/start so stale async work is ignored
  const buffers = new Map(); // message id -> decoded audio

  let repliesOn = readPref();
  let available = false;     // does the open character have a voice?
  let ui = null;
  let rec = null;
  let listening = false;
  let heard = false;
  let cancelled = false;
  let placeholder = '';

  // ---------------------------------------------------------------- small helpers

  function readPref() {
    try { return localStorage.getItem(KEY) !== 'off'; } catch (_) { return true; }
  }
  function writePref() {
    try { localStorage.setItem(KEY, repliesOn ? 'on' : 'off'); } catch (_) { /* private mode */ }
  }

  const SVG = 'http://www.w3.org/2000/svg';
  const ICONS = {
    mic: ['M12 14a3 3 0 0 0 3-3V6a3 3 0 0 0-6 0v5a3 3 0 0 0 3 3z', 'M17 11a5 5 0 0 1-10 0', 'M12 16v4', 'M9 20h6'],
    speaker: ['M4 10v4h4l5 4V6L8 10H4z', 'M16.5 9a4.5 4.5 0 0 1 0 6', 'M19 6.5a8 8 0 0 1 0 11'],
    mute: ['M4 10v4h4l5 4V6L8 10H4z', 'M17 9l5 6', 'M22 9l-5 6'],
    stop: ['M7 7h10v10H7z'],
  };
  function icon(name) {
    const svg = document.createElementNS(SVG, 'svg');
    svg.setAttribute('viewBox', '0 0 24 24');
    svg.setAttribute('width', '18');
    svg.setAttribute('height', '18');
    svg.setAttribute('fill', 'none');
    svg.setAttribute('stroke', 'currentColor');
    svg.setAttribute('stroke-width', '2');
    svg.setAttribute('stroke-linecap', 'round');
    svg.setAttribute('stroke-linejoin', 'round');
    svg.setAttribute('aria-hidden', 'true');
    ICONS[name].forEach((d) => {
      const p = document.createElementNS(SVG, 'path');
      p.setAttribute('d', d);
      svg.appendChild(p);
    });
    return svg;
  }
  function setIcon(btn, name) { btn.replaceChildren(icon(name)); }

  function toast(msg, isErr) { if (App && App.toast) App.toast(msg, isErr); }

  // ---------------------------------------------------------------- audio playback

  function ensureCtx() {
    const AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return null;
    if (!ctx) ctx = new AC();
    if (ctx.state === 'suspended') ctx.resume().catch(() => {});
    return ctx;
  }

  // Browsers only allow sound after a tap or key press, so unlock the audio engine on the first one.
  function unlock() {
    const c = ensureCtx();
    if (!c) return;
    c.resume().then(() => {
      if (c.state === 'running') {
        document.removeEventListener('pointerdown', unlock, true);
        document.removeEventListener('keydown', unlock, true);
      }
    }).catch(() => {});
  }
  document.addEventListener('pointerdown', unlock, true);
  document.addEventListener('keydown', unlock, true);

  async function load(id) {
    if (buffers.has(id)) return buffers.get(id);
    const res = await fetch('/api/voice/messages/' + encodeURIComponent(id) + '/audio', { credentials: 'same-origin' });
    if (!res.ok) {
      let msg = 'Could not play the voice';
      try { const j = await res.json(); if (j && j.error) msg = j.error; } catch (_) { /* not json */ }
      const err = new Error(msg);
      err.status = res.status;
      throw err;
    }
    const data = await res.arrayBuffer();
    const buf = await new Promise((ok, bad) => ctx.decodeAudioData(data, ok, bad));
    buffers.set(id, buf);
    if (buffers.size > MAX_CACHE) buffers.delete(buffers.keys().next().value);
    return buf;
  }

  function setSpeakState(btn, state) {
    if (!btn) return;
    btn.classList.toggle('loading', state === 'loading');
    btn.classList.toggle('playing', state === 'playing');
    setIcon(btn, state === 'playing' ? 'stop' : 'speaker');
    btn.setAttribute('aria-label', state === 'playing' ? 'Stop voice' : 'Play voice');
    btn.title = state === 'playing' ? 'Stop' : 'Play voice';
  }

  function stop() {
    playToken++;
    if (source) {
      source.onended = null;
      try { source.stop(); } catch (_) { /* already stopped */ }
      source = null;
    }
    if (playing) { setSpeakState(playing.btn, 'idle'); playing = null; }
    // a clip that was still loading
    document.querySelectorAll('.speak-btn.loading').forEach((b) => setSpeakState(b, 'idle'));
  }

  function findBtn(id) {
    return document.querySelector('.msg[data-mid="' + String(id).replace(/\D/g, '') + '"] .speak-btn');
  }

  async function play(id, btn) {
    if (playing && String(playing.id) === String(id)) { stop(); return; }
    stop();
    const my = playToken;
    setSpeakState(btn, 'loading');
    try {
      if (!ensureCtx()) throw new Error('This browser cannot play sound here');
      const buf = await load(id);
      if (my !== playToken) return;
      const src = ctx.createBufferSource();
      src.buffer = buf;
      src.connect(ctx.destination);
      src.onended = () => {
        if (source === src) { source = null; if (playing) setSpeakState(playing.btn, 'idle'); playing = null; }
      };
      source = src;
      playing = { id, btn };
      setSpeakState(btn, 'playing');
      src.start();
      if (ctx.state !== 'running') {
        setTimeout(() => {
          if (ctx && ctx.state !== 'running') {
            toast('Your browser is blocking sound. Click anywhere on the page once and it will play.', true);
          }
        }, 400);
      }
    } catch (e) {
      if (my !== playToken) return;
      setSpeakState(btn, 'idle');
      toast(e.message || 'Could not play the voice', true);
    }
  }

  function speakerButton(id) {
    const b = App.el('button', 'speak-btn');
    b.type = 'button';
    setSpeakState(b, 'idle');
    b.addEventListener('click', () => play(id, b));
    return b;
  }

  // ---------------------------------------------------------------- microphone

  function lang() {
    return navigator.language && /^[a-z]{2}(-|$)/i.test(navigator.language) ? navigator.language : 'en-US';
  }

  function setListening(on) {
    listening = on;
    if (!ui) return;
    ui.mic.classList.toggle('listening', on);
    ui.mic.setAttribute('aria-pressed', String(on));
    ui.mic.title = on ? 'Tap to send what you said' : 'Speak your message';
    ui.mic.setAttribute('aria-label', ui.mic.title);
    setIcon(ui.mic, on ? 'stop' : 'mic');
    if (on) { placeholder = ui.input.placeholder; ui.input.placeholder = 'Listening...'; }
    else if (placeholder) { ui.input.placeholder = placeholder; placeholder = ''; }
  }

  function startListening() {
    stop();                      // never listen to the character's own voice
    ensureCtx();                 // this tap is the permission to play the reply later
    if (!repliesOn) { repliesOn = true; writePref(); refreshToggle(); }

    const base = ui.input.value.trim();
    let finalText = '';
    heard = false;
    cancelled = false;

    rec = new SR();
    rec.lang = lang();
    rec.interimResults = true;
    rec.continuous = false;
    rec.maxAlternatives = 1;

    rec.onresult = (e) => {
      let interim = '';
      for (let i = e.resultIndex; i < e.results.length; i++) {
        const r = e.results[i];
        if (r.isFinal) finalText += r[0].transcript; else interim += r[0].transcript;
      }
      const said = (finalText + interim).trim();
      if (said) heard = true;
      ui.input.value = (base ? base + ' ' : '') + said;
      ui.input.dispatchEvent(new Event('input'));
    };
    rec.onerror = (e) => {
      if (e.error === 'not-allowed' || e.error === 'service-not-allowed') {
        cancelled = true;
        toast('The microphone is blocked. Allow it from the lock icon in the address bar.', true);
      } else if (e.error === 'no-speech') {
        toast('I did not hear anything. Try again.', true);
      } else if (e.error === 'audio-capture') {
        cancelled = true;
        toast('No microphone was found.', true);
      } else if (e.error !== 'aborted') {
        toast('Voice input stopped (' + e.error + ').', true);
      }
    };
    rec.onend = () => {
      setListening(false);
      rec = null;
      if (!cancelled && heard && ui.input.value.trim()) ui.send();
    };

    try {
      rec.start();
      setListening(true);
    } catch (_) {
      rec = null;
      setListening(false);
    }
  }

  function stopListening(cancel) {
    cancelled = Boolean(cancel);
    if (rec) { try { rec.stop(); } catch (_) { /* not running */ } }
  }

  // ---------------------------------------------------------------- public api

  function refreshToggle() {
    if (!ui) return;
    ui.toggle.classList.toggle('hidden', !available);
    ui.toggle.setAttribute('aria-pressed', String(repliesOn));
    ui.toggle.title = repliesOn ? 'Voice replies are on. Tap to mute.' : 'Voice replies are off. Tap to turn on.';
    ui.toggle.setAttribute('aria-label', ui.toggle.title);
    const label = App.el('span', 'vt-label', repliesOn ? 'Voice on' : 'Voice off');
    ui.toggle.replaceChildren(icon(repliesOn ? 'speaker' : 'mute'), label);
  }

  function bind(parts) {
    ui = parts;
    ui.toggle.type = 'button';
    ui.toggle.classList.add('icon-btn', 'voice-toggle', 'hidden');
    if (!SR) {
      ui.mic.classList.add('hidden');       // this browser cannot turn speech into text
    } else {
      setListening(false);
      ui.mic.addEventListener('click', () => {
        if (ui.mic.disabled) return;
        if (listening) stopListening(false); else startListening();
      });
    }
    ui.toggle.addEventListener('click', () => {
      repliesOn = !repliesOn;
      writePref();
      if (!repliesOn) stop();
      refreshToggle();
    });
    refreshToggle();
  }

  function setAvailable(on) { available = Boolean(on); refreshToggle(); }

  /** A new reply arrived. Read it aloud when voice replies are on and the character has a voice. */
  function onReply(msg, hasVoice) {
    if (!repliesOn || !hasVoice || !msg || msg.id == null) return;
    play(msg.id, findBtn(msg.id));
  }

  /** The conversation changed or closed. */
  function reset() {
    stopListening(true);
    stop();
    setAvailable(false);
  }

  App.voice = { bind, setAvailable, onReply, reset, speakerButton };
})();