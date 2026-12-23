/* Front page: title strikes in, layers follow the mouse, and scrolling fades the world to black before the login window. */
(function () {
  'use strict';
  const { $, el, calm } = window.X;
  const title = $('#title');
  'Anime Chat'.split(' ').forEach((word, wi) => {
    const w = el('div', { 'aria-hidden': 'true' });
    word.split('').forEach((c, i) => { const s = el('span', { text: c }); s.style.animationDelay = (250 + (wi * 5 + i) * 85) + 'ms'; w.append(s); });
    title.append(w);
  });

  const lines = ['Talk to the characters you love. Step into the stories you never forgot.', 'Stand on the Wall. Cross the Grand Line. Hold the last train until dawn.', 'Every choice is yours. Every character remembers.'];
  const say = $('#say'); let at = 0;
  if (!calm) {
    say.style.transition = 'opacity .5s';
    setInterval(() => { if (document.hidden) return; say.style.opacity = 0; setTimeout(() => { at = (at + 1) % lines.length; say.textContent = lines[at]; say.style.opacity = 1; }, 520); }, 5600);
  }

  const layers = [...document.querySelectorAll('.layer')], black = $('#blackout'), dots = [...document.querySelectorAll('.rail a')], hero = $('#top');
  let mx = 0, my = 0, x = 0, y = 0;
  window.addEventListener('pointermove', (e) => { if (e.pointerType === 'touch') return; mx = e.clientX / innerWidth - .5; my = e.clientY / innerHeight - .5; }, { passive: true });
  function draw(t) {
    const p = Math.min(1, Math.max(0, scrollY / (hero.offsetHeight - innerHeight)));
    black.style.opacity = Math.min(1, p * 1.25);
    if (!calm && p < 1) {
      x += (mx - x) * .05; y += (my - y) * .05; const sway = Math.sin(t / 5200) * .22;
      layers.forEach((l) => { const d = Number(l.dataset.depth); l.style.transform = 'translate3d(' + (-(x + sway) * d) + 'px,' + (-y * d * .45 + p * d * 2.4) + 'px,0) scale(' + (1 + p * d / 260) + ')'; });
    }
    const here = scrollY > $('#about').offsetTop - innerHeight * .5 ? 2 : p > .7 ? 1 : 0;
    dots.forEach((d, i) => { if (i === here) d.setAttribute('aria-current', 'true'); else d.removeAttribute('aria-current'); });
    requestAnimationFrame(draw);
  }
  requestAnimationFrame(draw);

  const mail = window.SITE && window.SITE.contactEmail;
  if (mail) { $('#nav-contact').hidden = $('#contact-title').hidden = $('#contact-text').hidden = false; const a = $('#contact-link'); a.textContent = mail; a.href = 'mailto:' + mail; }
})();
