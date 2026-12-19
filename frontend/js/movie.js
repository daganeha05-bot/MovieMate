/* ============================================================
   MovieMate — Movie Details, Trailer Modal & Showtime Picker
   ============================================================ */

(async function () {
  MovieMateUI.renderFooter();
  await MovieMateUI.renderNavbar('movies');

  const params = new URLSearchParams(window.location.search);
  const movieId = params.get('id');
  const detailsContainer = document.getElementById('details-container');
  const detailsBg = document.getElementById('details-bg');
  const citySelect = document.getElementById('city-select');
  const dateStrip = document.getElementById('date-strip');
  const theatresContainer = document.getElementById('theatres-container');

  const trailerModal = document.getElementById('trailer-modal');
  const trailerTitle = document.getElementById('trailer-title');
  const trailerBody = document.getElementById('trailer-body');
  const trailerClose = document.getElementById('trailer-close');

  if (!movieId) {
    detailsContainer.innerHTML = '<div class="empty-state">Missing movie ID. <a href="index.html" class="btn btn-primary btn-sm" style="margin-top:0.75rem">Back Home</a></div>';
    return;
  }

  let selectedCity = '';
  let selectedDate = '';
  let currentMovie = null;

  function toYouTubeEmbed(url) {
    if (!url) return null;
    try {
      const u = new URL(url);
      if (u.hostname.includes('youtu.be')) {
        return `https://www.youtube.com/embed/${u.pathname.slice(1)}`;
      }
      const v = u.searchParams.get('v');
      if (v) return `https://www.youtube.com/embed/${v}`;
      if (u.pathname.includes('/embed/')) return url;
    } catch {}
    return null;
  }

  function openTrailer() {
    if (!currentMovie) return;
    trailerTitle.textContent = `${currentMovie.title} — Trailer`;
    const embed = toYouTubeEmbed(currentMovie.trailerUrl);
    if (embed) {
      trailerBody.innerHTML = `
        <div style="position:relative;padding-top:56.25%;border-radius:12px;overflow:hidden;background:#000">
          <iframe src="${MovieMateUI.escapeHtml(embed)}" style="position:absolute;inset:0;width:100%;height:100%;border:0"
                  allow="accelerometer; autoplay; encrypted-media; gyroscope; picture-in-picture" allowfullscreen></iframe>
        </div>`;
    } else if (currentMovie.trailerUrl) {
      trailerBody.innerHTML = `<p><a class="btn btn-primary" href="${MovieMateUI.escapeHtml(currentMovie.trailerUrl)}" target="_blank" rel="noopener">Open Trailer Link</a></p>`;
    } else {
      trailerBody.innerHTML = `<div class="empty-state">Trailer link not available for this movie.</div>`;
    }
    trailerModal.classList.add('open');
  }

  function closeTrailer() {
    trailerModal.classList.remove('open');
    trailerBody.innerHTML = '';
  }
  trailerClose.addEventListener('click', closeTrailer);
  trailerModal.addEventListener('click', (e) => { if (e.target === trailerModal) closeTrailer(); });

  async function loadShows(city = '', date = '') {
    theatresContainer.innerHTML = '<div class="empty-state">Fetching available theatres and showtimes...</div>';
    try {
      const data = await MovieMateAPI.getMovieShows(movieId, city, date);
      selectedCity = data.selectedCity || '';
      selectedDate = data.selectedDate || '';

      // Populate cities
      if (!data.availableCities || data.availableCities.length === 0) {
        citySelect.innerHTML = '<option value="">No cities scheduled</option>';
        dateStrip.innerHTML = '';
        theatresContainer.innerHTML = `
          <div class="empty-state">
            <h3 style="margin-bottom:0.4rem">No upcoming showtimes yet</h3>
            <p style="color:var(--text-muted);margin:0">
              ${currentMovie && currentMovie.status === 'COMING_SOON'
                ? `Releasing on ${MovieMateUI.formatDate(currentMovie.releaseDate)}. Check back closer to release!`
                : 'No shows are currently scheduled for this title.'}
            </p>
          </div>`;
        return;
      }

      citySelect.innerHTML = data.availableCities.map((c) =>
        `<option value="${MovieMateUI.escapeHtml(c)}" ${c === selectedCity ? 'selected' : ''}>${MovieMateUI.escapeHtml(c)}</option>`
      ).join('');

      // Populate date chips
      dateStrip.innerHTML = (data.availableDates || []).map((iso) => {
        const chip = MovieMateUI.formatDateChip(iso);
        return `
          <button class="date-btn ${iso === selectedDate ? 'active' : ''}" data-date="${iso}" type="button">
            <span class="dow">${chip.dow}</span>
            <span class="day">${chip.day}</span>
          </button>`;
      }).join('');

      dateStrip.querySelectorAll('.date-btn').forEach((btn) => {
        btn.addEventListener('click', () => loadShows(selectedCity, btn.dataset.date));
      });

      // Render theatres
      if (!data.theatres || !data.theatres.length) {
        theatresContainer.innerHTML = '<div class="empty-state">No showtimes remain for the selected date. Try another date above.</div>';
        return;
      }

      theatresContainer.innerHTML = data.theatres.map((t) => `
        <article class="theatre-card">
          <div>
            <div class="theatre-name">${MovieMateUI.escapeHtml(t.theatreName)}</div>
            <div class="theatre-meta">${MovieMateUI.escapeHtml(t.address)}</div>
            ${t.amenities ? `<div style="margin-top:0.5rem;display:flex;flex-wrap:wrap;gap:0.35rem">${
              t.amenities.split(',').slice(0, 4).map((a) => `<span class="badge badge-muted">${MovieMateUI.escapeHtml(a.trim())}</span>`).join('')
            }</div>` : ''}
          </div>
          <div class="showtime-grid">
            ${t.shows.map((s) => `
              <a class="showtime-btn" href="seats.html?showId=${s.id}">
                <div class="showtime-time">${MovieMateUI.formatTime(s.startTime)}</div>
                <div class="showtime-sub">${MovieMateUI.escapeHtml(s.format)} · ${s.availableSeats} left</div>
                <div class="showtime-sub">from ₹${Number(s.regularPrice).toFixed(0)}</div>
              </a>`).join('')}
          </div>
        </article>`).join('');
    } catch (err) {
      theatresContainer.innerHTML = `<div class="empty-state">${MovieMateUI.escapeHtml(err.message)}</div>`;
      MovieMateUI.toast(err.message, 'error');
    }
  }

  citySelect.addEventListener('change', () => {
    loadShows(citySelect.value, '');
  });

  try {
    currentMovie = await MovieMateAPI.getMovie(movieId);
    document.title = `${currentMovie.title} — MovieMate`;
    detailsBg.style.backgroundImage = `url('${currentMovie.bannerUrl || currentMovie.posterUrl || MovieMateUI.FALLBACK_POSTER}')`;

    detailsContainer.innerHTML = `
      <div class="details-grid">
        <img class="details-poster" src="${MovieMateUI.escapeHtml(MovieMateUI.getPoster(currentMovie.posterUrl))}"
             alt="${MovieMateUI.escapeHtml(currentMovie.title)} poster"
             onerror="this.src='${MovieMateUI.FALLBACK_POSTER}'">
        <div class="details-info">
          <div style="display:flex;flex-wrap:wrap;gap:0.5rem;margin-bottom:0.85rem">
            ${MovieMateUI.statusBadge(currentMovie.status)}
            <span class="badge badge-gold">★ ${Number(currentMovie.rating).toFixed(1)}/10</span>
            <span class="badge badge-muted">${MovieMateUI.escapeHtml(currentMovie.certification)}</span>
          </div>
          <h1>${MovieMateUI.escapeHtml(currentMovie.title)}</h1>
          <div class="hero-meta">
            <span>${MovieMateUI.escapeHtml(currentMovie.genre)}</span>
            <span class="dot"></span>
            <span>${MovieMateUI.escapeHtml(currentMovie.language)}</span>
            <span class="dot"></span>
            <span>${MovieMateUI.formatDuration(currentMovie.durationMins)}</span>
            <span class="dot"></span>
            <span>Release: ${MovieMateUI.formatDate(currentMovie.releaseDate)}</span>
          </div>
          <p style="color:var(--text-secondary);max-width:680px;margin:0 0 1.4rem;font-size:1rem">${MovieMateUI.escapeHtml(currentMovie.description)}</p>
          <div class="hero-actions">
            ${currentMovie.status === 'NOW_SHOWING' ? '<a class="btn btn-primary btn-lg" href="#showtimes-section">Choose Showtime</a>' : ''}
            <button class="btn btn-secondary btn-lg" id="watch-trailer-btn" type="button">▶ Watch Trailer</button>
          </div>
          <div class="info-grid">
            <div class="info-card">
              <div class="info-label">Director</div>
              <div class="info-value">${MovieMateUI.escapeHtml(currentMovie.director || 'TBA')}</div>
            </div>
            <div class="info-card" style="grid-column:span 2">
              <div class="info-label">Cast</div>
              <div class="info-value">${MovieMateUI.escapeHtml(currentMovie.castMembers || 'TBA')}</div>
            </div>
          </div>
        </div>
      </div>`;

    document.getElementById('watch-trailer-btn').addEventListener('click', openTrailer);
    await loadShows();
  } catch (err) {
    detailsContainer.innerHTML = `<div class="empty-state">${MovieMateUI.escapeHtml(err.message)}</div>`;
    theatresContainer.innerHTML = '';
  }
})();
