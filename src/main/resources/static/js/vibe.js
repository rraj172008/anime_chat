/* Every character gets their own atmosphere in chat: picture, colour and weather. */
(function () {
  'use strict';
  const WORLDS = [
    [/titan|shingeki/i, { color: '#e4573d', fx: 'embers', art: ['walls-dusk', 'rooftops-night', 'giant-forest', 'night-camp'] }],
    [/naruto|boruto/i, { color: '#ff8b2e', fx: 'leaves', art: ['leaf-village', 'deep-woods', 'twin-falls', 'moon-rooftop'] }],
    [/one ?piece/i, { color: '#38a9d8', fx: 'spray', art: ['ship-dawn', 'port-town', 'sky-island', 'desert-kingdom'] }],
    [/demon ?slayer|kimetsu/i, { color: '#a87bf5', fx: 'petals', art: ['wisteria-night', 'bamboo-moon', 'snow-cabin', 'lantern-town'] }],
    [/jujutsu/i, { color: '#ec4a9a', fx: 'motes', art: ['neon-crossing', 'night-school', 'void-domain', 'storm-bridge'] }],
  ];
  const PEOPLE = {
    levi: ['rooftops-night', '#7fa3d9', 'motes'], mikasa: ['walls-dusk', '#e4573d', 'embers'], eren: ['crater-dawn', '#e88a3a', 'embers'], armin: ['sea-horizon', '#58b7d8', 'spray'], hange: ['giant-forest', '#7fc05a', 'motes'], erwin: ['plains-signals', '#7fc05a', 'leaves'],
    naruto: ['leaf-village', '#ff8b2e', 'leaves'], sasuke: ['twin-falls', '#7b87e8', 'motes'], sakura: ['leaf-village', '#ff86a8', 'petals'], kakashi: ['deep-woods', '#7fb8a8', 'leaves'], itachi: ['moon-rooftop', '#d8404f', 'embers'], hinata: ['wisteria-night', '#a99bf0', 'petals'],
    luffy: ['ship-dawn', '#f0b43a', 'spray'], zoro: ['bamboo-moon', '#4fbf86', 'leaves'], nami: ['port-town', '#ff9a3c', 'spray'], robin: ['burning-fort', '#b27be0', 'embers'], sanji: ['sea-horizon', '#f0c04a', 'spray'], chopper: ['snow-harbor', '#ff86a8', 'snow'],
    tanjiro: ['snow-cabin', '#4fb8a0', 'snow'], nezuko: ['wisteria-night', '#ff86a8', 'petals'], zenitsu: ['night-train', '#f2c230', 'motes'], inosuke: ['deep-woods', '#5fa8d8', 'leaves'], rengoku: ['crater-dawn', '#ff7a2e', 'embers'], giyu: ['rain-valley', '#4f8fd8', 'spray'],
    gojo: ['void-domain', '#6fc4ff', 'motes'], yuji: ['night-school', '#ec4a6a', 'motes'], megumi: ['storm-bridge', '#6f86d8', 'spray'], nobara: ['neon-crossing', '#ff8a4a', 'motes'], sukuna: ['cursed-shrine', '#e8303a', 'embers'], nanami: ['subway-deep', '#c8b04a', 'motes'],
    rem: ['snow-harbor', '#6fb0f0', 'snow'], emilia: ['snow-harbor', '#b8a0f0', 'snow'],
  };
  const ANY = { art: ['chat-lounge', 'night-camp', 'lantern-town', 'sky-island', 'mist-bridge', 'twin-falls'], colors: ['#ff9db5', '#ffb45e', '#ff7f5e', '#7fc8ff', '#9fc3c8', '#8fb4f0'], fx: ['motes', 'embers', 'embers', 'spray', 'snow', 'motes'] };

  const box = document.getElementById('scene'), fx = window.FX(document.getElementById('fx'), 'motes');
  const hash = (s) => { let h = 7; for (const c of s) h = (h * 31 + c.charCodeAt(0)) >>> 0; return h; };
  let now = '';
  function apply(art, color, kind) {
    document.documentElement.style.setProperty('--accent', color);
    if (now === art) return;
    now = art; fx.set(kind);
    const url = window.artUrl(art), img = new Image();
    img.onload = () => {
      if (now !== art) return;
      const old = [...box.children], p = document.createElement('div');
      p.className = 'pic'; p.style.backgroundImage = 'url("' + url + '")'; box.append(p);
      requestAnimationFrame(() => requestAnimationFrame(() => p.classList.add('on')));
      setTimeout(() => old.forEach((o) => o.remove()), 1300);
    };
    img.src = url;
  }
  function vibe(name, title) {
    const key = name.toLowerCase().split(/[^a-z]+/).find((w) => PEOPLE[w]);
    const w = WORLDS.find((x) => x[0].test(title || ''));
    const known = key && (w || !title || /re:?\s*zero/i.test(title));       // "Robin" from another show must not get the One Piece look
    if (known) return PEOPLE[key];
    const h = hash(name);
    if (w) return [w[1].art[h % w[1].art.length], w[1].color, w[1].fx];
    const i = h % ANY.art.length; return [ANY.art[i], ANY.colors[i], ANY.fx[i]];
  }
  const home = () => apply('chat-lounge', '#ff9db5', 'motes');
  document.addEventListener('chat:opened', (e) => {
    const c = e.detail.conversation, sub = document.querySelector('.chat-head-text small');
    apply(...vibe(c.characterName, sub ? sub.textContent : ''));
  });
  window.addEventListener('hashchange', () => { if (!/^#\/chat\//.test(location.hash)) home(); });
  if (!/^#\/chat\//.test(location.hash)) home();

  // logo mark
  const NS = 'http://www.w3.org/2000/svg', v = document.createElementNS(NS, 'svg'); v.setAttribute('viewBox', '0 0 68 76'); v.setAttribute('aria-hidden', 'true');
  [['M34 2 64 19v30L46 59l-4 15-9-10L4 49V19z', 0], ['M34 13 21 48h7l2-7h8l2 7h7zM34 25l2.6 10h-5.2z', 1]].forEach(([d, f]) => { const p = document.createElementNS(NS, 'path'); p.setAttribute('d', d); p.setAttribute('fill', f ? 'currentColor' : 'none'); if (!f) { p.setAttribute('stroke', 'currentColor'); p.setAttribute('stroke-width', '4'); } else p.setAttribute('fill-rule', 'evenodd'); v.append(p); });
  document.getElementById('logo').prepend(v);
})();
