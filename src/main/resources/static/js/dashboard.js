/* Dashboard: rank, numbers, story progress and favourite characters. Real data only. */
(function () {
  'use strict';
  const { $, el, star, stars, face, state, fail } = window.X;
  const box = $('#dash');
  async function chat(c, b) { b.disabled = true; try { const v = await window.api.post('/api/conversations', { characterId: c.characterId }); location.href = '/app.html#/chat/' + v.id; } catch (e) { b.disabled = false; fail(e); } }

  function rank(s) {
    const m = el('div', { class: 'meter' }, el('i')); m.firstChild.style.width = Math.max(3, s.nextAt == null ? 100 : 100 * (s.points - s.rankAt) / (s.nextAt - s.rankAt)) + '%';
    return el('section', { class: 'tile rank' }, [el('div', {}, [el('span', { class: 'sm', text: 'Your rank' }), el('b', { class: 'big', text: s.rank })]), el('div', {}, [m, el('p', { class: 'sm', text: s.points + ' points' + (s.nextRank ? ', ' + (s.nextAt - s.points) + ' more to ' + s.nextRank : ', the highest rank there is') })])]);
  }
  function numbers(d) {
    const f = (n, t) => el('div', {}, [el('b', { text: String(n) }), el('span', { text: t })]);
    const now = d.stories.find((s) => s.status === 'IN_PROGRESS' || s.status === 'REPLAYING');
    return el('section', { class: 'tile' }, [el('h2', { text: 'So far' }), el('div', { class: 'figs' }, [f(d.score.completed, 'parts finished'), f(d.score.stars, 'stars'), f(d.stories.reduce((n, s) => n + s.endingsFound, 0), 'endings found'), f(d.stats.conversations, 'chats'), f(d.stats.messagesSent, 'messages sent'), f(d.stats.daysWithUs, d.stats.daysWithUs === 1 ? 'day here' : 'days here')]),
      now ? el('div', { class: 'resume' }, [el('div', {}, [el('small', { text: 'Unfinished story' }), el('b', { text: now.title })]), el('a', { class: 'btn btn-primary btn-sm', href: '/play.html?s=' + encodeURIComponent(now.slug), text: 'Continue' })]) : null,
      d.lastChat ? el('div', { class: 'resume' }, [face(d.lastChat.characterName, d.lastChat.imageUrl), el('div', {}, [el('small', { text: 'Last chat, ' + d.lastChat.characterName }), el('b', { text: d.lastChat.title })]), el('a', { class: 'btn btn-sm', href: '/app.html#/chat/' + d.lastChat.conversationId, text: 'Open' })]) : null]);
  }
  function worlds(list) {
    return el('section', { class: 'tile wide' }, [el('h2', { text: 'Universes' }), el('div', { class: 'logs' }, window.UNIVERSES.map((u) => {
      const m = list.filter((s) => s.universe === u.key).sort((a, b) => a.part - b.part), n = m.reduce((x, s) => x + s.stars, 0);
      const a = el('a', { class: 'log', href: '/map.html?u=' + u.key }, [el('h3', { text: u.name }), el('span', { class: 'pips', role: 'img', 'aria-label': m.filter((s) => s.stars).length + ' of ' + m.length + ' parts finished' }, m.length ? m.slice(0, 12).map((s) => el('span', { class: s.stars ? 'on' : '' })) : el('small', { text: 'No stories written yet' })), el('span', { class: 'plain' }, [el('span', { class: 'stars' }, [star(n > 0)]), ' ' + n + ' of ' + m.length * 3])]);
      a.style.setProperty('--c', u.color); return a;
    }))]);
  }
  function mates(list) {
    return el('section', { class: 'tile wide' }, [el('h2', { text: 'Characters you talk to most' }), list.length ? el('div', { class: 'mates' }, list.map((c) => el('button', { class: 'mate', type: 'button', onclick: (e) => chat(c, e.currentTarget) }, [face(c.name, c.imageUrl), el('b', { text: c.name }), el('small', { text: c.messages + (c.messages === 1 ? ' message' : ' messages') })])))
      : el('p', {}, ['You have not talked to anyone yet. ', el('a', { href: '/app.html', text: 'Say hello to someone' })])]);
  }
  async function load() {
    try {
      const d = await window.api.get('/api/universe');
      $('#d-title').textContent = d.username; $('#d-sub').textContent = 'Everything you have done here, in one place.';
      box.replaceChildren(rank(d.score), numbers(d), worlds(d.stories), mates(d.characters));
    } catch (e) { if (e.status === 401) { fail(e); return; } box.replaceChildren(state('Could not load your dashboard', e.message, 'Try again', load)); }
  }
  load();
})();
