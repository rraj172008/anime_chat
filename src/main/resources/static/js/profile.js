/* Profile page: picture, details, password. */
(function () {
  'use strict';

  const $ = (s) => document.querySelector(s);
  const MAX_IMAGE = 2 * 1024 * 1024;

  const profileForm = $('#profile-form');
  const pwForm = $('#pw-form');
  let profile = null;
  let toastTimer;

  // ---------- helpers ----------

  function toast(msg, isErr) {
    const t = $('#toast');
    t.textContent = msg;
    t.classList.toggle('err', Boolean(isErr));
    t.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => t.classList.remove('show'), 3200);
  }

  function fail(err) {
    if (err && err.status === 401) { window.location.replace('/login.html'); return; }
    toast((err && err.message) || 'Something went wrong', true);
  }

  function csrf() {
    const m = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
    return m ? decodeURIComponent(m[1]) : '';
  }

  function setFieldError(form, name, msg) {
    const slot = form.querySelector('[data-error-for="' + name + '"]');
    const input = form.elements[name];
    if (slot) slot.textContent = msg || '';
    if (input) input.classList.toggle('invalid', Boolean(msg));
  }

  function clearErrors(form, box) {
    box.classList.add('hidden');
    box.textContent = '';
    Array.from(form.elements).forEach((el) => { if (el.name) setFieldError(form, el.name, ''); });
  }

  function showFormError(box, msg) {
    box.textContent = msg;
    box.classList.remove('hidden');
  }

  /** Puts server-side field messages under the right inputs; anything else goes to the form banner. */
  function applyServerError(form, box, err) {
    if (err.status === 401) { fail(err); return; }
    if (err.fields && Object.keys(err.fields).length) {
      Object.entries(err.fields).forEach(([k, m]) => setFieldError(form, k, m));
      showFormError(box, err.message);
    } else {
      showFormError(box, err.message);
    }
  }

  // ---------- picture ----------

  function renderAvatar() {
    const box = $('#pf-avatar');
    box.replaceChildren();
    if (profile.avatarUrl) {
      const img = document.createElement('img');
      img.src = profile.avatarUrl;
      img.alt = '';
      box.appendChild(img);
    } else {
      box.textContent = (profile.username || '?').charAt(0).toUpperCase();
    }
    $('#pf-remove').disabled = !profile.avatarUrl;
  }

  $('#pf-upload').addEventListener('click', () => $('#pf-file').click());

  /** Shrinks big phone photos (and converts WebP etc.) to a JPEG the server accepts. */
  async function prepare(file) {
    const okType = file.type === 'image/jpeg' || file.type === 'image/png';
    if (okType && file.size <= 1.5 * 1024 * 1024) return file;
    let bmp;
    try { bmp = await createImageBitmap(file); }
    catch (_) { throw new Error('That file could not be read as an image'); }
    if (bmp.width < 128 || bmp.height < 128) throw new Error('Image must be at least 128 x 128 pixels');
    const scale = Math.min(1, 1024 / Math.max(bmp.width, bmp.height));
    const c = document.createElement('canvas');
    c.width = Math.round(bmp.width * scale);
    c.height = Math.round(bmp.height * scale);
    const g = c.getContext('2d');
    g.fillStyle = '#fff';
    g.fillRect(0, 0, c.width, c.height);
    g.drawImage(bmp, 0, 0, c.width, c.height);
    const blob = await new Promise((r) => c.toBlob(r, 'image/jpeg', 0.9));
    if (!blob) throw new Error('Could not process that image');
    return new File([blob], 'avatar.jpg', { type: 'image/jpeg' });
  }

  $('#pf-file').addEventListener('change', async (e) => {
    let file = e.target.files[0];
    e.target.value = '';
    if (!file) return;
    const btn = $('#pf-upload');
    btn.disabled = true;
    try {
      file = await prepare(file);
      if (file.size > MAX_IMAGE) throw new Error('Image must be 2 MB or smaller');
      const fd = new FormData();
      fd.append('file', file);
      const res = await fetch('/api/profile/avatar', {
        method: 'POST', credentials: 'same-origin', headers: { 'X-XSRF-TOKEN': csrf() }, body: fd,
      });
      const data = await res.json().catch(() => null);
      if (!res.ok) throw new api.ApiError(res.status, (data && data.error) || 'Upload failed');
      profile = data;
      renderAvatar();
      toast('Picture updated');
    } catch (err) { fail(err); }
    finally { btn.disabled = false; }
  });

  $('#pf-remove').addEventListener('click', async () => {
    try {
      profile = await api.del('/api/profile/avatar');
      renderAvatar();
      toast('Picture removed');
    } catch (err) { fail(err); }
  });

  // ---------- details ----------

  function fillForm() {
    profileForm.elements.username.value = profile.username || '';
    profileForm.elements.email.value = profile.email || '';
    profileForm.elements.dateOfBirth.value = profile.dateOfBirth || '';
    profileForm.elements.phone.value = profile.phone || '';
    profileForm.elements.currentPassword.value = '';
    $('#pf-current-wrap').classList.add('hidden');
  }

  // Changing the email asks for the current password.
  profileForm.elements.email.addEventListener('input', () => {
    const changed = profileForm.elements.email.value.trim().toLowerCase() !== (profile ? profile.email : '');
    $('#pf-current-wrap').classList.toggle('hidden', !changed);
  });
  Array.from(profileForm.elements).forEach((el) => {
    if (el.name) el.addEventListener('input', () => setFieldError(profileForm, el.name, ''));
  });

  profileForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const box = $('#profile-error');
    clearErrors(profileForm, box);

    const f = profileForm.elements;
    const body = {
      username: f.username.value.trim(),
      email: f.email.value.trim(),
      dateOfBirth: f.dateOfBirth.value || null,
      phone: f.phone.value.trim() || null,
      currentPassword: f.currentPassword.value || null,
    };

    let ok = true;
    if (!/^[A-Za-z0-9_]{3,30}$/.test(body.username)) { setFieldError(profileForm, 'username', 'Username must be 3-30 letters, numbers or underscores'); ok = false; }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(body.email)) { setFieldError(profileForm, 'email', 'Enter a valid email address'); ok = false; }
    if (body.dateOfBirth && body.dateOfBirth > new Date().toISOString().slice(0, 10)) { setFieldError(profileForm, 'dateOfBirth', 'Date of birth must be in the past'); ok = false; }
    if (body.phone && !/^\+?[0-9 ()\-]{7,20}$/.test(body.phone)) { setFieldError(profileForm, 'phone', 'Enter a valid phone number'); ok = false; }
    if (body.email.toLowerCase() !== profile.email && !body.currentPassword) { setFieldError(profileForm, 'currentPassword', 'Enter your current password to change your email'); ok = false; }
    if (!ok) return;

    const btn = $('#pf-save');
    btn.disabled = true;
    try {
      profile = await api.put('/api/profile', body);
      fillForm();
      renderAvatar();
      toast('Profile saved');
    } catch (err) {
      applyServerError(profileForm, box, err);
    } finally {
      btn.disabled = false;
    }
  });

  // ---------- password ----------

  Array.from(pwForm.elements).forEach((el) => {
    if (el.name) el.addEventListener('input', () => setFieldError(pwForm, el.name, ''));
  });

  pwForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const box = $('#pw-error');
    clearErrors(pwForm, box);

    const f = pwForm.elements;
    const cur = f.currentPassword.value;
    const next = f.newPassword.value;
    let ok = true;
    if (!cur) { setFieldError(pwForm, 'currentPassword', 'Current password is required'); ok = false; }
    if (next.length < 8 || next.length > 72) { setFieldError(pwForm, 'newPassword', 'Password must be 8-72 characters'); ok = false; }
    else if (!/^[\x20-\x7E]*$/.test(next)) { setFieldError(pwForm, 'newPassword', 'Password may only contain standard keyboard characters'); ok = false; }
    if (next !== f.confirm.value) { setFieldError(pwForm, 'confirm', 'The two passwords do not match'); ok = false; }
    if (!ok) return;

    const btn = $('#pw-save');
    btn.disabled = true;
    try {
      await api.post('/api/profile/password', { currentPassword: cur, newPassword: next });
      pwForm.reset();
      toast('Password changed');
    } catch (err) {
      applyServerError(pwForm, box, err);
    } finally {
      btn.disabled = false;
    }
  });

  // ---------- page chrome ----------

  $('#logout').addEventListener('click', async () => {
    try { await api.post('/api/auth/logout'); } finally { window.location.replace('/login.html'); }
  });

  // ---------- start ----------

  $('#pf-dob').max = new Date().toISOString().slice(0, 10);

  api.get('/api/profile')
    .then((p) => { profile = p; fillForm(); renderAvatar(); })
    .catch((err) => {
      if (err.status === 401) window.location.replace('/login.html');
      else fail(err);
    });
})();