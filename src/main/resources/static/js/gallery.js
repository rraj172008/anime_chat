(function () {
  'use strict';

  const App = window.App;
  const { $, el } = App;

  let seq = 0;            // ignores out-of-order responses while typing
  let loadedAt = 0;
  let query = '';
  let timer;

  /** Placeholder "logos" while the list loads. */
  function skeletons() {
    const grid = $('#grid');
    grid.replaceChildren();
    for (let i = 0; i < 8; i++) {
      const c = el('div', 'card skeleton');
      c.append(el('div', 'card-art'), el('div', 'skel-line'), el('div', 'skel-line short'));
      grid.appendChild(c);
    }
  }

  /** One character as a small round "logo": picture, name, a tiny Chat button. */
  function card(ch, index) {
    const article = el('article', 'card');
    article.style.animationDelay = Math.min(index, 10) * 35 + 'ms';

    const art = el('button', 'card-art tone-' + (ch.id % 6));
    art.type = 'button';
    art.setAttribute('aria-label', 'Start chat with ' + ch.name);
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

    const btn = el('button', 'btn btn-mini', 'Chat');
    btn.type = 'button';
    btn.setAttribute('aria-label', 'Start chat with ' + ch.name);

    const desc = el('p', 'card-desc', ch.shortDescription);

    const go = () => start(ch, btn);
    art.addEventListener('click', go);
    btn.addEventListener('click', go);

    article.append(art, cap, btn, desc);
    return article;
  }

  async function start(ch, btn) {
    btn.disabled = true;                     // prevents creating two conversations on a double click
    btn.textContent = '...';
    try {
      const conv = await api.post('/api/conversations', { characterId: ch.id });
      await App.sidebar.refresh();
      window.location.hash = '#/chat/' + conv.id;
    } catch (e) {
      App.fail(e);
    } finally {
      btn.disabled = false;
      btn.textContent = 'Chat';
    }
  }

  function render(list) {
    const grid = $('#grid');
    grid.replaceChildren();
    const note = $('#result-note');

    if (!list.length) {
      note.textContent = '';
      grid.appendChild(el('div', 'empty-state',
        query ? 'No characters match “' + query + '”.' : 'No characters are available yet. Check back soon.'));
      return;
    }
    note.textContent = query
      ? list.length + (list.length === 1 ? ' result' : ' results') + ' for “' + query + '”'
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
