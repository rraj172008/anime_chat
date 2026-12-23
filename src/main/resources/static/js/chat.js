(function () {
  'use strict';

  const App = window.App;
  const { $, el } = App;

  const MAX = 2000;
  const PAGE = 50;
  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  let built = false;
  const ui = {};
  let token = 0;                 // changes on every open/close; stale async results are ignored
  let st = fresh();

  function fresh() {
    return { id: null, conv: null, messages: [], hasMore: false, sending: false, voice: false };
  }

  // ------------------------------------------------------------------ build (once)

  function build() {
    if (built) return;
    built = true;

    const root = $('#view-chat');
    root.replaceChildren();
    ui.wrap = el('div', 'chat-wrap');
    const main = el('div', 'chat-main');

    // header
    const head = el('header', 'chat-head');
    ui.headAvatar = el('div');
    ui.headName = el('strong');
    ui.headSub = el('small');
    const headText = el('div', 'chat-head-text');
    headText.append(ui.headName, ui.headSub);
    ui.renBtn = el('button', 'btn btn-sm rename-btn', 'Rename');
    ui.renBtn.type = 'button';
    ui.renBtn.addEventListener('click', () => { if (st.id) App.sidebar.rename(st.id); });
    ui.infoBtn = el('button', 'btn btn-sm', 'About');
    ui.infoBtn.type = 'button';
    ui.infoBtn.setAttribute('aria-expanded', 'false');
    ui.voiceBtn = el('button');
    head.append(ui.headAvatar, headText, ui.voiceBtn, ui.renBtn, ui.infoBtn);

    // messages
    ui.scroll = el('div', 'msg-scroll');
    const col = el('div', 'msg-col');
    ui.loadMore = el('button', 'btn btn-sm load-more hidden', 'Load earlier messages');
    ui.loadMore.type = 'button';
    ui.list = el('div', 'msg-list');
    ui.list.setAttribute('role', 'log');
    col.append(ui.loadMore, ui.list);
    ui.scroll.appendChild(col);

    // composer
    const composer = el('div', 'composer');
    const inner = el('div', 'composer-inner');

    ui.retry = el('div', 'retry-bar hidden');
    ui.retryText = el('span');
    ui.retryBtn = el('button', 'btn btn-sm', 'Retry');
    ui.retryBtn.type = 'button';
    ui.retry.append(ui.retryText, ui.retryBtn);

    ui.notice = el('div', 'composer-notice hidden');

    const box = el('div', 'composer-box');
    ui.input = el('textarea');
    ui.input.rows = 1;
    ui.input.maxLength = MAX;
    ui.input.setAttribute('aria-label', 'Message');
    ui.mic = el('button', 'icon-btn mic-btn');
    ui.mic.type = 'button';
    ui.send = el('button', 'btn btn-primary', 'Send');
    ui.send.type = 'button';
    box.append(ui.input, ui.mic, ui.send);

    const meta = el('div', 'composer-meta');
    ui.counter = el('span');
    meta.append(el('span', 'composer-hint', 'Enter to send, Shift+Enter for a new line'), ui.counter);

    inner.append(ui.retry, ui.notice, box, meta);
    composer.appendChild(inner);

    main.append(head, ui.scroll, composer);

    // info panel
    ui.info = el('aside', 'info-panel');
    ui.info.setAttribute('aria-label', 'Character information');

    ui.wrap.append(main, ui.info);
    root.appendChild(ui.wrap);

    if (window.matchMedia('(min-width: 1200px)').matches) setInfo(true);

    // events
    App.voice.bind({ mic: ui.mic, toggle: ui.voiceBtn, input: ui.input, send });
    ui.infoBtn.addEventListener('click', () => setInfo(!ui.wrap.classList.contains('info-open')));
    ui.send.addEventListener('click', send);
    ui.retryBtn.addEventListener('click', retryNow);
    ui.loadMore.addEventListener('click', loadEarlier);
    ui.input.addEventListener('input', () => { autoresize(); updateCounter(); });
    ui.input.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
        e.preventDefault();
        send();
      }
    });
  }

  function setInfo(open) {
    ui.wrap.classList.toggle('info-open', open);
    ui.infoBtn.setAttribute('aria-expanded', String(open));
  }

  // ------------------------------------------------------------------ open / close

  async function open(id) {
    build();
    const my = ++token;
    st = fresh();
    st.id = id;

    ui.list.replaceChildren(el('div', 'chat-loading', 'Loading conversation...'));
    ui.loadMore.classList.add('hidden');
    ui.notice.classList.add('hidden');
    hideRetry();
    ui.input.value = '';
    autoresize();
    updateCounter();
    ui.input.disabled = true;
    ui.send.disabled = true;
    ui.mic.disabled = true;
    App.voice.reset();
    ui.send.textContent = 'Send';
    ui.headName.textContent = '';
    ui.headSub.textContent = '';
    ui.headAvatar.replaceChildren();
    ui.info.replaceChildren();

    try {
      await fetchState(my);
    } catch (e) {
      if (my !== token) return;
      if (e.status === 404) {
        App.toast('Conversation not found', true);
        window.location.hash = '#/';
        App.sidebar.refresh();
      } else {
        App.fail(e);
        ui.list.replaceChildren(el('div', 'chat-loading', 'Could not load this conversation.'));
      }
      return;
    }
    if (my !== token) return;

    renderHeader();
    renderAll();
    applyAvailability();
    scrollBottom(false);
    if (lastMessage() && lastMessage().role === 'USER') showRetry('The last message did not get a reply.');
    if (!ui.input.disabled && window.matchMedia('(pointer: fine)').matches) ui.input.focus();
    loadInfo(my);
  }

  function close() {
    token++;
    st = fresh();
    App.voice.reset();
  }

  /** Loads the conversation and its latest messages into `st`. Throws on failure. */
  async function fetchState(my) {
    const id = st.id;
    const [conv, page] = await Promise.all([
      api.get('/api/conversations/' + id),
      api.get('/api/conversations/' + id + '/messages?limit=' + PAGE),
    ]);
    if (my !== token) return;
    st.conv = conv;
    st.messages = page.messages;
    st.hasMore = page.hasMore;
  }

  /** Re-syncs with the server after an uncertain failure. */
  async function reload(my) {
    try {
      await fetchState(my);
      if (my !== token) return false;
      renderAll();
      applyAvailability();
      scrollBottom(false);
      return true;
    } catch (e) {
      if (my === token) App.fail(e);
      return false;
    }
  }

  // ------------------------------------------------------------------ rendering

  function lastMessage() { return st.messages[st.messages.length - 1]; }

  function renderHeader() {
    ui.headAvatar.replaceChildren(App.avatar(st.conv.characterName, st.conv.characterImageUrl));
    ui.headName.textContent = st.conv.characterName;
    ui.input.placeholder = window.matchMedia('(max-width: 520px)').matches
      ? 'Message...' : 'Message ' + st.conv.characterName + '...';
  }

  function renderAll() {
    ui.list.replaceChildren();
    hideTyping();
    if (!st.messages.length) ui.list.appendChild(intro());
    else st.messages.forEach((m) => ui.list.appendChild(msgNode(m)));
    ui.loadMore.classList.toggle('hidden', !st.hasMore);
  }

  function intro() {
    const box = el('div', 'chat-intro');
    box.append(
      App.avatar(st.conv.characterName, st.conv.characterImageUrl, 'lg'),
      el('h2', null, 'Say hello to ' + st.conv.characterName),
      el('p', null, 'This is the start of your conversation.'));
    return box;
  }

  function fmtTime(iso) {
    const d = new Date(iso);
    return isNaN(d) ? '' : d.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
  }

  function msgNode(m) {
    const isUser = m.role === 'USER';
    const row = el('div', 'msg ' + (isUser ? 'user' : 'char'));
    if (!isUser) row.appendChild(App.avatar(st.conv.characterName, st.conv.characterImageUrl, 'sm'));
    const body = el('div', 'msg-body');
    body.append(el('div', 'bubble', m.content), el('div', 'msg-time', fmtTime(m.createdAt)));
    if (!isUser && m.id != null) {
      row.dataset.mid = String(m.id);
      if (st.voice) body.appendChild(App.voice.speakerButton(m.id));
    }
    row.appendChild(body);
    return row;
  }

  function appendMsg(m) {
    const old = ui.list.querySelector('.chat-intro');
    if (old) old.remove();
    const node = msgNode(m);
    ui.list.appendChild(node);
    st.messages.push(m);
    return node;
  }

  function discard(node, msg) {
    node.remove();
    st.messages = st.messages.filter((x) => x !== msg);
    if (!st.messages.length) renderAll();
  }

  function showTyping() {
    hideTyping();
    const row = el('div', 'msg char');
    row.setAttribute('aria-hidden', 'true');
    row.appendChild(App.avatar(st.conv.characterName, st.conv.characterImageUrl, 'sm'));
    const bubble = el('div', 'bubble');
    const dots = el('span', 'typing');
    dots.append(el('i'), el('i'), el('i'));
    bubble.appendChild(dots);
    row.appendChild(bubble);
    ui.list.appendChild(row);
    ui.typing = row;
    ui.wrap.classList.add('thinking');
  }

  function hideTyping() {
    ui.wrap.classList.remove('thinking');
    if (ui.typing) { ui.typing.remove(); ui.typing = null; }
  }

  function scrollBottom(smooth) {
    requestAnimationFrame(() => {
      ui.scroll.scrollTo({ top: ui.scroll.scrollHeight, behavior: smooth && !reduceMotion ? 'smooth' : 'instant' });
    });
  }

  function autoresize() {
    ui.input.style.height = 'auto';
    ui.input.style.height = Math.min(ui.input.scrollHeight, 160) + 'px';
  }

  function updateCounter() {
    const n = ui.input.value.length;
    ui.counter.textContent = n >= 1500 ? n + ' / ' + MAX : '';
  }

  function setSending(b) {
    st.sending = b;
    ui.send.disabled = b || !st.conv || !st.conv.characterAvailable;
    ui.mic.disabled = ui.send.disabled;
    ui.send.textContent = b ? 'Sending' : 'Send';
  }

  function applyAvailability() {
    const ok = st.conv.characterAvailable;
    ui.input.disabled = !ok;
    ui.send.disabled = !ok || st.sending;
    ui.mic.disabled = ui.send.disabled;
    ui.notice.classList.toggle('hidden', ok);
    ui.notice.textContent = ok ? '' :
      'This character is no longer available, so this conversation is read-only. You can start a new chat with another character.';
    if (!ok) ui.input.placeholder = 'This conversation is read-only';
  }

  function showRetry(text) {
    ui.retryText.textContent = text || 'The last message did not get a reply.';
    ui.retry.classList.remove('hidden');
  }

  function hideRetry() { ui.retry.classList.add('hidden'); }

  function restore(text) {
    if (!ui.input.value) {
      ui.input.value = text;
      autoresize();
      updateCounter();
    }
  }

  // ------------------------------------------------------------------ sending

  function gone() {
    App.toast('This conversation no longer exists', true);
    window.location.hash = '#/';
    App.sidebar.refresh();
  }

    /** Called after a reply is saved: refresh the sidebar and tell the memory panel to look for new facts. */
  function replied() {
    App.sidebar.refresh();
    document.dispatchEvent(new CustomEvent('chat:replied'));
  }

  async function send() {
    if (st.sending || ui.input.disabled) return;
    const text = ui.input.value.trim();
    if (!text) return;

    const my = token;
    hideRetry();
    const msg = { id: null, role: 'USER', content: text, createdAt: new Date().toISOString() };
    const node = appendMsg(msg);
    ui.input.value = '';
    autoresize();
    updateCounter();
    setSending(true);
    showTyping();
    scrollBottom(true);

    try {
      const res = await api.post('/api/conversations/' + st.id + '/messages', { content: text });
      if (my !== token) return;
      hideTyping();
      msg.id = res.userMessage.id;
      appendMsg(res.reply);
      scrollBottom(true);
      App.voice.onReply(res.reply, st.voice);
      replied();              // new title and ordering
    } catch (e) {
      if (my !== token) return;
      hideTyping();
      await onSendError(my, e, text, node, msg);
    } finally {
      if (my === token) setSending(false);
    }
  }

  async function onSendError(my, e, text, node, msg) {
    if (e.status === 401) { App.fail(e); return; }
    if (e.status === 404) { gone(); return; }

    // Rejected before anything was saved: put the text back.
    if (e.status === 400 || e.status === 429) {
      discard(node, msg);
      restore(text);
      App.toast(e.message, true);
      return;
    }
    if (e.status === 409) {
      App.toast(e.message, true);
      await reload(my);
      if (my === token) restore(text);
      return;
    }

    // 503, network failure or anything unexpected: ask the server what actually happened.
    const ok = await reload(my);
    if (!ok || my !== token) return;
    const last = lastMessage();
    const prev = st.messages[st.messages.length - 2];
    if (last && last.role === 'USER' && last.content === text) {
      showRetry(e.message);                                  // saved, no reply yet
    } else if (last && last.role === 'CHARACTER' && prev && prev.role === 'USER' && prev.content === text) {
      App.sidebar.refresh();                                 // it actually went through
    } else {
      restore(text);                                         // never saved
      App.toast(e.message, true);
    }
  }

  async function retryNow() {
    if (st.sending) return;
    const my = token;
    hideRetry();
    setSending(true);
    showTyping();
    scrollBottom(true);
    try {
      const res = await api.post('/api/conversations/' + st.id + '/retry');
      if (my !== token) return;
      hideTyping();
      appendMsg(res.reply);
      scrollBottom(true);
      App.voice.onReply(res.reply, st.voice);
      replied();
    } catch (e) {
      if (my !== token) return;
      hideTyping();
      if (e.status === 401) { App.fail(e); return; }
      if (e.status === 404) { gone(); return; }
      if (e.status === 409) { App.toast(e.message, true); await reload(my); return; }
      showRetry(e.message);
    } finally {
      if (my === token) setSending(false);
    }
  }

  // ------------------------------------------------------------------ older messages

  async function loadEarlier() {
    const first = st.messages.find((m) => m.id != null);
    if (!first) return;
    const my = token;
    ui.loadMore.disabled = true;
    try {
      const page = await api.get('/api/conversations/' + st.id + '/messages?before=' + first.id + '&limit=' + PAGE);
      if (my !== token) return;
      const oldHeight = ui.scroll.scrollHeight;
      const oldTop = ui.scroll.scrollTop;
      const frag = document.createDocumentFragment();
      page.messages.forEach((m) => frag.appendChild(msgNode(m)));
      ui.list.prepend(frag);
      st.messages = page.messages.concat(st.messages);
      st.hasMore = page.hasMore;
      ui.loadMore.classList.toggle('hidden', !page.hasMore);
      ui.scroll.scrollTop = oldTop + (ui.scroll.scrollHeight - oldHeight);   // keep the view where it was
    } catch (e) {
      App.fail(e);
    } finally {
      ui.loadMore.disabled = false;
    }
  }

  // ------------------------------------------------------------------ info panel

  async function loadInfo(my) {
    const conv = st.conv;
    let detail = null;
    try {
      detail = await api.get('/api/characters/' + conv.characterId);
    } catch (e) { /* hidden or removed character: show what we have */ }
    if (my !== token) return;
    st.voice = Boolean(detail && detail.voiceEnabled);
    App.voice.setAvailable(st.voice);
    addSpeakers();
    renderInfo(conv, detail);
    document.dispatchEvent(new CustomEvent('chat:opened', { detail: { conversation: conv } }));
  }

  /** Adds a play button to character messages that were drawn before we knew the character has a voice. */
  function addSpeakers() {
    if (!st.voice) return;
    ui.list.querySelectorAll('.msg.char[data-mid]').forEach((row) => {
      if (row.querySelector('.speak-btn')) return;
      row.querySelector('.msg-body').appendChild(App.voice.speakerButton(row.dataset.mid));
    });
  }

  function section(title, text) {
    ui.info.append(el('h4', null, title), el('p', 'info-text', text));
  }

  function renderInfo(conv, d) {
    ui.info.replaceChildren();

    const close = el('button', 'btn btn-sm info-close', 'Close');
    close.type = 'button';
    close.addEventListener('click', () => setInfo(false));
    ui.info.appendChild(close);

    const top = el('div', 'info-top');
    top.append(App.avatar(conv.characterName, conv.characterImageUrl, 'lg'), el('h3', null, conv.characterName));
    if (d) top.append(el('div', 'info-sub', d.animeTitle), el('p', 'info-desc', d.shortDescription));
    ui.info.appendChild(top);

    if (d) {
      section('Personality', d.personalityTraits);
      section('Background', d.background);
      section('Speaking style', d.speakingStyle);
      ui.headSub.textContent = d.animeTitle;
    } else {
      ui.info.appendChild(el('p', 'info-desc', 'Details are not available for this character anymore.'));
    }

    const slot = el('div', 'memory-slot');
    slot.id = 'memory-slot';              // Part 4B fills this in
    ui.info.appendChild(slot);
  }

  App.chat = { open, close, current: () => st.conv };
})();