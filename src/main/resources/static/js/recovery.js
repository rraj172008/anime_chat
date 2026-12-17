/* Forgot-password and reset-password forms. */
(function () {
  'use strict';

  const form = document.getElementById('recovery-form');
  if (!form) return;

  const mode = form.dataset.mode;                  // forgot | reset
  const formError = document.getElementById('form-error');
  const done = document.getElementById('done');
  const btn = document.getElementById('submit-btn');

  function setFieldError(name, message) {
    const input = form.elements[name];
    const slot = form.querySelector('[data-error-for="' + name + '"]');
    if (slot) slot.textContent = message || '';
    if (input) input.classList.toggle('invalid', Boolean(message));
  }

  function clearErrors() {
    formError.classList.add('hidden');
    formError.textContent = '';
    ['email', 'password', 'confirm'].forEach((n) => setFieldError(n, ''));
  }

  function showError(msg) {
    formError.textContent = msg;
    formError.classList.remove('hidden');
  }

  function finish(msg) {
    form.classList.add('hidden');
    done.textContent = msg;
    done.classList.remove('hidden');
  }

  Array.from(form.elements).forEach((el) => {
    if (el.name) el.addEventListener('input', () => setFieldError(el.name, ''));
  });

  document.querySelectorAll('.toggle-pw').forEach((b) => {
    b.addEventListener('click', () => {
      const input = form.elements.password;
      const show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      if (form.elements.confirm) form.elements.confirm.type = input.type;
      b.textContent = show ? 'Hide' : 'Show';
    });
  });

  // ---- reset mode: the token travels in the URL fragment, which is never sent to the server ----
  let token = '';
  if (mode === 'reset') {
    const m = window.location.hash.match(/[#&]token=([A-Za-z0-9_-]+)/);
    token = m ? m[1] : '';
    if (window.history.replaceState) window.history.replaceState(null, '', window.location.pathname);
    if (!token) {
      form.classList.add('hidden');
      showError('This reset link is incomplete. Please request a new one.');
      formError.classList.remove('hidden');
      form.parentNode.insertBefore(formError, form);
      const back = document.getElementById('back-link');
      back.href = '/forgot-password.html';
      back.textContent = 'Request a new link';
    }
  }

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    clearErrors();

    let payload;
    let url;
    if (mode === 'forgot') {
      const email = form.elements.email.value.trim();
      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || email.length > 254) {
        setFieldError('email', 'Enter a valid email address');
        return;
      }
      url = '/api/auth/forgot-password';
      payload = { email };
    } else {
      const pw = form.elements.password.value;
      const again = form.elements.confirm.value;
      let ok = true;
      if (pw.length < 8 || pw.length > 72) { setFieldError('password', 'Password must be 8-72 characters'); ok = false; }
      else if (!/^[\x20-\x7E]*$/.test(pw)) { setFieldError('password', 'Password may only contain standard keyboard characters'); ok = false; }
      if (pw !== again) { setFieldError('confirm', 'The two passwords do not match'); ok = false; }
      if (!ok) return;
      url = '/api/auth/reset-password';
      payload = { token, password: pw };
    }

    btn.disabled = true;
    const label = btn.textContent;
    btn.textContent = 'Please wait...';
    try {
      const res = await api.post(url, payload);
      if (mode === 'forgot') {
        finish((res && res.message) ||
          'If an account exists for that email, a reset link is on its way. It works for 30 minutes.');
      } else {
        finish('Your password has been changed. You can log in with it now.');
        const back = document.getElementById('back-link');
        back.textContent = 'Go to log in';
        back.className = 'btn btn-primary';
      }
    } catch (err) {
      if (err.fields && Object.keys(err.fields).length) {
        Object.entries(err.fields).forEach(([n, m]) => setFieldError(n === 'token' ? 'password' : n, m));
      } else if (err.status === 429) {
        showError('Too many attempts. Please wait a while and try again.');
      } else {
        showError(err.message);
      }
      btn.disabled = false;
      btn.textContent = label;
    }
  });
})();
