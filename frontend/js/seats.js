/* ============================================================
   MovieMate — Interactive Seat Selection & Simulated Payment Flow
   ============================================================ */

(async function () {
  MovieMateUI.renderFooter();
  const currentUser = await MovieMateUI.renderNavbar('movies');

  const params = new URLSearchParams(window.location.search);
  const showId = params.get('showId');

  const headerEl = document.getElementById('seat-show-header');
  const gridEl = document.getElementById('seat-grid-container');
  const summaryMovieInfo = document.getElementById('summary-movie-info');
  const seatCountEl = document.getElementById('summary-seat-count');
  const seatChipsEl = document.getElementById('selected-seat-chips');
  const subtotalEl = document.getElementById('summary-subtotal');
  const feeLabelEl = document.getElementById('summary-fee-label');
  const feeEl = document.getElementById('summary-fee');
  const totalEl = document.getElementById('summary-total');
  const proceedBtn = document.getElementById('proceed-pay-btn');

  // Payment modal
  const payModal = document.getElementById('payment-modal');
  const payCloseBtn = document.getElementById('payment-close-btn');
  const payFormView = document.getElementById('payment-form-view');
  const payProcView = document.getElementById('payment-processing-view');
  const methodFields = document.getElementById('method-fields');
  const payError = document.getElementById('payment-error');
  const payNowBtn = document.getElementById('pay-now-btn');

  if (!showId) {
    headerEl.innerHTML = '<div style="color:#fca5a5">No showtime selected. <a href="index.html" class="btn btn-primary btn-sm" style="margin-left:0.5rem">Browse Movies</a></div>';
    gridEl.innerHTML = '';
    return;
  }

  let layout = null;
  let selectedSeats = new Map(); // seatId -> seat object
  let selectedMethod = 'UPI';

  function renderMethodFields(method) {
    if (method === 'UPI') {
      methodFields.innerHTML = `
        <div class="form-group">
          <label class="form-label" for="demo-upi">Demo UPI ID (fake value only)</label>
          <input class="input" id="demo-upi" type="text" value="moviemate@demo" placeholder="yourname@demo">
        </div>`;
    } else if (method === 'CARD') {
      methodFields.innerHTML = `
        <div class="form-group">
          <label class="form-label" for="demo-card-label">Demo Card Label (do NOT enter a real card number)</label>
          <input class="input" id="demo-card-label" type="text" value="VISA-DEMO-4242" placeholder="VISA-DEMO-4242">
        </div>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:0.75rem">
          <div class="form-group">
            <label class="form-label" for="demo-exp">Demo Expiry</label>
            <input class="input" id="demo-exp" type="text" value="12/30" maxlength="5">
          </div>
          <div class="form-group">
            <label class="form-label" for="demo-name">Name on Card</label>
            <input class="input" id="demo-name" type="text" value="${MovieMateUI.escapeHtml(currentUser ? currentUser.fullName : 'Demo Guest')}">
          </div>
        </div>`;
    } else {
      methodFields.innerHTML = `
        <div class="form-group">
          <label class="form-label" for="demo-bank">Select Demo Bank</label>
          <select class="select" id="demo-bank">
            <option value="Demo State Bank">Demo State Bank</option>
            <option value="Demo Axis Bank">Demo Axis Bank</option>
            <option value="Demo HDFC Bank">Demo HDFC Bank</option>
            <option value="Demo ICICI Bank">Demo ICICI Bank</option>
          </select>
        </div>`;
    }
  }

  document.querySelectorAll('.method-tab').forEach((tab) => {
    tab.addEventListener('click', () => {
      document.querySelectorAll('.method-tab').forEach((t) => t.classList.remove('active'));
      tab.classList.add('active');
      selectedMethod = tab.dataset.method;
      renderMethodFields(selectedMethod);
    });
  });
  renderMethodFields('UPI');

  function getTotals() {
    const feePerSeat = Number(layout ? layout.convenienceFeePerSeat : 30);
    const list = Array.from(selectedSeats.values());
    const subtotal = list.reduce((sum, s) => sum + Number(s.price), 0);
    const fee = feePerSeat * list.length;
    return { list, subtotal, fee, total: subtotal + fee, feePerSeat };
  }

  function updateSummary() {
    const { list, subtotal, fee, total, feePerSeat } = getTotals();
    seatCountEl.textContent = list.length;
    if (list.length === 0) {
      seatChipsEl.innerHTML = '<span style="color:var(--text-muted);font-size:0.82rem">Click any available seat to begin.</span>';
      proceedBtn.disabled = true;
    } else {
      const sorted = [...list].sort((a, b) => a.rowLabel.localeCompare(b.rowLabel) || a.seatNumber - b.seatNumber);
      seatChipsEl.innerHTML = sorted.map((s) =>
        `<span class="badge badge-red">${MovieMateUI.escapeHtml(s.seatCode)} · ₹${Number(s.price).toFixed(0)}</span>`
      ).join('');
      proceedBtn.disabled = false;
    }
    feeLabelEl.textContent = `Convenience Fee (₹${feePerSeat.toFixed(0)} × ${list.length})`;
    subtotalEl.textContent = MovieMateUI.formatCurrency(subtotal);
    feeEl.textContent = MovieMateUI.formatCurrency(fee);
    totalEl.textContent = MovieMateUI.formatCurrency(total);
  }

  function renderSeatGrid() {
    const grouped = { RECLINER: {}, PREMIUM: {}, REGULAR: {} };
    layout.seats.forEach((seat) => {
      if (!grouped[seat.category]) grouped[seat.category] = {};
      if (!grouped[seat.category][seat.rowLabel]) grouped[seat.category][seat.rowLabel] = [];
      grouped[seat.category][seat.rowLabel].push(seat);
    });

    const tierMeta = [
      { key: 'REGULAR', label: `Regular — ${MovieMateUI.formatCurrency(layout.show.regularPrice)}` },
      { key: 'PREMIUM', label: `Premium — ${MovieMateUI.formatCurrency(layout.show.premiumPrice)}` },
      { key: 'RECLINER', label: `Recliner Lounge — ${MovieMateUI.formatCurrency(layout.show.reclinerPrice)}` },
    ];

    const half = Math.floor(layout.seatsPerRow / 2);

    gridEl.innerHTML = tierMeta.map((tier) => {
      const rowsObj = grouped[tier.key];
      const rowLabels = Object.keys(rowsObj).sort();
      if (!rowLabels.length) return '';

      const rowsHtml = rowLabels.map((label) => {
        const seats = rowsObj[label].sort((a, b) => a.seatNumber - b.seatNumber);
        const btns = seats.map((s, idx) => {
          const aisle = idx === half ? '<span class="seat-aisle"></span>' : '';
          const isSel = selectedSeats.has(s.id);
          const cls = `seat-btn cat-${s.category} ${s.booked ? 'booked' : ''} ${isSel ? 'selected' : ''}`;
          return `${aisle}<button type="button" class="${cls}" data-seat-id="${s.id}" ${s.booked ? 'disabled' : ''} title="${s.seatCode} (${s.category}) - ₹${Number(s.price).toFixed(0)}${s.booked ? ' [BOOKED]' : ''}">${s.seatNumber}</button>`;
        }).join('');
        return `<div class="seat-row"><span class="row-label">${label}</span>${btns}<span class="row-label">${label}</span></div>`;
      }).join('');

      return `
        <div class="seat-tier">
          <div class="seat-tier-header">${tier.label}</div>
          ${rowsHtml}
        </div>`;
    }).join('');

    gridEl.querySelectorAll('.seat-btn:not(.booked)').forEach((btn) => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.seatId);
        const seat = layout.seats.find((s) => s.id === id);
        if (!seat || seat.booked) return;

        if (selectedSeats.has(id)) {
          selectedSeats.delete(id);
          btn.classList.remove('selected');
        } else {
          if (selectedSeats.size >= layout.maxSeatsPerBooking) {
            MovieMateUI.toast(`Maximum ${layout.maxSeatsPerBooking} seats per booking.`, 'error');
            return;
          }
          selectedSeats.set(id, seat);
          btn.classList.add('selected');
        }
        updateSummary();
      });
    });
  }

  async function loadLayout(preserveSelected = false) {
    try {
      layout = await MovieMateAPI.getSeatLayout(showId);
      const s = layout.show;
      document.title = `${s.movieTitle} — Select Seats — MovieMate`;

      headerEl.innerHTML = `
        <div>
          <a href="movie.html?id=${s.movieId}" style="font-size:0.82rem;color:var(--accent-purple)">← Back to ${MovieMateUI.escapeHtml(s.movieTitle)}</a>
          <h2 style="margin-top:0.2rem">${MovieMateUI.escapeHtml(s.movieTitle)} <span class="badge badge-muted" style="vertical-align:middle">${MovieMateUI.escapeHtml(layout.movieCertification)}</span></h2>
          <div style="font-size:0.86rem;color:var(--text-muted);margin-top:0.25rem">
            ${MovieMateUI.escapeHtml(s.theatreName)} (${MovieMateUI.escapeHtml(s.city)}) · ${MovieMateUI.escapeHtml(s.screenName)} (${MovieMateUI.escapeHtml(s.format)})
          </div>
        </div>
        <div style="text-align:right">
          <div style="font-weight:700;color:#6ee7b7">${MovieMateUI.formatDate(s.showDate)} · ${MovieMateUI.formatTime(s.startTime)}</div>
          <div style="font-size:0.82rem;color:var(--text-muted)">${s.availableSeats} of ${s.totalSeats} seats available</div>
        </div>`;

      summaryMovieInfo.innerHTML = `
        <strong style="color:var(--text-primary)">${MovieMateUI.escapeHtml(s.movieTitle)}</strong><br>
        ${MovieMateUI.escapeHtml(layout.movieLanguage)} · ${MovieMateUI.escapeHtml(s.format)} · ${MovieMateUI.formatDuration(layout.movieDurationMins)}<br>
        ${MovieMateUI.escapeHtml(s.theatreName)}<br>
        ${MovieMateUI.formatDate(s.showDate)}, ${MovieMateUI.formatTime(s.startTime)}`;

      if (preserveSelected) {
        // Drop any seats that became booked concurrently
        for (const [id] of selectedSeats) {
          const fresh = layout.seats.find((seat) => seat.id === id);
          if (!fresh || fresh.booked) selectedSeats.delete(id);
        }
      } else {
        selectedSeats.clear();
      }
      renderSeatGrid();
      updateSummary();
    } catch (err) {
      gridEl.innerHTML = `<div class="empty-state">${MovieMateUI.escapeHtml(err.message)}</div>`;
      MovieMateUI.toast(err.message, 'error');
    }
  }

  proceedBtn.addEventListener('click', () => {
    if (!currentUser) {
      MovieMateUI.toast('Please sign in to complete your booking.', 'info');
      setTimeout(() => {
        window.location.href = `auth.html?redirect=${encodeURIComponent(window.location.pathname + window.location.search)}`;
      }, 450);
      return;
    }
    const { list, subtotal, fee, total } = getTotals();
    if (!list.length) return;

    document.getElementById('pay-movie-name').textContent = layout.show.movieTitle;
    document.getElementById('pay-seats-list').textContent = list.map((s) => s.seatCode).join(', ');
    document.getElementById('pay-subtotal').textContent = MovieMateUI.formatCurrency(subtotal);
    document.getElementById('pay-fee').textContent = MovieMateUI.formatCurrency(fee);
    document.getElementById('pay-total').textContent = MovieMateUI.formatCurrency(total);
    payError.style.display = 'none';
    payFormView.style.display = 'block';
    payProcView.style.display = 'none';
    payModal.classList.add('open');
  });

  payCloseBtn.addEventListener('click', () => payModal.classList.remove('open'));
  payModal.addEventListener('click', (e) => {
    if (e.target === payModal && payProcView.style.display === 'none') payModal.classList.remove('open');
  });

  function getDemoReference() {
    if (selectedMethod === 'UPI') return (document.getElementById('demo-upi')?.value || 'moviemate@demo').trim();
    if (selectedMethod === 'CARD') return (document.getElementById('demo-card-label')?.value || 'VISA-DEMO-4242').trim();
    return document.getElementById('demo-bank')?.value || 'Demo Bank';
  }

  payNowBtn.addEventListener('click', async () => {
    payError.style.display = 'none';
    const outcome = document.querySelector('input[name="sim-outcome"]:checked')?.value || 'SUCCESS';
    const { list } = getTotals();
    const seatIds = list.map((s) => s.id);

    payFormView.style.display = 'none';
    payProcView.style.display = 'block';

    // Short animation so the simulated processing state is clearly visible
    await new Promise((r) => setTimeout(r, 1100));

    try {
      const result = await MovieMateAPI.checkout({
        showId: Number(showId),
        seatIds,
        paymentMethod: selectedMethod,
        demoReference: getDemoReference(),
        simulateOutcome: outcome,
      });

      if (result.success && result.booking) {
        MovieMateUI.toast('Booking confirmed! Generating your ticket...', 'success');
        window.location.href = `ticket.html?ref=${encodeURIComponent(result.booking.bookingReference)}&new=1`;
      } else {
        // Simulated payment failure — booking NOT confirmed, seats NOT locked, allow retry!
        payFormView.style.display = 'block';
        payProcView.style.display = 'none';
        payError.textContent = result.message || 'Simulated payment failed. Your seats were not locked. You can retry now.';
        payError.style.display = 'block';
        MovieMateUI.toast('Demo payment failed. Seats remain available to retry.', 'error');
        await loadLayout(true);
      }
    } catch (err) {
      payFormView.style.display = 'block';
      payProcView.style.display = 'none';
      payError.textContent = err.message;
      payError.style.display = 'block';
      MovieMateUI.toast(err.message, 'error');
      // Refresh seat map in case another user grabbed a seat concurrently (409 Conflict)
      if (err.status === 409) {
        await loadLayout(true);
      }
    }
  });

  await loadLayout();
})();
