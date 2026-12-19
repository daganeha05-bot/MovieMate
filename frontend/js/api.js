/* ============================================================
   MovieMate — Centralized Fetch API Client
   Communicates strictly with the Spring Boot REST backend.
   ============================================================ */

const MovieMateAPI = (() => {
  // Automatically target the same origin when served by Spring Boot on :8080,
  // or fall back to http://localhost:8080 when opened from Live Server (:5500 etc.)
  const API_BASE = (() => {
    if (window.location.port === '8080' || window.location.protocol === 'https:') {
      return `${window.location.origin}/api`;
    }
    return 'http://localhost:8080/api';
  })();

  let currentUserCache = null;

  async function request(path, options = {}) {
    const config = {
      method: options.method || 'GET',
      credentials: 'include', // sends HttpOnly mm_token cookie automatically
      headers: {
        Accept: 'application/json',
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...(options.headers || {}),
      },
    };

    if (options.body !== undefined) {
      config.body = typeof options.body === 'string' ? options.body : JSON.stringify(options.body);
    }

    let response;
    try {
      response = await fetch(`${API_BASE}${path}`, config);
    } catch (networkErr) {
      const err = new Error('Unable to reach MovieMate server. Ensure the Spring Boot backend is running on port 8080.');
      err.status = 0;
      throw err;
    }

    const text = await response.text();
    let data = null;
    try {
      data = text ? JSON.parse(text) : null;
    } catch {
      data = null;
    }

    if (!response.ok) {
      // Allow checkout 402 responses to return structured simulated failure data cleanly
      if (response.status === 402 && data && data.booking) {
        return data;
      }
      const message = (data && (data.message || data.error)) || `Request failed (${response.status})`;
      const err = new Error(message);
      err.status = response.status;
      err.data = data;
      throw err;
    }

    return data;
  }

  async function getCurrentUser(force = false) {
    if (currentUserCache && !force) return currentUserCache;
    try {
      const user = await request('/auth/me');
      currentUserCache = user;
      return user;
    } catch (err) {
      currentUserCache = null;
      return null;
    }
  }

  function clearUserCache() {
    currentUserCache = null;
  }

  function isAdmin(user) {
    return Boolean(user && Array.isArray(user.roles) && user.roles.includes('ROLE_ADMIN'));
  }

  return {
    API_BASE,
    request,
    getCurrentUser,
    clearUserCache,
    isAdmin,

    // Auth
    register: (payload) => request('/auth/register', { method: 'POST', body: payload }),
    login: (payload) => request('/auth/login', { method: 'POST', body: payload }),
    logout: async () => {
      try {
        return await request('/auth/logout', { method: 'POST' });
      } finally {
        currentUserCache = null;
      }
    },

    // Public catalog
    getMovies: (params = {}) => {
      const qs = new URLSearchParams();
      Object.entries(params).forEach(([k, v]) => {
        if (v !== undefined && v !== null && String(v).trim() !== '') qs.set(k, v);
      });
      const q = qs.toString();
      return request(`/movies${q ? `?${q}` : ''}`);
    },
    getTrending: () => request('/movies/trending'),
    getFeatured: () => request('/movies/featured'),
    getFilters: () => request('/movies/filters'),
    getMovie: (id) => request(`/movies/${id}`),
    getMovieShows: (id, city, date) => {
      const qs = new URLSearchParams();
      if (city) qs.set('city', city);
      if (date) qs.set('date', date);
      const q = qs.toString();
      return request(`/movies/${id}/shows${q ? `?${q}` : ''}`);
    },
    getTheatres: (city) => request(`/theatres${city ? `?city=${encodeURIComponent(city)}` : ''}`),
    getCities: () => request('/theatres/cities'),
    getSeatLayout: (showId) => request(`/shows/${showId}/seats`),

    // Authenticated bookings
    checkout: (payload) => request('/bookings/checkout', { method: 'POST', body: payload }),
    getMyBookings: () => request('/bookings/my'),
    getBooking: (ref) => request(`/bookings/${encodeURIComponent(ref)}`),
    cancelBooking: (ref) => request(`/bookings/${encodeURIComponent(ref)}/cancel`, { method: 'POST' }),

    // Admin
    adminStats: () => request('/admin/stats'),
    adminListMovies: () => request('/admin/movies'),
    adminCreateMovie: (payload) => request('/admin/movies', { method: 'POST', body: payload }),
    adminUpdateMovie: (id, payload) => request(`/admin/movies/${id}`, { method: 'PUT', body: payload }),
    adminDeleteMovie: (id) => request(`/admin/movies/${id}`, { method: 'DELETE' }),
    adminListTheatres: () => request('/admin/theatres'),
    adminCreateTheatre: (payload) => request('/admin/theatres', { method: 'POST', body: payload }),
    adminDeleteTheatre: (id) => request(`/admin/theatres/${id}`, { method: 'DELETE' }),
    adminListScreens: () => request('/admin/screens'),
    adminCreateScreen: (payload) => request('/admin/screens', { method: 'POST', body: payload }),
    adminListShows: () => request('/admin/shows'),
    adminCreateShow: (payload) => request('/admin/shows', { method: 'POST', body: payload }),
    adminUpdateShowPrices: (id, payload) => request(`/admin/shows/${id}/prices`, { method: 'PATCH', body: payload }),
    adminDeleteShow: (id) => request(`/admin/shows/${id}`, { method: 'DELETE' }),
    adminListBookings: () => request('/admin/bookings'),
  };
})();
