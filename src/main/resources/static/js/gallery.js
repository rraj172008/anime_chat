(function () {
  'use strict';

  const App = window.App;
  const { $, el } = App;

  let seq = 0;            // ignores out-of-order responses while typing
  let loadedAt = 0;
  let query = '';
  let timer;

  function skeletons() {
    const grid = $('#grid');
    grid.replaceChildren();
    for (let i = 0; i < 6; i++) {
      const c = el('div', 'card skeleton');
      const body = el('div', 'card-body');
      body.append(el('div', 'skel-line'), el('div', 'skel-line short'));
      c.append(el('div', 'card-art'), body);
      grid.appendChild(c);
    }
  }

  function card(ch, index) {
    const article = el('article', 'card');
    article.style.animationDelay = Math.min(index, 8) * 40 + 'ms';

    const art = el('div', 'card-art tone-' + (ch.id % 6));
    if (ch.imageUrl) {
      const img = el('img');
      img.src = ch.imageUrl;
      img.alt = '';
      img.loading = 'lazy';
      art.appendChild(img);
    } else {
      art.appendChild(el('span', 'card-initial', ch.name.charAt(0).toUpperCase()));
    }
    const cap = el('div', 'card-cap');
    cap.append(el('h3', null, ch.name), el('span', null, ch.animeTitle));
    art.appendChild(cap);

    const body = el('div', 'card-body');
    const btn = el('button', 'btn btn-primary', 'Start chat');
    btn.type = 'button';
    btn.setAttribute('aria-label', 'Start chat with ' + ch.name);
    btn.addEventListener('click', () => start(ch, btn));
    body.append(el('p', 'card-desc', ch.shortDescription), btn);

    article.append(art, body);
    return article;
  }

  async function start(ch, btn) {
    btn.disabled = true;                     // prevents creating two conversations on a double click
    btn.textContent = 'Starting...';
    try {
      const conv = await api.post('/api/conversations', { characterId: ch.id });
      await App.sidebar.refresh();
      window.location.hash = '#/chat/' + conv.id;
    } catch (e) {
      App.fail(e);
    } finally {
      btn.disabled = false;
      btn.textContent = 'Start chat';
    }
  }

  function render(list) {
    const grid = $('#grid');
    grid.replaceChildren();
    const note = $('#result-note');

    if (!list.length) {
      note.textContent = '';
      grid.appendChild(el('div', 'empty-state',
        query ? 'No characters match \u201c' + query + '\u201d.' : 'No characters are available yet. Check back soon.'));
      return;
    }
    note.textContent = query
      ? list.length + (list.length === 1 ? ' result' : ' results') + ' for \u201c' + query + '\u201d'
      : '';
    list.forEach((ch, i) => grid.appendChild(card(ch, i)));
  }

  async function load() {
    const my = ++seq;
    skeletons();
    try {
      const list = await api.get('/api/characters' + (query ? '?q=' + encodeURIComponent(query) : ''));
      if (my !== seq) return;
      loadedAt = Date.now();
      render(list);
    } catch (e) {
      if (my !== seq) return;
      $('#grid').replaceChildren(el('div', 'empty-state', 'Could not load characters. Please refresh the page.'));
      App.fail(e);
    }
  }

  $('#search-form').addEventListener('submit', (e) => e.preventDefault());
  $('#search').addEventListener('input', (e) => {
    clearTimeout(timer);
    timer = setTimeout(() => {
      query = e.target.value.trim();
      load();
    }, 250);
  });

  App.gallery = {
    /** Called whenever the home view is shown. Reloads if the data is more than a minute old. */
    show() {
      if (!loadedAt || Date.now() - loadedAt > 60000) load();
    },
  };
})();