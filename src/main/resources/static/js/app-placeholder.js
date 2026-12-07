api.get('/api/auth/me').then((me) => {
  document.getElementById('hello').textContent = 'Hello, ' + me.username + ' (' + me.role + ')';
}).catch(() => window.location.replace('/login.html'));

document.getElementById('logout').addEventListener('click', async () => {
  try { await api.post('/api/auth/logout'); } finally { window.location.replace('/login.html'); }
});