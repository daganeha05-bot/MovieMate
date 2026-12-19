/* ============================================================
   MovieMate — My Bookings Dashboard & Cancellation Flow
   ============================================================ */

(async function () {
  MovieMateUI.renderFooter();
  const user = await MovieMateUI.renderNavbar('bookings');

  const container = document.getElementById('bookings-container');
  const tabs = document.querySelectorAll('#booking-filter-tabs .pill');

  if (!user) {
    container.innerHTML = `
      <div class="empty-state">
        <h3 style="margin-bottom:0.4rem">Sign in to view your bookings</h3>
        <p style="color:var(--text-muted);margin:0 0 1.2rem">Access upcoming QR tickets, past movie history, and demo refunds.</p>
        <a class="btn btn-primary" href="auth.html?redirect=bookings.html">Sign In / Register</a>
      </div>`;
    return;
  }

  let allBookings = [];
  let activeFilter = 'upcoming';

  function isUpcoming(b) {
    const dt = new Date(`${b.showDate}T${b.startTime}`);
    return dt >= new Date() && b.status === 'CONFIRMED';
  }

  function renderList() {
    let list = allBookings;
    if (activeFilter === 'upcoming') {
      list = allBookings.filter(isUpcoming);
    } else if (activeFilter === 'previous') {
      list = allBookings.filter((b) => !isUpcoming(b));
    }

    if (!list.length) {
      container.innerHTML = `
        <div class="empty-state">
          <h3 style="margin-bottom:0.35rem">No ${activeFilter === 'all' ? '' : activeFilter + ' '}bookings found</h3>
          <p style="color:var(--text-muted);margin:0 0 1.15rem">Ready for movie night? Explore what's playing near you.</p>
          <a href="index.html#now-showing-section" class="btn btn-primary btn-sm">Browse Movies</a>
        </div>`;
      return;
    }

    container.innerHTML = list.map((b) => {
      const seatCodes = (b.seats || []).map((s) => s.seatCode).join(', ');
      return `
        <article class="booking-card">
          <img class="booking-thumb" src="${MovieMateUI.escapeHtml(MovieMateUI.getPoster(b.moviePosterUrl))}"
               alt="${MovieMateUI.escapeHtml(b.movieTitle)}" onerror="this.src='${MovieMateUI.FALLBACK_POSTER}'">
          <div>
            <div style="display:flex;flex-wrap:wrap;align-items:center;gap:0.5rem;margin-bottom:0.35rem">
              ${MovieMateUI.statusBadge(b.status)}
              <span style="font-size:0.78rem;color:var(--accent-gold);font-weight:700">${MovieMateUI.escapeHtml(b.bookingReference)}</span>
            </div>
            <h3 style="font-size:1.18rem">${MovieMateUI.escapeHtml(b.movieTitle)}</h3>
            <div style="font-size:0.86rem;color:var(--text-secondary);margin-top:0.2rem">
              ${MovieMateUI.escapeHtml(b.theatreName)} (${MovieMateUI.escapeHtml(b.city)}) · ${MovieMateUI.escapeHtml(b.screenName)}
            </div>
            <div style="font-size:0.84rem;color:var(--text-muted);margin-top:0.2rem">
              ${MovieMateUI.formatDate(b.showDate)} at ${MovieMateUI.formatTime(b.startTime)} · Seats: <strong>${MovieMateUI.escapeHtml(seatCodes)}</strong> ·
              Total: <strong>${MovieMateUI.formatCurrency(b.totalAmount)}</strong>
            </div>
            ${b.status === 'PAYMENT_FAILED' && b.payment?.failureReason
              ? `<div style="font-size:0.78rem;color:#fca5a5;margin-top:0.35rem">${MovieMateUI.escapeHtml(b.payment.failureReason)}</div>`
              : ''}
            ${b.status === 'CONFIRMED' && !b.cancellable
              ? `<div style="font-size:0.76rem;color:var(--text-muted);margin-top:0.35rem">${MovieMateUI.escapeHtml(b.cancelRuleMessage)}</div>`
              : ''}
          </div>
          <div class="booking-actions-col" style="display:flex;flex-direction:column;gap:0.5rem">
            <a class="btn btn-secondary btn-sm" href="ticket.html?ref=${encodeURIComponent(b.bookingReference)}">View Ticket</a>
            ${b.cancellable
              ? `<button class="btn btn-danger btn-sm cancel-booking-btn" data-ref="${MovieMateUI.escapeHtml(b.bookingReference)}" type="button">Cancel</button>`
              : ''}
            ${b.status === 'PAYMENT_FAILED'
              ? `<a class="btn btn-primary btn-sm" href="seats.html?showId=${b.showId}">Retry Seats</a>`
              : ''}
          </div>
        </article>`;
    }).join('');

    container.querySelectorAll('.cancel-booking-btn').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const ref = btn.dataset.ref;
        const confirmed = await MovieMateUI.confirmDialog({
          title: 'Cancel Booking?',
          message: `Cancel booking ${ref}? Seats will be released immediately and a demo refund will be marked in your history.`,
          confirmLabel: 'Yes, Cancel Booking',
          danger: true,
        });
        if (!confirmed) return;

        try {
          await MovieMateAPI.cancelBooking(ref);
          MovieMateUI.toast(`Booking ${ref} cancelled and seats released.`, 'success');
          await loadBookings();
        } catch (err) {
          MovieMateUI.toast(err.message, 'error');
        }
      });
    });
  }

  async function loadBookings() {
    try {
      allBookings = await MovieMateAPI.getMyBookings();
      renderList();
    } catch (err) {
      container.innerHTML = `<div class="empty-state">${MovieMateUI.escapeHtml(err.message)}</div>`;
      MovieMateUI.toast(err.message, 'error');
    }
  }

  tabs.forEach((tab) => {
    tab.addEventListener('click', () => {
      tabs.forEach((t) => t.classList.remove('active'));
      tab.classList.add('active');
      activeFilter = tab.dataset.filter;
      renderList();
    });
  });

  await loadBookings();
})();
