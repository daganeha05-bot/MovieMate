/* ============================================================
   MovieMate — Admin Dashboard Controller
   Full CRUD for Movies, Theatres, Screens, Showtimes, Seat Prices, Bookings & Stats
   ============================================================ */

(async function () {
  MovieMateUI.renderFooter();
  const user = await MovieMateUI.renderNavbar('admin');

  const guard = document.getElementById('admin-guard');
  const content = document.getElementById('admin-content');
  const modal = document.getElementById('admin-modal');
  const modalTitle = document.getElementById('admin-modal-title');
  const modalBody = document.getElementById('admin-modal-body');

  if (!user) {
    guard.innerHTML = 'Admin sign-in required. <a href="auth.html?redirect=admin.html" class="btn btn-primary btn-sm" style="margin-left:0.65rem">Sign In</a>';
    return;
  }
  if (!MovieMateAPI.isAdmin(user)) {
    guard.innerHTML = '<h3 style="color:#fca5a5;margin-bottom:0.4rem">403 — Access Denied</h3><p>This area is restricted to MovieMate administrators.</p><a href="index.html" class="btn btn-secondary btn-sm">Back to Storefront</a>';
    return;
  }

  guard.style.display = 'none';
  content.style.display = 'block';

  const openModal = (title, html) => {
    modalTitle.textContent = title;
    modalBody.innerHTML = html;
    modal.classList.add('open');
  };
  const closeModal = () => modal.classList.remove('open');
  document.getElementById('admin-modal-close').onclick = closeModal;
  modal.addEventListener('click', (e) => { if (e.target === modal) closeModal(); });

  let cachedMovies = [];
  let cachedTheatres = [];
  let cachedScreens = [];

  // Tabs
  const tabs = document.querySelectorAll('.admin-tab');
  const panels = document.querySelectorAll('.admin-panel');
  tabs.forEach((tab) => {
    tab.addEventListener('click', async () => {
      tabs.forEach((t) => t.classList.remove('active'));
      tab.classList.add('active');
      const target = tab.dataset.tab;
      panels.forEach((p) => { p.style.display = p.dataset.panel === target ? 'block' : 'none'; });
      if (target === 'overview') await loadStats();
      if (target === 'movies') await loadMovies();
      if (target === 'theatres') await loadTheatres();
      if (target === 'shows') await loadShows();
      if (target === 'bookings') await loadBookings();
    });
  });

  // ==================== Overview / Stats ====================
  async function loadStats() {
    try {
      const s = await MovieMateAPI.adminStats();
      document.getElementById('admin-stats-grid').innerHTML = `
        <div class="stat-card"><div class="stat-label">Confirmed Revenue</div><div class="stat-value" style="color:#6ee7b7">${MovieMateUI.formatCurrency(s.confirmedRevenue)}</div></div>
        <div class="stat-card"><div class="stat-label">Confirmed Bookings</div><div class="stat-value">${s.confirmedBookings}</div></div>
        <div class="stat-card"><div class="stat-label">Movies (Now Showing)</div><div class="stat-value">${s.nowShowingMovies} / ${s.totalMovies}</div></div>
        <div class="stat-card"><div class="stat-label">Theatres</div><div class="stat-value">${s.totalTheatres}</div></div>
        <div class="stat-card"><div class="stat-label">Active Shows</div><div class="stat-value">${s.activeShows}</div></div>
        <div class="stat-card"><div class="stat-label">Registered Users</div><div class="stat-value">${s.totalUsers}</div></div>
        <div class="stat-card"><div class="stat-label">Cancelled</div><div class="stat-value">${s.cancelledBookings}</div></div>
        <div class="stat-card"><div class="stat-label">Failed Demo Payments</div><div class="stat-value" style="color:#fcd34d">${s.failedPayments}</div></div>`;

      const top = s.topMovies || [];
      document.getElementById('top-movies-table').innerHTML = top.length
        ? `<table class="data-table"><thead><tr><th>Movie</th><th>Bookings</th><th>Seats Sold</th><th>Revenue</th></tr></thead><tbody>
            ${top.map((m) => `<tr><td><strong>${MovieMateUI.escapeHtml(m.movieTitle)}</strong></td><td>${m.bookingCount}</td><td>${m.seatsSold}</td><td><strong>${MovieMateUI.formatCurrency(m.revenue)}</strong></td></tr>`).join('')}
          </tbody></table>`
        : '<div class="empty-state">No confirmed bookings yet.</div>';
    } catch (err) {
      MovieMateUI.toast(err.message, 'error');
    }
  }

  // ==================== Movies CRUD ====================
  async function loadMovies() {
    cachedMovies = await MovieMateAPI.adminListMovies();
    const wrap = document.getElementById('admin-movies-table');
    wrap.innerHTML = `
      <table class="data-table">
        <thead><tr><th>Title</th><th>Genre</th><th>Lang</th><th>Duration</th><th>Rating</th><th>Status</th><th>Actions</th></tr></thead>
        <tbody>
          ${cachedMovies.map((m) => `
            <tr>
              <td><strong>${MovieMateUI.escapeHtml(m.title)}</strong>${m.featured ? ' <span class="badge badge-gold">Feat</span>' : ''}</td>
              <td>${MovieMateUI.escapeHtml(m.genre)}</td>
              <td>${MovieMateUI.escapeHtml(m.language)}</td>
              <td>${m.durationMins}m</td>
              <td>★ ${Number(m.rating).toFixed(1)}</td>
              <td>${MovieMateUI.statusBadge(m.status)}</td>
              <td style="white-space:nowrap">
                <button class="btn btn-secondary btn-sm edit-movie-btn" data-id="${m.id}" type="button">Edit</button>
                <button class="btn btn-danger btn-sm del-movie-btn" data-id="${m.id}" data-title="${MovieMateUI.escapeHtml(m.title)}" type="button">Delete</button>
              </td>
            </tr>`).join('')}
        </tbody>
      </table>`;

    wrap.querySelectorAll('.edit-movie-btn').forEach((btn) => {
      btn.onclick = () => {
        const movie = cachedMovies.find((x) => x.id === Number(btn.dataset.id));
        if (movie) openMovieForm(movie);
      };
    });
    wrap.querySelectorAll('.del-movie-btn').forEach((btn) => {
      btn.onclick = async () => {
        const ok = await MovieMateUI.confirmDialog({
          title: 'Delete Movie?',
          message: `Delete "${btn.dataset.title}"? Associated showtimes will also be removed.`,
          confirmLabel: 'Delete Movie',
          danger: true,
        });
        if (!ok) return;
        try {
          await MovieMateAPI.adminDeleteMovie(btn.dataset.id);
          MovieMateUI.toast('Movie deleted.', 'success');
          await loadMovies();
        } catch (err) {
          MovieMateUI.toast(err.message, 'error');
        }
      };
    });
  }

  function openMovieForm(movie = null) {
    const isEdit = Boolean(movie);
    openModal(isEdit ? `Edit Movie: ${movie.title}` : 'Add New Movie', `
      <form id="movie-form">
        <div class="form-grid-2">
          <div class="form-group"><label class="form-label">Title *</label><input class="input" name="title" required value="${MovieMateUI.escapeHtml(movie?.title || '')}"></div>
          <div class="form-group"><label class="form-label">Genre *</label><input class="input" name="genre" required placeholder="Sci-Fi, Thriller" value="${MovieMateUI.escapeHtml(movie?.genre || '')}"></div>
        </div>
        <div class="form-group"><label class="form-label">Description *</label><textarea class="textarea" name="description" rows="3" required>${MovieMateUI.escapeHtml(movie?.description || '')}</textarea></div>
        <div class="form-grid-3">
          <div class="form-group"><label class="form-label">Language *</label><input class="input" name="language" required value="${MovieMateUI.escapeHtml(movie?.language || 'English')}"></div>
          <div class="form-group"><label class="form-label">Duration (mins) *</label><input class="input" name="durationMins" type="number" min="30" max="400" required value="${movie?.durationMins || 130}"></div>
          <div class="form-group"><label class="form-label">Rating (0–10)</label><input class="input" name="rating" type="number" step="0.1" min="0" max="10" value="${movie?.rating || 8.0}"></div>
        </div>
        <div class="form-grid-3">
          <div class="form-group"><label class="form-label">Certification</label><input class="input" name="certification" value="${MovieMateUI.escapeHtml(movie?.certification || 'UA')}"></div>
          <div class="form-group"><label class="form-label">Release Date *</label><input class="input" name="releaseDate" type="date" required value="${movie?.releaseDate || new Date().toISOString().slice(0, 10)}"></div>
          <div class="form-group"><label class="form-label">Status *</label>
            <select class="select" name="status">
              <option value="NOW_SHOWING" ${movie?.status === 'NOW_SHOWING' ? 'selected' : ''}>Now Showing</option>
              <option value="COMING_SOON" ${movie?.status === 'COMING_SOON' ? 'selected' : ''}>Coming Soon</option>
              <option value="ARCHIVED" ${movie?.status === 'ARCHIVED' ? 'selected' : ''}>Archived</option>
            </select>
          </div>
        </div>
        <div class="form-grid-2">
          <div class="form-group"><label class="form-label">Director</label><input class="input" name="director" value="${MovieMateUI.escapeHtml(movie?.director || '')}"></div>
          <div class="form-group"><label class="form-label">Trailer URL</label><input class="input" name="trailerUrl" value="${MovieMateUI.escapeHtml(movie?.trailerUrl || '')}"></div>
        </div>
        <div class="form-group"><label class="form-label">Cast Members</label><input class="input" name="castMembers" value="${MovieMateUI.escapeHtml(movie?.castMembers || '')}"></div>
        <div class="form-grid-2">
          <div class="form-group"><label class="form-label">Poster URL</label><input class="input" name="posterUrl" placeholder="/assets/posters/..." value="${MovieMateUI.escapeHtml(movie?.posterUrl || '')}"></div>
          <div class="form-group"><label class="form-label">Banner URL</label><input class="input" name="bannerUrl" placeholder="/assets/posters/..." value="${MovieMateUI.escapeHtml(movie?.bannerUrl || '')}"></div>
        </div>
        <div style="display:flex;gap:1.5rem;margin:0.5rem 0 1.2rem;font-size:0.88rem">
          <label><input type="checkbox" name="trending" ${movie?.trending ? 'checked' : ''}> Trending</label>
          <label><input type="checkbox" name="featured" ${movie?.featured ? 'checked' : ''}> Featured Hero</label>
        </div>
        <div style="display:flex;justify-content:flex-end;gap:0.65rem">
          <button class="btn btn-ghost" type="button" id="cancel-movie-modal">Cancel</button>
          <button class="btn btn-primary" type="submit">${isEdit ? 'Save Changes' : 'Create Movie'}</button>
        </div>
      </form>`);

    document.getElementById('cancel-movie-modal').onclick = closeModal;
    document.getElementById('movie-form').onsubmit = async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const payload = {
        title: fd.get('title'),
        description: fd.get('description'),
        genre: fd.get('genre'),
        language: fd.get('language'),
        durationMins: Number(fd.get('durationMins')),
        certification: fd.get('certification'),
        rating: Number(fd.get('rating')),
        releaseDate: fd.get('releaseDate'),
        status: fd.get('status'),
        trending: fd.get('trending') === 'on',
        featured: fd.get('featured') === 'on',
        director: fd.get('director'),
        castMembers: fd.get('castMembers'),
        trailerUrl: fd.get('trailerUrl'),
        posterUrl: fd.get('posterUrl'),
        bannerUrl: fd.get('bannerUrl'),
      };
      try {
        if (isEdit) await MovieMateAPI.adminUpdateMovie(movie.id, payload);
        else await MovieMateAPI.adminCreateMovie(payload);
        MovieMateUI.toast(isEdit ? 'Movie updated!' : 'Movie created!', 'success');
        closeModal();
        await loadMovies();
      } catch (err) {
        MovieMateUI.toast(err.message, 'error');
      }
    };
  }
  document.getElementById('add-movie-btn').onclick = () => openMovieForm();

  // ==================== Theatres & Screens ====================
  async function loadTheatres() {
    [cachedTheatres, cachedScreens] = await Promise.all([
      MovieMateAPI.adminListTheatres(),
      MovieMateAPI.adminListScreens(),
    ]);

    const tWrap = document.getElementById('admin-theatres-table');
    tWrap.innerHTML = `
      <table class="data-table">
        <thead><tr><th>Theatre</th><th>City</th><th>Address</th><th>Screens</th><th>Action</th></tr></thead>
        <tbody>
          ${cachedTheatres.map((t) => `
            <tr>
              <td><strong>${MovieMateUI.escapeHtml(t.name)}</strong></td>
              <td>${MovieMateUI.escapeHtml(t.city)}</td>
              <td>${MovieMateUI.escapeHtml(t.address)}</td>
              <td>${(t.screens || []).length}</td>
              <td><button class="btn btn-danger btn-sm del-theatre-btn" data-id="${t.id}" data-name="${MovieMateUI.escapeHtml(t.name)}" type="button">Delete</button></td>
            </tr>`).join('')}
        </tbody>
      </table>`;

    tWrap.querySelectorAll('.del-theatre-btn').forEach((btn) => {
      btn.onclick = async () => {
        const ok = await MovieMateUI.confirmDialog({
          title: 'Delete Theatre?',
          message: `Remove "${btn.dataset.name}" and its screens?`,
          confirmLabel: 'Delete',
          danger: true,
        });
        if (!ok) return;
        try {
          await MovieMateAPI.adminDeleteTheatre(btn.dataset.id);
          MovieMateUI.toast('Theatre deleted.', 'success');
          await loadTheatres();
        } catch (err) {
          MovieMateUI.toast(err.message, 'error');
        }
      };
    });

    document.getElementById('admin-screens-table').innerHTML = `
      <table class="data-table">
        <thead><tr><th>Screen</th><th>Theatre</th><th>City</th><th>Format</th><th>Layout</th><th>Seats</th></tr></thead>
        <tbody>
          ${cachedScreens.map((s) => `
            <tr>
              <td><strong>${MovieMateUI.escapeHtml(s.name)}</strong></td>
              <td>${MovieMateUI.escapeHtml(s.theatreName)}</td>
              <td>${MovieMateUI.escapeHtml(s.city)}</td>
              <td><span class="badge badge-purple">${MovieMateUI.escapeHtml(s.format)}</span></td>
              <td>${s.totalRows} × ${s.seatsPerRow}</td>
              <td>${s.totalSeats}</td>
            </tr>`).join('')}
        </tbody>
      </table>`;
  }

  document.getElementById('add-theatre-btn').onclick = () => {
    openModal('Add Theatre', `
      <form id="theatre-form">
        <div class="form-grid-2">
          <div class="form-group"><label class="form-label">Theatre Name *</label><input class="input" name="name" required></div>
          <div class="form-group"><label class="form-label">City *</label><input class="input" name="city" required></div>
        </div>
        <div class="form-group"><label class="form-label">Address *</label><input class="input" name="address" required></div>
        <div class="form-group"><label class="form-label">Amenities</label><input class="input" name="amenities" placeholder="IMAX, Dolby Atmos, Recliners"></div>
        <div style="display:flex;justify-content:flex-end;gap:0.65rem">
          <button class="btn btn-primary" type="submit">Add Theatre</button>
        </div>
      </form>`);
    document.getElementById('theatre-form').onsubmit = async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await MovieMateAPI.adminCreateTheatre({
          name: fd.get('name'), city: fd.get('city'),
          address: fd.get('address'), amenities: fd.get('amenities'),
        });
        MovieMateUI.toast('Theatre added!', 'success');
        closeModal();
        await loadTheatres();
      } catch (err) {
        MovieMateUI.toast(err.message, 'error');
      }
    };
  };

  document.getElementById('add-screen-btn').onclick = async () => {
    if (!cachedTheatres.length) cachedTheatres = await MovieMateAPI.adminListTheatres();
    openModal('Add Screen & Auto-Generate Seats', `
      <form id="screen-form">
        <div class="form-group"><label class="form-label">Theatre *</label>
          <select class="select" name="theatreId" required>
            ${cachedTheatres.map((t) => `<option value="${t.id}">${MovieMateUI.escapeHtml(t.name)} (${MovieMateUI.escapeHtml(t.city)})</option>`).join('')}
          </select>
        </div>
        <div class="form-grid-2">
          <div class="form-group"><label class="form-label">Screen Name *</label><input class="input" name="name" placeholder="Audi 3 - Dolby" required></div>
          <div class="form-group"><label class="form-label">Format *</label>
            <select class="select" name="format">
              <option value="2D">2D</option><option value="IMAX">IMAX</option>
              <option value="Dolby Atmos">Dolby Atmos</option><option value="4DX">4DX</option>
            </select>
          </div>
        </div>
        <div class="form-grid-2">
          <div class="form-group"><label class="form-label">Total Rows (4–12)</label><input class="input" name="totalRows" type="number" min="4" max="12" value="8" required></div>
          <div class="form-group"><label class="form-label">Seats per Row (6–14)</label><input class="input" name="seatsPerRow" type="number" min="6" max="14" value="10" required></div>
        </div>
        <div style="display:flex;justify-content:flex-end"><button class="btn btn-purple" type="submit">Create Screen</button></div>
      </form>`);
    document.getElementById('screen-form').onsubmit = async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await MovieMateAPI.adminCreateScreen({
          theatreId: Number(fd.get('theatreId')),
          name: fd.get('name'), format: fd.get('format'),
          totalRows: Number(fd.get('totalRows')), seatsPerRow: Number(fd.get('seatsPerRow')),
        });
        MovieMateUI.toast('Screen & seat layout created!', 'success');
        closeModal();
        await loadTheatres();
      } catch (err) {
        MovieMateUI.toast(err.message, 'error');
      }
    };
  };

  // ==================== Showtimes & Seat Prices ====================
  async function loadShows() {
    const shows = await MovieMateAPI.adminListShows();
    const wrap = document.getElementById('admin-shows-table');
    wrap.innerHTML = `
      <table class="data-table">
        <thead><tr><th>Movie</th><th>Theatre / Screen</th><th>Date &amp; Time</th><th>Prices (Reg/Prem/Rec)</th><th>Avail</th><th>Status</th><th>Actions</th></tr></thead>
        <tbody>
          ${shows.slice(0, 60).map((s) => `
            <tr>
              <td><strong>${MovieMateUI.escapeHtml(s.movieTitle)}</strong></td>
              <td>${MovieMateUI.escapeHtml(s.theatreName)}<br><span style="font-size:0.78rem;color:var(--text-muted)">${MovieMateUI.escapeHtml(s.screenName)} (${MovieMateUI.escapeHtml(s.city)})</span></td>
              <td>${MovieMateUI.formatDate(s.showDate)}<br><span style="color:#6ee7b7">${MovieMateUI.formatTime(s.startTime)}</span></td>
              <td>₹${Number(s.regularPrice).toFixed(0)} / ₹${Number(s.premiumPrice).toFixed(0)} / ₹${Number(s.reclinerPrice).toFixed(0)}</td>
              <td>${s.availableSeats}/${s.totalSeats}</td>
              <td>${MovieMateUI.statusBadge(s.status)}</td>
              <td style="white-space:nowrap">
                <button class="btn btn-secondary btn-sm price-btn" data-id="${s.id}" data-r="${s.regularPrice}" data-p="${s.premiumPrice}" data-c="${s.reclinerPrice}" type="button">Prices</button>
                <button class="btn btn-danger btn-sm del-show-btn" data-id="${s.id}" type="button">Remove</button>
              </td>
            </tr>`).join('')}
        </tbody>
      </table>`;

    wrap.querySelectorAll('.price-btn').forEach((btn) => {
      btn.onclick = () => {
        openModal('Update Seat Category Prices', `
          <form id="price-form">
            <div class="form-grid-3">
              <div class="form-group"><label class="form-label">Regular (₹)</label><input class="input" name="regular" type="number" min="50" step="10" required value="${btn.dataset.r}"></div>
              <div class="form-group"><label class="form-label">Premium (₹)</label><input class="input" name="premium" type="number" min="50" step="10" required value="${btn.dataset.p}"></div>
              <div class="form-group"><label class="form-label">Recliner (₹)</label><input class="input" name="recliner" type="number" min="50" step="10" required value="${btn.dataset.c}"></div>
            </div>
            <div style="display:flex;justify-content:flex-end"><button class="btn btn-primary" type="submit">Update Prices</button></div>
          </form>`);
        document.getElementById('price-form').onsubmit = async (e) => {
          e.preventDefault();
          const fd = new FormData(e.target);
          try {
            await MovieMateAPI.adminUpdateShowPrices(btn.dataset.id, {
              regularPrice: Number(fd.get('regular')),
              premiumPrice: Number(fd.get('premium')),
              reclinerPrice: Number(fd.get('recliner')),
            });
            MovieMateUI.toast('Seat prices updated!', 'success');
            closeModal();
            await loadShows();
          } catch (err) {
            MovieMateUI.toast(err.message, 'error');
          }
        };
      };
    });

    wrap.querySelectorAll('.del-show-btn').forEach((btn) => {
      btn.onclick = async () => {
        const ok = await MovieMateUI.confirmDialog({
          title: 'Remove Showtime?',
          message: 'If no seats are booked it will be deleted; otherwise it will be marked CANCELLED.',
          confirmLabel: 'Proceed',
          danger: true,
        });
        if (!ok) return;
        try {
          await MovieMateAPI.adminDeleteShow(btn.dataset.id);
          MovieMateUI.toast('Showtime removed/cancelled.', 'success');
          await loadShows();
        } catch (err) {
          MovieMateUI.toast(err.message, 'error');
        }
      };
    });
  }

  document.getElementById('add-show-btn').onclick = async () => {
    [cachedMovies, cachedScreens] = await Promise.all([
      MovieMateAPI.adminListMovies(),
      MovieMateAPI.adminListScreens(),
    ]);
    openModal('Schedule New Showtime', `
      <form id="show-form">
        <div class="form-group"><label class="form-label">Movie *</label>
          <select class="select" name="movieId" required>
            ${cachedMovies.map((m) => `<option value="${m.id}">${MovieMateUI.escapeHtml(m.title)} (${m.durationMins}m)</option>`).join('')}
          </select>
        </div>
        <div class="form-group"><label class="form-label">Screen *</label>
          <select class="select" name="screenId" required>
            ${cachedScreens.map((s) => `<option value="${s.id}">${MovieMateUI.escapeHtml(s.theatreName)} — ${MovieMateUI.escapeHtml(s.name)} (${s.city})</option>`).join('')}
          </select>
        </div>
        <div class="form-grid-2">
          <div class="form-group"><label class="form-label">Show Date *</label><input class="input" name="showDate" type="date" required value="${new Date().toISOString().slice(0, 10)}"></div>
          <div class="form-group"><label class="form-label">Start Time *</label><input class="input" name="startTime" type="time" required value="18:30"></div>
        </div>
        <div class="form-grid-3">
          <div class="form-group"><label class="form-label">Regular (₹)</label><input class="input" name="regularPrice" type="number" min="50" value="220" required></div>
          <div class="form-group"><label class="form-label">Premium (₹)</label><input class="input" name="premiumPrice" type="number" min="50" value="340" required></div>
          <div class="form-group"><label class="form-label">Recliner (₹)</label><input class="input" name="reclinerPrice" type="number" min="50" value="520" required></div>
        </div>
        <div style="display:flex;justify-content:flex-end"><button class="btn btn-primary" type="submit">Schedule Show</button></div>
      </form>`);

    document.getElementById('show-form').onsubmit = async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        await MovieMateAPI.adminCreateShow({
          movieId: Number(fd.get('movieId')),
          screenId: Number(fd.get('screenId')),
          showDate: fd.get('showDate'),
          startTime: fd.get('startTime'),
          regularPrice: Number(fd.get('regularPrice')),
          premiumPrice: Number(fd.get('premiumPrice')),
          reclinerPrice: Number(fd.get('reclinerPrice')),
        });
        MovieMateUI.toast('Showtime scheduled!', 'success');
        closeModal();
        await loadShows();
      } catch (err) {
        MovieMateUI.toast(err.message, 'error');
      }
    };
  };

  // ==================== All Bookings ====================
  async function loadBookings() {
    const bookings = await MovieMateAPI.adminListBookings();
    document.getElementById('admin-bookings-table').innerHTML = bookings.length
      ? `<table class="data-table">
          <thead><tr><th>Ref</th><th>Customer</th><th>Movie &amp; Theatre</th><th>Showtime</th><th>Seats</th><th>Total</th><th>Status</th></tr></thead>
          <tbody>
            ${bookings.map((b) => `
              <tr>
                <td><a href="ticket.html?ref=${encodeURIComponent(b.bookingReference)}" style="color:var(--accent-gold);font-weight:700">${MovieMateUI.escapeHtml(b.bookingReference)}</a></td>
                <td>${MovieMateUI.escapeHtml(b.customerName)}<br><span style="font-size:0.76rem;color:var(--text-muted)">${MovieMateUI.escapeHtml(b.customerEmail)}</span></td>
                <td><strong>${MovieMateUI.escapeHtml(b.movieTitle)}</strong><br><span style="font-size:0.76rem;color:var(--text-muted)">${MovieMateUI.escapeHtml(b.theatreName)} (${MovieMateUI.escapeHtml(b.city)})</span></td>
                <td>${MovieMateUI.formatDate(b.showDate)}<br>${MovieMateUI.formatTime(b.startTime)}</td>
                <td>${(b.seats || []).map((s) => s.seatCode).join(', ')}</td>
                <td><strong>${MovieMateUI.formatCurrency(b.totalAmount)}</strong></td>
                <td>${MovieMateUI.statusBadge(b.status)}</td>
              </tr>`).join('')}
          </tbody>
        </table>`
      : '<div class="empty-state">No bookings recorded yet.</div>';
  }

  await loadStats();
})();
