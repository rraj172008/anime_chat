(function () {
  'use strict';

  const App = (window.App = window.App || {});

  App.$ = (sel, root) => (root || document).querySelector(sel);

  /** Creates an element. Text always goes through textContent, never innerHTML. */
  App.el = function (tag, cls, text) {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text !== undefined) e.textContent = text;
    return e;
  };

  App.avatar = function (name, imageUrl, size) {
    const a = App.el('div', 'avatar' + (size ? ' ' + size : ''));
    if (imageUrl) {
      const img = App.el('img');
      img.src = imageUrl;
      img.alt = '';
      a.appendChild(img);
    } else {
      a.textContent = (name || '?').charAt(0).toUpperCase();
    }
    return a;
  };

  let toastTimer;
  App.toast = function (msg, isErr) {
    const t = App.$('#toast');
    t.textContent = msg;
    t.classList.toggle('err', Boolean(isErr));
    t.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => t.classList.remove('show'), 3500);
  };

  /** Central error handling: an expired session goes to the login page, anything else becomes a toast. */
  App.fail = function (err) {
    if (err && err.status === 401) {
      window.location.replace('/login.html');
      return;
    }
    App.toast((err && err.message) || 'Something went wrong', true);
  };

  /** Resolves true only if the user presses the confirm button. Esc and Cancel resolve false. */
  App.confirm = function (opts) {
    return new Promise((resolve) => {
      const d = App.$('#dlg');
      App.$('#dlg-title').textContent = opts.title;
      App.$('#dlg-text').textContent = opts.text;
      App.$('#dlg-ok').textContent = opts.okLabel || 'Confirm';
      d.returnValue = '';
      d.addEventListener('close', () => resolve(d.returnValue === 'ok'), { once: true });
      d.showModal();
    });
  };
})();