/* ============================================================
   MovieMate — Booking Confirmation & Printable QR Ticket
   ============================================================ */

(async function () {
  MovieMateUI.renderFooter();
  const user = await MovieMateUI.renderNavbar('bookings');

  const params = new URLSearchParams(window.location.search);
  const ref = params.get('ref');
  const isNew = params.get('new') === '1';

  const bannerEl = document.getElementById('ticket-banner');
  const containerEl = document.getElementById('ticket-container');
  const actionsEl = document.getElementById('ticket-actions');

  if (!user) {
    window.location.href = `auth.html?redirect=${encodeURIComponent(window.location.pathname + window.location.search)}`;
    return;
  }

  if (!ref) {
    containerEl.innerHTML = '<div class="empty-state">Missing booking reference. <a href="bookings.html" class="btn btn-primary btn-sm" style="margin-top:0.75rem">View My Bookings</a></div>';
    return;
  }

  try {
    const b = await MovieMateAPI.getBooking(ref);
    document.title = `Ticket ${b.bookingReference} — MovieMate`;

    if (isNew && b.status === 'CONFIRMED') {
      bannerEl.innerHTML = `
        <span class="badge badge-green" style="margin-bottom:0.65rem">✓ Booking Confirmed</span>
        <h1 style="font-size:2rem">Your seats are locked in!</h1>
        <p style="color:var(--text-muted);margin:0.3rem 0 0">Show this QR ticket at the theatre entrance. A demo payment receipt is saved to My Bookings.</p>`;
    } else {
      bannerEl.innerHTML = `
        ${MovieMateUI.statusBadge(b.status)}
        <h1 style="font-size:1.85rem;margin-top:0.45rem">MovieMate E-Ticket</h1>`;
    }

    const seatListText = (b.seats || []).map((s) => `${s.seatCode} (${s.category})`).join(', ');
    const qrSvg = MovieMateQR.renderSvg(b.qrPayload || b.bookingReference, 168);

    containerEl.innerHTML = `
      <article class="ticket-shell">
        <div class="ticket-main">
          <div class="ticket-top">
            <img class="ticket-poster" src="${MovieMateUI.escapeHtml(MovieMateUI.getPoster(b.moviePosterUrl))}"
                 alt="${MovieMateUI.escapeHtml(b.movieTitle)}" onerror="this.src='${MovieMateUI.FALLBACK_POSTER}'">
            <div style="flex:1">
              <div style="display:flex;flex-wrap:wrap;gap:0.45rem;margin-bottom:0.5rem">
                ${MovieMateUI.statusBadge(b.status)}
                <span class="badge badge-muted">${MovieMateUI.escapeHtml(b.format)}</span>
                <span class="badge badge-muted">${MovieMateUI.escapeHtml(b.movieCertification)}</span>
              </div>
              <h2 style="font-size:1.65rem;margin-bottom:0.3rem">${MovieMateUI.escapeHtml(b.movieTitle)}</h2>
              <div style="color:var(--text-secondary);font-size:0.9rem">
                ${MovieMateUI.escapeHtml(b.movieLanguage)} · ${MovieMateUI.formatDuration(b.movieDurationMins)}
              </div>
              <div style="color:var(--text-muted);font-size:0.86rem;margin-top:0.35rem">
                ${MovieMateUI.escapeHtml(b.theatreName)} — ${MovieMateUI.escapeHtml(b.city)}<br>
                ${MovieMateUI.escapeHtml(b.theatreAddress)}
              </div>
            </div>
          </div>

          <div class="ticket-grid">
            <div>
              <div class="info-label">Date &amp; Time</div>
              <div class="info-value">${MovieMateUI.formatDate(b.showDate)} · ${MovieMateUI.formatTime(b.startTime)}</div>
            </div>
            <div>
              <div class="info-label">Screen</div>
              <div class="info-value">${MovieMateUI.escapeHtml(b.screenName)}</div>
            </div>
            <div>
              <div class="info-label">Seats (${(b.seats || []).length})</div>
              <div class="info-value">${MovieMateUI.escapeHtml(seatListText)}</div>
            </div>
            <div>
              <div class="info-label">Guest</div>
              <div class="info-value">${MovieMateUI.escapeHtml(b.customerName)}</div>
            </div>
          </div>

          <div style="display:flex;flex-wrap:wrap;justify-content:space-between;gap:0.75rem;font-size:0.88rem;color:var(--text-secondary)">
            <div>
              Tickets: <strong>${MovieMateUI.formatCurrency(b.ticketSubtotal)}</strong> ·
              Fee: <strong>${MovieMateUI.formatCurrency(b.convenienceFee)}</strong>
            </div>
            <div style="font-size:1.08rem;color:var(--text-primary)">
              Total Paid: <strong>${MovieMateUI.formatCurrency(b.totalAmount)}</strong>
            </div>
          </div>

          ${b.payment ? `
            <div style="margin-top:0.85rem;font-size:0.78rem;color:var(--text-muted)">
              Demo Payment: ${MovieMateUI.escapeHtml(b.payment.paymentMethod)} (${MovieMateUI.escapeHtml(b.payment.maskedDetails)}) ·
              Txn Ref: <code>${MovieMateUI.escapeHtml(b.payment.transactionRef)}</code> ·
              Status: ${MovieMateUI.escapeHtml(b.payment.status)}
            </div>` : ''}
        </div>

        <div class="ticket-stub">
          <div style="font-size:0.72rem;text-transform:uppercase;letter-spacing:0.14em;color:var(--text-muted)">Scan at Entry</div>
          <div class="qr-frame">${qrSvg}</div>
          <div>
            <div class="info-label">Booking ID</div>
            <div class="booking-ref-code">${MovieMateUI.escapeHtml(b.bookingReference)}</div>
          </div>
          <span class="badge badge-gold">DEMO TICKET</span>
        </div>
      </article>`;

    actionsEl.style.display = 'flex';
    document.getElementById('print-ticket-btn').addEventListener('click', () => window.print());
  } catch (err) {
    containerEl.innerHTML = `<div class="empty-state">${MovieMateUI.escapeHtml(err.message)}</div>`;
    MovieMateUI.toast(err.message, 'error');
  }
})();
