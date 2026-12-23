/* Choose a universe. */
(function () {
  'use strict';
  const { $, el, star, state, fail } = window.X;
  const box = $('#realms'), help = $('#help');
  $('#help-btn').addEventListener('click', () => help.showModal());
  $('#help-ok').addEventListener('click', () => help.close());
  help.addEventListener('click', (e) => { if (e.target === help) help.close(); });

  function realm(u, i, list) {
    const mine = list.filter((s) => s.universe === u.key), done = mine.filter((s) => s.stars > 0).length;
    const stars = mine.reduce((n, s) => n + s.stars, 0), wild = u.key === 'wild';
    const a = el('a', { class: 'realm', href: '/map.html?u=' + u.key }, [
      el('i', { bg: window.artUrl(u.art) }),
      el('div', {}, [el('span', { class: 'num', text: String(i + 1) }), el('h2', { text: u.name }), el('p', { text: u.tag }),
        el('span', { class: 'tally' }, wild ? [mine.length ? mine.length + (mine.length === 1 ? ' story written' : ' stories written') : 'Write your first story']
          : [done + ' of ' + mine.length + ' parts', el('span', { class: 'stars' }, [star(true)]), stars + ' of ' + mine.length * 3])]),
    ]);
    a.style.setProperty('--c', u.color);
    return a;
  }
  async function load() {
    try {
      const d = await window.api.get('/api/stories');
      box.replaceChildren(...window.UNIVERSES.map((u, i) => realm(u, i, d.stories)));
      if (d.score.points) $('#sub').textContent = 'You are ranked ' + d.score.rank + ' with ' + d.score.points + ' points and ' + d.score.stars + ' stars.';
      try { if (!d.score.points && !localStorage.getItem('anime-chat:how')) { localStorage.setItem('anime-chat:how', '1'); help.showModal(); } } catch (e) { /* storage blocked */ }
    } catch (e) { if (e.status === 401) { fail(e); return; } box.replaceChildren(state('The gates are closed', e.message, 'Try again', load)); }
  }
  load();
})();
