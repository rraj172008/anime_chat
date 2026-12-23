/* Weather for the pictures: embers, leaves, spray, petals, motes, snow. FX(canvas, type) */
(function () {
  'use strict';
  const KIND = {
    embers: { n: 60, c: ['#ffb050', '#ff7a3a', '#ffe0a0'], r: [1, 2.6], vx: [-8, 26], vy: [-46, -14], glow: 9 },
    leaves: { n: 24, c: ['#9ccf62', '#e6b34e', '#d9703a'], r: [4, 8], vx: [22, 62], vy: [18, 44], leaf: true },
    spray: { n: 70, c: ['#e8fbff', '#a9e2f2'], r: [.8, 2.2], vx: [30, 90], vy: [-18, 26], glow: 4 },
    petals: { n: 38, c: ['#d9b6ff', '#f2d9ff', '#a982ee'], r: [3, 6], vx: [6, 30], vy: [16, 40], leaf: true },
    motes: { n: 50, c: ['#bfe9ff', '#e79dff', '#ffffff'], r: [.8, 2.4], vx: [-9, 9], vy: [-18, -4], glow: 10 },
    snow: { n: 90, c: ['#ffffff'], r: [1, 3.2], vx: [-10, 18], vy: [22, 60] },
  };
  window.FX = function (cv, type) {
    if (!cv || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return { set() {} };
    const g = cv.getContext('2d'); let w = 0, h = 0, k, list = [], last = 0;
    const rnd = (a) => a[0] + Math.random() * (a[1] - a[0]);
    const make = (any) => ({ x: Math.random() * w, y: any ? Math.random() * h : (k.vy[0] + k.vy[1] < 0 ? h + 10 : -10), r: rnd(k.r), vx: rnd(k.vx), vy: rnd(k.vy), c: k.c[Math.random() * k.c.length | 0], p: Math.random() * 6.28, s: .6 + Math.random() * 1.6 });
    function size() { const b = cv.getBoundingClientRect(), d = Math.min(1.5, window.devicePixelRatio || 1); w = b.width; h = b.height; cv.width = w * d; cv.height = h * d; g.setTransform(d, 0, 0, d, 0, 0); }
    function set(t) { k = KIND[t] || KIND.embers; size(); const n = Math.round(k.n * Math.min(1, Math.max(.4, w / 1200))); list = Array.from({ length: n }, () => make(true)); }
    function tick(now) {
      requestAnimationFrame(tick);
      if (document.hidden || now - last < 26) return;
      const dt = Math.min(.06, (now - last) / 1000); last = now; g.clearRect(0, 0, w, h);
      for (let i = 0; i < list.length; i++) {
        const q = list[i]; q.p += dt * q.s; q.x += (q.vx + Math.sin(q.p) * 14) * dt; q.y += q.vy * dt;
        if (q.y < -14 || q.y > h + 14 || q.x < -20 || q.x > w + 20) { list[i] = make(false); if (Math.random() < .3) { list[i].x = 0; list[i].y = Math.random() * h; } continue; }
        g.fillStyle = q.c;
        if (k.leaf) { g.globalAlpha = .85; g.save(); g.translate(q.x, q.y); g.rotate(q.p * 1.4); g.scale(1, .35 + .5 * Math.abs(Math.sin(q.p * 1.7))); g.beginPath(); g.ellipse(0, 0, q.r, q.r * .58, 0, 0, 6.29); g.fill(); g.restore(); }
        else { g.globalAlpha = .35 + .6 * Math.abs(Math.sin(q.p)); if (k.glow) { g.globalAlpha *= .3; g.beginPath(); g.arc(q.x, q.y, q.r * 3, 0, 6.29); g.fill(); g.globalAlpha *= 3.2; } g.beginPath(); g.arc(q.x, q.y, q.r, 0, 6.29); g.fill(); }
      }
      g.globalAlpha = 1;
    }
    set(type); window.addEventListener('resize', size); requestAnimationFrame(tick);
    return { set };
  };
  document.querySelectorAll('canvas.fx[data-fx]').forEach((c) => window.FX(c, c.dataset.fx));
})();
