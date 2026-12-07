api.get('/api/auth/me')
  .then(() => window.location.replace('/app.html'))
  .catch(() => window.location.replace('/login.html'));