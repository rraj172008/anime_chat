(function () {
  'use strict';

  const form = document.getElementById('auth-form');
  if (!form) return;

  const mode = form.dataset.mode; // login | register | admin
  const ENDPOINT = { login: '/api/auth/login', register: '/api/auth/register', admin: '/api/auth/admin-login' };
  const NEXT = { login: '/app.html', register: '/app.html', admin: '/admin/index.html' };

  const formError = document.getElementById('form-error');
  const submitBtn = document.getElementById('submit-btn');

  // Client-side checks mirror the server rules. The server remains the authority.
  const validators = {
    username: (v) => (/^[A-Za-z0-9_]{3,30}$/.test(v) ? '' : 'Username must be 3-30 letters, numbers or underscores'),
    email: (v) => (/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v) && v.length <= 254 ? '' : 'Enter a valid email address'),
    password: (v) => {
      if (mode !== 'register') return v ? '' : 'Password is required';
      if (v.length < 8 || v.length > 72) return 'Password must be 8-72 characters';
      if (!/^[\x20-\x7E]*$/.test(v)) return 'Password may only contain standard keyboard characters';
      return '';
    },
  };

  function setFieldError(name, message) {
    const input = form.elements[name];
    const slot = form.querySelector('[data-error-for="' + name + '"]');
    if (!input || !slot) return;
    slot.textContent = message || '';
    input.classList.toggle('invalid', Boolean(message));
  }

  function clearErrors() {
    formError.classList.add('hidden');
    formError.textContent = '';
    ['username', 'email', 'password'].forEach((n) => setFieldError(n, ''));
  }

  function showFormError(message) {
    formError.textContent = message;
    formError.classList.remove('hidden');
  }

  function values() {
    const v = {};
    ['username', 'email', 'password'].forEach((n) => {
      if (form.elements[n]) v[n] = form.elements[n].value;
    });
    if (v.username !== undefined) v.username = v.username.trim();
    if (v.email !== undefined) v.email = v.email.trim();
    return v;
  }

  // Validate a field when the user leaves it
  Object.keys(validators).forEach((name) => {
    const input = form.elements[name];
    if (!input) return;
    input.addEventListener('blur', () => setFieldError(name, validators[name](input.value.trim ? (name === 'password' ? input.value : input.value.trim()) : input.value)));
    input.addEventListener('input', () => setFieldError(name, ''));
  });

  // Show / hide password
  document.querySelectorAll('.toggle-pw').forEach((btn) => {
    btn.addEventListener('click', () => {
      const input = form.elements.password;
      const show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      btn.textContent = show ? 'Hide' : 'Show';
    });
  });

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    clearErrors();

    const v = values();
    let ok = true;
    Object.keys(v).forEach((name) => {
      const msg = validators[name](v[name]);
      if (msg) { setFieldError(name, msg); ok = false; }
    });
    if (!ok) return;

    submitBtn.disabled = true;
    const label = submitBtn.textContent;
    submitBtn.textContent = 'Please wait...';

    try {
      const payload = mode === 'register'
        ? { username: v.username, email: v.email, password: v.password }
        : { email: v.email, password: v.password };
      await api.post(ENDPOINT[mode], payload);
      window.location.replace(NEXT[mode]);
    } catch (err) {
      if (err.fields && Object.keys(err.fields).length) {
        Object.entries(err.fields).forEach(([n, m]) => setFieldError(n, m));
      } else if (err.status === 429) {
        showFormError('Too many attempts. Please wait a moment and try again.');
      } else {
        showFormError(err.message);
      }
      submitBtn.disabled = false;
      submitBtn.textContent = label;
    }
  });

  // Already signed in? Skip the form.
  api.get('/api/auth/me').then((me) => {
    if (mode === 'admin') {
      if (me.role === 'ADMIN') window.location.replace(NEXT.admin);
    } else {
      window.location.replace(NEXT[mode]);
    }
  }).catch(() => { /* not signed in: stay on the form */ });
})();