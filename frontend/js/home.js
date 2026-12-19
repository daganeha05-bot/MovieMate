/* ============================================================
   MovieMate — Homepage Controller
   Featured banner carousel, Trending, Now Showing, Coming Soon, Search & Filters
   ============================================================ */

(async function () {
  MovieMateUI.renderFooter();
  await MovieMateUI.renderNavbar('home');

  let featuredMovies = [];
  let heroIndex = 0;
  let heroTimer = null;
  let activeGenre = '';
  let searchDebounce = null;

  const heroBg = document.getElementById('hero-bg');
  const heroGenre = document.getElementById('hero-genre');
  const heroTitle = document.getElementById('hero-title');
  const heroMeta = document.getElementById('hero-meta');
  const heroDesc = document.getElementById('hero-desc');
  const heroActions = document.getElementById('hero-actions');
  const heroDots = document.getElementById('hero-dots');

  const searchInput = document.getElementById('search-input');
  const languageFilter = document.getElementById('language-filter');
  const genrePills = document.getElementById('genre-pills');
  const clearBtn = document.getElementById('clear-filters-btn');

  const searchResultsSection = document.getElementById('search-results-section');
  const searchResultsHeading = document.getElementById('search-results-heading');
  const searchResultsCount = document.getElementById('search-results-count');
  const searchResultsGrid = document.getElementById('search-results-grid');
  const moviesSection = document.getElementById('movies-section');

  function renderHeroSlide(index) {
    if (!featuredMovies.length) return;
    heroIndex = (index + featuredMovies.length) % featuredMovies.length;
    const m = featuredMovies[heroIndex];
    const bgUrl = m.bannerUrl || m.posterUrl || MovieMateUI.FALLBACK_POSTER;
    heroBg.style.backgroundImage = `url('${bgUrl}')`;
    heroGenre.textContent = m.genre;
    heroTitle.textContent = m.title;
    heroMeta.innerHTML = `
      <span style="color:#fcd34d;font-weight:700">★ ${Number(m.rating).toFixed(1)}/10</span>
      <span class="dot"></span>
      <span>${MovieMateUI.escapeHtml(m.language)}</span>
      <span class="dot"></span>
      <span>${MovieMateUI.formatDuration(m.durationMins)}</span>
      <span class="dot"></span>
      <span>${MovieMateUI.escapeHtml(m.certification)}</span>`;
    heroDesc.textContent = m.description;
    heroActions.innerHTML = `
      <a href="movie.html?id=${m.id}#showtimes-section" class="btn btn-primary btn-lg">Book Tickets</a>
      <a href="movie.html?id=${m.id}" class="btn btn-secondary btn-lg">View Details &amp; Trailer</a>`;

    heroDots.innerHTML = featuredMovies.map((_, i) =>
      `<button class="hero-dot ${i === heroIndex ? 'active' : ''}" data-idx="${i}" type="button" aria-label="Slide ${i + 1}"></button>`
    ).join('');
    heroDots.querySelectorAll('.hero-dot').forEach((btn) => {
      btn.addEventListener('click', () => {
        renderHeroSlide(Number(btn.dataset.idx));
        restartHeroTimer();
      });
    });
  }

  function restartHeroTimer() {
    clearInterval(heroTimer);
    if (featuredMovies.length > 1) {
      heroTimer = setInterval(() => renderHeroSlide(heroIndex + 1), 6500);
    }
  }

  function fillGrid(gridId, movies, emptyMsg) {
    const el = document.getElementById(gridId);
    if (!el) return;
    if (!movies || !movies.length) {
      el.innerHTML = `<div class="empty-state" style="grid-column:1/-1">${MovieMateUI.escapeHtml(emptyMsg)}</div>`;
      return;
    }
    el.innerHTML = movies.map(MovieMateUI.renderMovieCard).join('');
  }

  async function applyFilters() {
    const q = searchInput.value.trim();
    const language = languageFilter.value;
    const isFiltering = Boolean(q || language || activeGenre);

    if (!isFiltering) {
      searchResultsSection.style.display = 'none';
      moviesSection.style.display = 'block';
      return;
    }

    searchResultsSection.style.display = 'block';
    moviesSection.style.display = 'none';
    searchResultsGrid.innerHTML = '<div class="skeleton"></div><div class="skeleton"></div>';

    try {
      const results = await MovieMateAPI.getMovies({ q, genre: activeGenre, language });
      const parts = [];
      if (q) parts.push(`"${q}"`);
      if (activeGenre) parts.push(activeGenre);
      if (language) parts.push(language);
      searchResultsHeading.textContent = `Results for ${parts.join(' · ')}`;
      searchResultsCount.textContent = `${results.length} movie${results.length === 1 ? '' : 's'} matched`;
      fillGrid('search-results-grid', results, 'No movies match your filters. Try clearing your search.');
    } catch (err) {
      MovieMateUI.toast(err.message, 'error');
      fillGrid('search-results-grid', [], 'Could not load movies from server.');
    }
  }

  async function init() {
    try {
      const [featured, trending, nowShowing, comingSoon, filters] = await Promise.all([
        MovieMateAPI.getFeatured(),
        MovieMateAPI.getTrending(),
        MovieMateAPI.getMovies({ status: 'NOW_SHOWING' }),
        MovieMateAPI.getMovies({ status: 'COMING_SOON' }),
        MovieMateAPI.getFilters(),
      ]);

      featuredMovies = featured.length ? featured : nowShowing.slice(0, 3);
      renderHeroSlide(0);
      restartHeroTimer();

      fillGrid('trending-grid', trending, 'No trending movies right now.');
      fillGrid('now-showing-grid', nowShowing, 'No movies currently showing.');
      fillGrid('coming-soon-grid', comingSoon, 'No upcoming releases scheduled yet.');

      // Populate language dropdown
      (filters.languages || []).forEach((lang) => {
        const opt = document.createElement('option');
        opt.value = lang;
        opt.textContent = lang;
        languageFilter.appendChild(opt);
      });

      // Populate genre pills
      (filters.genres || []).forEach((genre) => {
        const btn = document.createElement('button');
        btn.className = 'pill';
        btn.type = 'button';
        btn.dataset.genre = genre;
        btn.textContent = genre;
        genrePills.appendChild(btn);
      });

      genrePills.querySelectorAll('.pill').forEach((pill) => {
        pill.addEventListener('click', () => {
          genrePills.querySelectorAll('.pill').forEach((p) => p.classList.remove('active'));
          pill.classList.add('active');
          activeGenre = pill.dataset.genre || '';
          applyFilters();
        });
      });
    } catch (err) {
      MovieMateUI.toast(err.message, 'error');
      fillGrid('trending-grid', [], err.message);
      fillGrid('now-showing-grid', [], err.message);
      heroDesc.textContent = err.message;
    }
  }

  searchInput.addEventListener('input', () => {
    clearTimeout(searchDebounce);
    searchDebounce = setTimeout(applyFilters, 260);
  });
  languageFilter.addEventListener('change', applyFilters);
  clearBtn.addEventListener('click', () => {
    searchInput.value = '';
    languageFilter.value = '';
    activeGenre = '';
    genrePills.querySelectorAll('.pill').forEach((p) => p.classList.toggle('active', p.dataset.genre === ''));
    applyFilters();
  });

  await init();
})();
