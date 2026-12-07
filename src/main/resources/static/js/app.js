(function () {
  'use strict';

  const App = window.App;
  const { $, el } = App;

  const views = { home: $('#view-home'), chat: $('#view-chat') };

  function showView(name) {
    Object.keys(views).forEach((k) => views[k].classList.toggle('hidden', k !== name));
  }

  // ---- mobile drawer ----
  function setNav(open) {
    document.body.classList.toggle('nav-open', open);
    $('#menu-btn').setAttribute('aria-expanded', String(open));
  }
  $('#menu-btn').addEventListener('click', () => setNav(!document.body.classList.contains('nav-open')));
  $('#scrim').addEventListener('click', () => setNav(false));
  document.addEventListener('keydown', (e) => { if (e.key === 'Escape') setNav(false); });

  // ---- temporary chat stub (Part 3C provides the real App.chat in chat.js) ----
  let stubSeq = 0;
  if (!App.chat) {
    App.chat = {
      async open(id) {
        const my = ++stubSeq;
        const box = $('#view-chat');
        box.replaceChildren();
        try {
          const c = await api.get('/api/conversations/' + id);
          if (my !== stubSeq) return;
          const wrap = el('div', 'chat-stub');
          wrap.append(
            App.avatar(c.characterName, c.characterImageUrl, 'lg'),
            el('h2', null, c.characterName),
            el('p', null, 'Your conversation is saved. The chat window arrives in Part 3C.'));
          box.appendChild(wrap);
        } catch (e) {
          if (my !== stubSeq) return;
          if (e.status === 404) {
            App.toast('Conversation not found', true);
            window.location.hash = '#/';
            App.sidebar.refresh();
          } else {
            App.fail(e);
          }
        }
      },
      close() { stubSeq++; },
    };
  }

  // ---- router ----
  function route() {
    setNav(false);
    const m = window.location.hash.match(/^#\/chat\/(\d+)$/);
    if (m) {
      const id = Number(m[1]);
      App.sidebar.setActive(id);
      showView('chat');
      App.chat.open(id);
    } else {
      App.sidebar.setActive(null);
      if (App.chat.close) App.chat.close();
      showView('home');
      App.gallery.show();
    }
  }

  // ---- startup ----
  api.get('/api/auth/me')
    .then(async (me) => {
      App.me = me;
      $('#hello').textContent = 'Hello, ' + me.username + '.';
      App.sidebar.init(me);
      await App.sidebar.refresh();          // handles its own errors
      window.addEventListener('hashchange', route);
      route();
    })
    .catch((err) => {
      if (err.status === 401) window.location.replace('/login.html');
      else App.fail(err);
    });
})();