(function () {
  'use strict';

  const App = window.App;
  const { el } = App;

  const REFRESH_AFTER_REPLY_MS = [4000, 10000, 20000];   // extraction runs in the background

  let ctx = null;        // the panel currently on screen
  let timers = [];

  function clearTimers() {
    timers.forEach(clearTimeout);
    timers = [];
  }

  function label(key) {
    const s = key.replace(/_/g, ' ');
    return s.charAt(0).toUpperCase() + s.slice(1);
  }

  /** Builds the section inside #memory-slot, which chat.js re-creates each time a chat opens. */
  function mount(conv) {
    clearTimers();
    const slot = document.getElementById('memory-slot');
    if (!slot) { ctx = null; return; }

    const c = { characterId: conv.characterId, name: conv.characterName, slot, known: null, items: [] };
    ctx = c;

    slot.replaceChildren();
    c.list = el('ul', 'mem-list');
    c.list.setAttribute('aria-live', 'polite');
    c.foot = el('div', 'mem-foot');
    slot.append(
      el('h4', null, 'What ' + conv.characterName + ' remembers'),
      el('p', 'mem-note', 'Private to you. Deleting a conversation also deletes the memories saved or last updated in it.'),
      c.list,
      c.foot);

    c.list.appendChild(el('li', 'mem-empty', 'Loading...'));
    load(true);
  }

  async function load(initial) {
    const c = ctx;
    if (!c) return;
    try {
      const items = await api.get('/api/characters/' + c.characterId + '/memories');
      if (ctx !== c || !c.slot.isConnected) return;
      render(c, items);
    } catch (e) {
      if (e.status === 401) { App.fail(e); return; }
      if (initial && ctx === c) {                      // background refreshes fail quietly
        c.list.replaceChildren(el('li', 'mem-empty', 'Could not load memories right now.'));
      }
    }
  }

  function render(c, items) {
    // Highlight facts that are new or changed since the last load (not on the first load).
    const fresh = new Set();
    if (c.known) {
      items.forEach((m) => {
        if (c.known.get(m.id) !== m.updatedAt + '|' + m.value) fresh.add(m.id);
      });
    }
    c.known = new Map(items.map((m) => [m.id, m.updatedAt + '|' + m.value]));
    c.items = items;

    c.list.replaceChildren();
    if (!items.length) {
      c.list.appendChild(el('li', 'mem-empty',
        c.name + ' does not know anything about you yet. Share things about yourself in chat and they will show up here.'));
    }
    items.forEach((m) => c.list.appendChild(item(c, m, fresh.has(m.id))));

    c.foot.replaceChildren();
    if (items.length) {
      const forget = el('button', 'btn btn-sm btn-danger', 'Forget everything');
      forget.type = 'button';
      forget.addEventListener('click', () => forgetAll(c));
      c.foot.append(
        el('span', 'mem-count', items.length + (items.length === 1 ? ' thing remembered' : ' things remembered')),
        forget);
    }
  }

  function item(c, m, isFresh) {
    const li = el('li', 'mem-item' + (isFresh ? ' fresh' : ''));
    const text = el('div', 'mem-text');
    text.append(el('span', 'mem-label', label(m.key)), el('span', 'mem-value', m.value));

    const del = el('button', 'mem-del', '\u00d7');
    del.type = 'button';
    del.setAttribute('aria-label', 'Forget: ' + label(m.key));
    del.addEventListener('click', () => remove(c, m, del));

    li.append(text, del);
    return li;
  }

  async function remove(c, m, btn) {
    btn.disabled = true;
    try {
      await api.del('/api/memories/' + m.id);
      App.toast('Forgotten');
    } catch (e) {
      if (e.status !== 404) {                          // 404 = already gone, just refresh
        btn.disabled = false;
        App.fail(e);
        return;
      }
    }
    if (ctx === c) load(false);
  }

  async function forgetAll(c) {
    const n = c.items.length;
    const ok = await App.confirm({
      title: 'Forget everything?',
      text: c.name + ' will forget the ' + n + (n === 1 ? ' thing' : ' things') +
            ' they know about you, across all your conversations. Your chat messages are not deleted.',
      okLabel: 'Forget everything',
    });
    if (!ok) return;
    try {
      await api.del('/api/characters/' + c.characterId + '/memories');
      App.toast(c.name + ' has forgotten everything');
    } catch (e) {
      App.fail(e);
      return;
    }
    if (ctx === c) load(false);
  }

  // chat.js fires this once the info panel for a conversation is on screen
  document.addEventListener('chat:opened', (e) => mount(e.detail.conversation));

  // chat.js fires this after each saved reply: look again shortly, since extraction is asynchronous
  document.addEventListener('chat:replied', () => {
    if (!ctx || !ctx.slot.isConnected) return;
    clearTimers();
    REFRESH_AFTER_REPLY_MS.forEach((ms) => timers.push(setTimeout(() => load(false), ms)));
  });

  window.addEventListener('hashchange', () => {
    if (!/^#\/chat\/\d+$/.test(window.location.hash)) {
      clearTimers();
      ctx = null;
    }
  });
})();