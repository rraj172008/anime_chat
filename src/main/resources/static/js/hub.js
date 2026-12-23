/* The home screen after login: Chat or Story Mode. */
(function () {
  'use strict';
  const { $, face, show, fail } = window.X;
  const scene = $('#scene');
  window.FX($('#fx'), 'motes');
  show(scene, window.artUrl('rooftops-night'));
  document.querySelectorAll('.orb').forEach((o) => {
    const go = () => show(scene, window.artUrl(o.dataset.scene));
    o.addEventListener('pointerenter', go); o.addEventListener('focus', go);
  });
  window.api.get('/api/universe').then((d) => {
    $('#me-name').textContent = d.username;
    $('#me-face').replaceWith(face(d.username, d.avatarUrl));
    $('#me-rank').textContent = d.score.rank + ', ' + d.score.points + ' points';
    if (d.score.completed) $('#story-sub').textContent = d.score.completed + ' of ' + d.score.total + ' parts finished';
    $('#admin-link').hidden = !d.admin;
  }).catch(fail);
})();
