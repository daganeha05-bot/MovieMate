/* ============================================================
   MovieMate — Login & Registration Controller
   ============================================================ */

(async function () {
  MovieMateUI.renderFooter();
  const existingUser = await MovieMateUI.renderNavbar('');

  const params = new URLSearchParams(window.location.search);
  const rawRedirect = params.get('redirect') || 'index.html';
  // Prevent open redirect: only allow relative internal paths
  const safeRedirect = rawRedirect.startsWith('/') || (!rawRedirect.includes('://') && !rawRedirect.startsWith('//'))
    ? rawRedirect
    : 'index.html';

  if (existingUser) {
    window.location.href = MovieMateAPI.isAdmin(existingUser) && safeRedirect === 'index.html'
      ? 'admin.html'
      : safeRedirect;
    return;
  }

  const tabs = document.querySelectorAll('.auth-tab');
  const loginForm = document.getElementById('login-form');
  const registerForm = document.getElementById('register-form');
  const heading = document.getElementById('auth-heading');
  const errorBox = document.getElementById('auth-error');

  function showError(msg) {
    errorBox.textContent = msg;
    errorBox.style.display = 'block';
  }
  function clearError() {
    errorBox.style.display = 'none';
  }

  tabs.forEach((tab) => {
    tab.addEventListener('click', () => {
      clearError();
      tabs.forEach((t) => t.classList.remove('active'));
      tab.classList.add('active');
      const isLogin = tab.dataset.tab === 'login';
      loginForm.style.display = isLogin ? 'block' : 'none';
      registerForm.style.display = isLogin ? 'none' : 'block';
      heading.textContent = isLogin ? 'Welcome to MovieMate' : 'Create Your Account';
    });
  });

  if (params.get('mode') === 'register') {
    document.querySelector('.auth-tab[data-tab="register"]').click();
  }

  loginForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    clearError();
    const email = document.getElementById('login-email').value.trim();
    const password = document.getElementById('login-password').value;
    if (!email || !password) {
      showError('Please enter both your email and password.');
      return;
    }

    const btn = document.getElementById('login-submit');
    btn.disabled = true;
    btn.textContent = 'Signing in...';
    try {
      const res = await MovieMateAPI.login({ email, password });
      MovieMateUI.toast(res.message || 'Signed in!', 'success');
      const dest = MovieMateAPI.isAdmin(res.user) && safeRedirect === 'index.html' ? 'admin.html' : safeRedirect;
      setTimeout(() => { window.location.href = dest; }, 350);
    } catch (err) {
      showError(err.message);
      btn.disabled = false;
      btn.textContent = 'Sign In';
    }
  });

  registerForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    clearError();
    const fullName = document.getElementById('reg-name').value.trim();
    const email = document.getElementById('reg-email').value.trim();
    const phone = document.getElementById('reg-phone').value.trim();
    const password = document.getElementById('reg-password').value;

    if (fullName.length < 2) return showError('Please enter your full name.');
    if (!email.includes('@')) return showError('Please enter a valid email address.');
    if (password.length < 6) return showError('Password must be at least 6 characters.');

    const btn = document.getElementById('register-submit');
    btn.disabled = true;
    btn.textContent = 'Creating account...';
    try {
      const res = await MovieMateAPI.register({ fullName, email, phone, password });
      MovieMateUI.toast(res.message || 'Account created!', 'success');
      setTimeout(() => { window.location.href = safeRedirect; }, 400);
    } catch (err) {
      showError(err.message);
      btn.disabled = false;
      btn.textContent = 'Create Account';
    }
  });
})();
