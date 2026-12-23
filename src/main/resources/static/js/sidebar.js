(function () {
  'use strict';

  const App = window.App;
  const { $, el } = App;

  let items = [];
  let activeId = null;
  let editing = false;      // do not redraw the list while a name is being typed

  function bucket(iso) {
    if (!iso) return 'Today';
    const d = new Date(iso);
    const now = new Date();
    const startToday = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const startThat = new Date(d.getFullYear(), d.getMonth(), d.getDate());
    const days = Math.round((startToday - startThat) / 86400000);
    if (days <= 0) return 'Today';
    if (days === 1) return 'Yesterday';
    if (days <= 7) return 'Previous 7 days';
    return 'Older';
  }

  function render() {
    if (editing) return;
    const list = $('#conv-list');
    list.replaceChildren();
    if (!items.length) {
      list.appendChild(el('div', 'side-empty', 'No conversations yet. Pick a character to start one.'));
      return;
    }

    let lastGroup = null;
    items.forEach((c) => {
      const group = bucket(c.updatedAt);
      if (group !== lastGroup) {
        list.appendChild(el('div', 'group-label', group));
        lastGroup = group;
      }

      const row = el('div', 'conv' + (c.id === activeId ? ' active' : ''));

      const link = el('a', 'conv-link');
      link.href = '#/chat/' + c.id;
      const text = el('div', 'conv-text');
      text.append(el('span', 'conv-title', c.title), el('span', 'conv-sub', c.characterName));
      link.append(App.avatar(c.characterName, c.characterImageUrl, 'sm'), text);

      const del = el('button', 'conv-del', '\u00d7');
      del.type = 'button';
      del.setAttribute('aria-label', 'Delete conversation: ' + c.title);
      del.addEventListener('click', (ev) => {
        ev.preventDefault();
        ev.stopPropagation();
        remove(c);
      });

      const ren = el('button', 'conv-act');
      ren.type = 'button';
      ren.title = 'Rename';
      ren.setAttribute('aria-label', 'Rename chat: ' + c.title);
      ren.appendChild(pencil());
      ren.addEventListener('click', () => edit(c, row));

      row.dataset.id = String(c.id);
      row.append(link, ren, del);
      list.appendChild(row);
    });
  }

  function pencil() {
    const NS = 'http://www.w3.org/2000/svg';
    const v = document.createElementNS(NS, 'svg');
    v.setAttribute('viewBox', '0 0 24 24');
    v.setAttribute('aria-hidden', 'true');
    const p = document.createElementNS(NS, 'path');
    p.setAttribute('d', 'M4 20l1-5L16 4l4 4L9 19zM13.5 6.5l4 4');
    p.setAttribute('fill', 'none');
    p.setAttribute('stroke', 'currentColor');
    p.setAttribute('stroke-width', '2');
    p.setAttribute('stroke-linejoin', 'round');
    v.appendChild(p);
    return v;
  }

  /** Turns one row into a text box. Enter or clicking away saves, Esc cancels. */
  function edit(c, row) {
    const input = el('input', 'conv-edit');
    input.maxLength = 60;
    input.value = c.title;
    input.setAttribute('aria-label', 'New name for this chat');
    row.replaceChildren(input);
    editing = true;
    input.focus();
    input.select();
    let done = false;
    async function finish(save) {
      if (done) return;
      done = true;
      editing = false;
      const t = input.value.replace(/\s+/g, ' ').trim();
      if (save && t && t !== c.title) {
        try {
          const r = await api.put('/api/conversations/' + c.id + '/title', { title: t });
          c.title = r.title;
          App.toast('Chat renamed');
        } catch (e) { App.fail(e); }
      }
      refresh();
    }
    input.addEventListener('keydown', (e) => {
      if (e.key === 'Enter') { e.preventDefault(); finish(true); }
      if (e.key === 'Escape') { e.stopPropagation(); finish(false); }
    });
    input.addEventListener('blur', () => finish(true));
  }

  async function refresh() {
    try {
      items = await api.get('/api/conversations');
      render();
    } catch (e) {
      App.fail(e);
    }
  }

  async function remove(c) {
    const ok = await App.confirm({
      title: 'Delete this conversation?',
      text: '\u201c' + c.title + '\u201d will be permanently deleted, together with anything ' +
            c.characterName + ' learned about you from it. This cannot be undone.',
      okLabel: 'Delete permanently',
    });
    if (!ok) return;
    try {
      await api.del('/api/conversations/' + c.id);
      if (activeId === c.id) window.location.hash = '#/';
      App.toast('Conversation deleted');
    } catch (e) {
      if (e.status !== 404) { App.fail(e); return; }   // 404 = already gone; just refresh the list
    }
    refresh();
  }

  function init(me) {
    $('#profile-name').textContent = me.username;
    const av = $('#profile-avatar');
    av.replaceChildren();
    if (me.avatarUrl) {
      const img = el('img');
      img.src = me.avatarUrl;
      img.alt = '';
      av.appendChild(img);
    } else {
      av.textContent = me.username.charAt(0).toUpperCase();
    }
    if (me.role === 'ADMIN') $('#admin-link').classList.remove('hidden');

    $('#logout').addEventListener('click', async () => {
      try { await api.post('/api/auth/logout'); } finally { window.location.replace('/'); }
    });

    $('#new-chat').addEventListener('click', () => {
      const atHome = window.location.hash === '' || window.location.hash === '#/';
      if (atHome) {
        $('#search').focus();
        $('#view-home').scrollTo({ top: 0, behavior: 'smooth' });
      } else {
        window.location.hash = '#/';
      }
      document.body.classList.remove('nav-open');
    });
  }

  App.sidebar = {
    init,
    refresh,
    /** Used by the Rename button in the chat header. */
    rename(id) {
      const row = $('#conv-list .conv[data-id="' + Number(id) + '"]');
      const c = items.find((x) => x.id === id);
      if (!row || !c) return;
      document.body.classList.add('nav-open');
      row.scrollIntoView({ block: 'nearest' });
      edit(c, row);
    },
    setActive(id) { activeId = id; render(); },
  };
})();