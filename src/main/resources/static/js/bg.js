/* Keeps the looping background video well behaved. */
(function () {
  'use strict';

  const v = document.querySelector('.bg-video');
  if (!v) return;

  v.muted = true;            // autoplay is only allowed for muted video
  v.defaultMuted = true;
  v.loop = true;
  v.playsInline = true;

  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)');
  const saveData = navigator.connection && navigator.connection.saveData;

  function apply() {
    if (reduce.matches || saveData) { v.pause(); return; }   // show the still poster instead
    const p = v.play();
    if (p && p.catch) p.catch(() => { /* blocked: the poster stays visible */ });
  }

  if (reduce.addEventListener) reduce.addEventListener('change', apply);
  v.addEventListener('error', () => v.classList.add('failed'));   // page falls back to the plain background
  apply();
})();
