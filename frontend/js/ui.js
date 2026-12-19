/* ============================================================
   MovieMate — Shared UI Components & Helpers
   Navbar, Footer, Toasts, Confirm Dialog, Formatters
   ============================================================ */

const MovieMateUI = (() => {
  const FALLBACK_POSTER = `data:image/svg+xml;charset=UTF-8,${encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 600">
      <defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#17203a"/><stop offset="100%" stop-color="#060913"/>
      </linearGradient></defs>
      <rect width="400" height="600" fill="url(#g)"/>
      <circle cx="200" cy="250" r="68" fill="#e50914" opacity="0.22"/>
      <polygon points="184,218 184,282 238,250" fill="#f8fafc"/>
      <text x="200" y="380" text-anchor="middle" fill="#cbd5e1" font-family="sans-serif" font-size="22" font-weight="700">MOVIEMATE</text>
      <text x="200" y="408" text-anchor="middle" fill="#64748b" font-family="sans-serif" font-size="13">Cinema Poster</text>
    </svg>`
  )}`;

  function escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str)
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#39;');
  }

  function formatCurrency(val) {
    const num = Number(val || 0);
    return `₹${num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  }

  function formatDuration(mins) {
    const m = Number(mins || 0);
    const h = Math.floor(m / 60);
    const rem = m % 60;
    return h > 0 ? `${h}h ${rem}m` : `${rem}m`;
  }

  function formatDate(isoDate) {
    if (!isoDate) return '';
    const d = new Date(`${isoDate}T00:00:00`);
    return d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
  }

  function formatDateChip(isoDate) {
    const d = new Date(`${isoDate}T00:00:00`);
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const diff = Math.round((d - today) / 86400000);
    const dow = diff === 0 ? 'TODAY' : diff === 1 ? 'TOM' : d.toLocaleDateString('en-IN', { weekday: 'short' }).toUpperCase();
    const day = d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short' });
    return { dow, day };
  }

  function formatTime(timeStr) {
    if (!timeStr) return '';
    const [hStr, mStr] = String(timeStr).split(':');
    let h = parseInt(hStr, 10);
    const ampm = h >= 12 ? 'PM' : 'AM';
    h = h % 12 || 12;
    return `${h}:${mStr} ${ampm}`;
  }

  function formatDateTime(isoDt) {
    if (!isoDt) return '';
    const d = new Date(isoDt);
    return d.toLocaleString('en-IN', {
      day: 'numeric', month: 'short', year: 'numeric', hour: 'numeric', minute: '2-digit'
    });
  }

  function getPoster(url) {
    return url && url.trim() ? url : FALLBACK_POSTER;
  }

  function statusBadge(status) {
    switch (status) {
      case 'CONFIRMED': return '<span class="badge badge-green">Confirmed</span>';
      case 'CANCELLED': return '<span class="badge badge-red">Cancelled</span>';
      case 'PAYMENT_FAILED': return '<span class="badge badge-gold">Payment Failed</span>';
      case 'SUCCESS': return '<span class="badge badge-green">Paid (Demo)</span>';
      case 'FAILED': return '<span class="badge badge-red">Failed (Demo)</span>';
      case 'REFUNDED': return '<span class="badge badge-purple">Refunded (Demo)</span>';
      case 'NOW_SHOWING': return '<span class="badge badge-green">Now Showing</span>';
      case 'COMING_SOON': return '<span class="badge badge-purple">Coming Soon</span>';
      case 'ARCHIVED': return '<span class="badge badge-muted">Archived</span>';
      case 'ACTIVE': return '<span class="badge badge-green">Active</span>';
      default: return `<span class="badge badge-muted">${escapeHtml(status)}</span>`;
    }
  }

  function getToastStack() {
    let stack = document.querySelector('.toast-stack');
    if (!stack) {
      stack = document.createElement('div');
      stack.className = 'toast-stack';
      document.body.appendChild(stack);
    }
    return stack;
  }

  function toast(message, type = 'info', duration = 3800) {
    const stack = getToastStack();
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    const dotColor = type === 'success' ? '#10b981' : type === 'error' ? '#e50914' : '#8b5cf6';
    el.innerHTML = `<span style="width:9px;height:9px;border-radius:50%;background:${dotColor};flex-shrink:0"></span><span>${escapeHtml(message)}</span>`;
    stack.appendChild(el);
    setTimeout(() => {
      el.style.opacity = '0';
      el.style.transform = 'translateY(8px)';
      el.style.transition = 'all 200ms ease';
      setTimeout(() => el.remove(), 220);
    }, duration);
  }

  function confirmDialog({ title = 'Confirm Action', message = 'Are you sure?', confirmLabel = 'Confirm', danger = false } = {}) {
    return new Promise((resolve) => {
      const backdrop = document.createElement('div');
      backdrop.className = 'modal-backdrop open';
      backdrop.innerHTML = `
        <div class="modal" style="max-width:440px">
          <div class="modal-header">
            <h3>${escapeHtml(title)}</h3>
            <button class="modal-close" type="button" aria-label="Close">✕</button>
          </div>
          <p style="color:var(--text-secondary);margin:0 0 1.4rem">${escapeHtml(message)}</p>
          <div style="display:flex;justify-content:flex-end;gap:0.65rem">
            <button class="btn btn-ghost" type="button" data-action="cancel">Cancel</button>
            <button class="btn ${danger ? 'btn-danger' : 'btn-primary'}" type="button" data-action="ok">${escapeHtml(confirmLabel)}</button>
          </div>
        </div>`;
      document.body.appendChild(backdrop);

      const finish = (val) => {
        backdrop.remove();
        resolve(val);
      };
      backdrop.querySelector('.modal-close').onclick = () => finish(false);
      backdrop.querySelector('[data-action="cancel"]').onclick = () => finish(false);
      backdrop.querySelector('[data-action="ok"]').onclick = () => finish(true);
      backdrop.addEventListener('click', (e) => {
        if (e.target === backdrop) finish(false);
      });
    });
  }

  async function renderNavbar(activePage = 'home') {
    const header = document.getElementById('site-navbar');
    if (!header) return null;

    const user = await MovieMateAPI.getCurrentUser();
    const isAdmin = MovieMateAPI.isAdmin(user);

    const authSection = user
      ? `
        <div class="user-chip" title="${escapeHtml(user.email)}">
          <span class="user-avatar">${escapeHtml((user.fullName || 'U').charAt(0).toUpperCase())}</span>
          <span>${escapeHtml((user.fullName || 'Member').split(' ')[0])}</span>
        </div>
        <button class="btn btn-ghost btn-sm" id="nav-logout-btn" type="button">Logout</button>
      `
      : `<a class="btn btn-primary btn-sm" href="auth.html?redirect=${encodeURIComponent(window.location.pathname + window.location.search)}">Sign In</a>`;

    header.innerHTML = `
      <div class="container nav-inner">
        <a class="brand" href="index.html">
          <span class="brand-mark" aria-hidden="true">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none">
              <path d="M5 4.5L19.5 12L5 19.5V4.5Z" fill="#fff"/>
            </svg>
          </span>
          <span class="brand-text">
            <span class="brand-name">Movie<span>Mate</span></span>
            <span class="brand-tag">Your Movies. Your Moments.</span>
          </span>
        </a>

        <nav class="nav-links" id="nav-links">
          <a class="nav-link ${activePage === 'home' ? 'active' : ''}" href="index.html">Home</a>
          <a class="nav-link ${activePage === 'movies' ? 'active' : ''}" href="index.html#movies-section">Movies</a>
          <a class="nav-link ${activePage === 'bookings' ? 'active' : ''}" href="bookings.html">My Bookings</a>
          ${isAdmin ? `<a class="nav-link ${activePage === 'admin' ? 'active' : ''}" href="admin.html">Admin</a>` : ''}
        </nav>

        <div class="nav-actions">
          ${authSection}
          <button class="nav-toggle" id="nav-toggle" type="button" aria-label="Toggle Menu">
            <svg width="20" height="20" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2" fill="none">
              <path d="M4 7h16M4 12h16M4 17h16"/>
            </svg>
          </button>
        </div>
      </div>`;

    const toggle = document.getElementById('nav-toggle');
    const navLinks = document.getElementById('nav-links');
    if (toggle && navLinks) {
      toggle.addEventListener('click', () => navLinks.classList.toggle('open'));
    }

    const logoutBtn = document.getElementById('nav-logout-btn');
    if (logoutBtn) {
      logoutBtn.addEventListener('click', async () => {
        await MovieMateAPI.logout();
        toast('Logged out successfully.', 'success');
        setTimeout(() => { window.location.href = 'index.html'; }, 350);
      });
    }

    return user;
  }

  function renderFooter() {
    const footer = document.getElementById('site-footer');
    if (!footer) return;
    footer.innerHTML = `
      <div class="container">
        <div class="footer-grid">
          <div>
            <a class="brand" href="index.html" style="margin-bottom:0.85rem">
              <span class="brand-mark">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none">
                  <path d="M5 4.5L19.5 12L5 19.5V4.5Z" fill="#fff"/>
                </svg>
              </span>
              <span class="brand-text">
                <span class="brand-name">Movie<span>Mate</span></span>
                <span class="brand-tag">Your Movies. Your Moments.</span>
              </span>
            </a>
            <p style="color:var(--text-muted);font-size:0.86rem;max-width:340px;margin:0.5rem 0 0">
              A full-stack cinema ticketing platform built with Spring Boot, Spring Security, MySQL, and Vanilla JavaScript. All payments are simulated for demonstration.
            </p>
          </div>
          <div>
            <h4>Discover</h4>
            <ul class="footer-links">
              <li><a href="index.html#trending-section">Trending Now</a></li>
              <li><a href="index.html#now-showing-section">Now Showing</a></li>
              <li><a href="index.html#coming-soon-section">Coming Soon</a></li>
            </ul>
          </div>
          <div>
            <h4>Account</h4>
            <ul class="footer-links">
              <li><a href="bookings.html">My Bookings</a></li>
              <li><a href="auth.html">Sign In / Register</a></li>
              <li><a href="admin.html">Admin Console</a></li>
            </ul>
          </div>
          <div>
            <h4>Policies (Demo)</h4>
            <ul class="footer-links">
              <li><a href="bookings.html">Cancellation Policy</a></li>
              <li><a href="index.html">Demo Payment Notice</a></li>
              <li><a href="mailto:support@moviemate.local">support@moviemate.local</a></li>
            </ul>
          </div>
        </div>
        <div class="footer-bottom">
          <span>© ${new Date().getFullYear()} MovieMate. Built for educational portfolio demonstration.</span>
          <span class="badge badge-gold">DEMO PAYMENT MODE</span>
        </div>
      </div>`;
  }

  function renderMovieCard(movie) {
    const badge = movie.status === 'COMING_SOON'
      ? '<span class="badge badge-purple movie-status-pill">Soon</span>'
      : (movie.trending ? '<span class="badge badge-red movie-status-pill">Trending</span>' : '');
    const actionLabel = movie.status === 'COMING_SOON' ? 'Details' : 'Book Tickets';

    return `
      <article class="movie-card">
        <a href="movie.html?id=${movie.id}" class="movie-poster-wrap">
          <img class="movie-poster" src="${escapeHtml(getPoster(movie.posterUrl))}"
               alt="${escapeHtml(movie.title)} poster"
               onerror="this.src='${FALLBACK_POSTER}'" loading="lazy">
          <span class="movie-rating-pill">★ ${Number(movie.rating || 0).toFixed(1)}</span>
          ${badge}
        </a>
        <div class="movie-body">
          <a href="movie.html?id=${movie.id}" class="movie-title">${escapeHtml(movie.title)}</a>
          <div class="movie-meta">${escapeHtml(movie.genre)}</div>
          <div class="movie-meta">${escapeHtml(movie.language)} · ${formatDuration(movie.durationMins)} · ${escapeHtml(movie.certification)}</div>
          <div class="movie-footer">
            <a href="movie.html?id=${movie.id}" class="btn ${movie.status === 'COMING_SOON' ? 'btn-secondary' : 'btn-primary'} btn-sm" style="width:100%">
              ${actionLabel}
            </a>
          </div>
        </div>
      </article>`;
  }

  return {
    FALLBACK_POSTER,
    escapeHtml,
    formatCurrency,
    formatDuration,
    formatDate,
    formatDateChip,
    formatTime,
    formatDateTime,
    getPoster,
    statusBadge,
    toast,
    confirmDialog,
    renderNavbar,
    renderFooter,
    renderMovieCard,
  };
})();
