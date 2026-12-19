/* ============================================================
   MovieMate — Offline-Ready QR Code SVG Renderer (Model 2, EC-L)
   Encodes short booking references (up to 106 bytes, Versions 1-5)
   into crisp, scannable SVG QR codes with zero external CDNs.
   ============================================================ */

const MovieMateQR = (() => {
  // GF(256) log/exp tables for polynomial 0x11d
  const EXP = new Array(512);
  const LOG = new Array(256);
  let x = 1;
  for (let i = 0; i < 255; i++) {
    EXP[i] = x;
    LOG[x] = i;
    x <<= 1;
    if (x & 0x100) x ^= 0x11d;
  }
  for (let i = 255; i < 512; i++) EXP[i] = EXP[i - 255];

  function gfMul(a, b) {
    return a === 0 || b === 0 ? 0 : EXP[LOG[a] + LOG[b]];
  }

  function polyMul(p, q) {
    const out = new Array(p.length + q.length - 1).fill(0);
    for (let i = 0; i < p.length; i++) {
      for (let j = 0; j < q.length; j++) out[i + j] ^= gfMul(p[i], q[j]);
    }
    return out;
  }

  function rsGenerator(degree) {
    let g = [1];
    for (let i = 0; i < degree; i++) g = polyMul(g, [1, EXP[i]]);
    return g;
  }

  function rsEncode(data, ecCount) {
    const gen = rsGenerator(ecCount);
    const res = new Array(data.length + ecCount).fill(0);
    for (let i = 0; i < data.length; i++) res[i] = data[i];
    for (let i = 0; i < data.length; i++) {
      const factor = res[i];
      if (factor !== 0) {
        for (let j = 0; j < gen.length; j++) res[i + j] ^= gfMul(gen[j], factor);
      }
    }
    return res.slice(data.length);
  }

  // Version table for EC Level L (single block for v1..v5)
  const VERSIONS = [
    null,
    { size: 21, dataBytes: 19, ecBytes: 7, align: [] },
    { size: 25, dataBytes: 34, ecBytes: 10, align: [6, 18] },
    { size: 29, dataBytes: 55, ecBytes: 15, align: [6, 22] },
    { size: 33, dataBytes: 80, ecBytes: 20, align: [6, 26] },
    { size: 37, dataBytes: 108, ecBytes: 26, align: [6, 30] },
  ];

  // Format bits for EC Level L (01) + mask 0..7 (already BCH encoded & masked with 0x5412)
  const FORMAT_L = [0x77c4, 0x72f3, 0x7daa, 0x789d, 0x662f, 0x6318, 0x6c41, 0x6976];

  function encodeMatrix(text) {
    const bytes = Array.from(new TextEncoder().encode(text));
    let ver = 1;
    while (ver <= 5 && bytes.length + 2 > VERSIONS[ver].dataBytes) ver++;
    if (ver > 5) {
      // Truncate cleanly if unusually long
      bytes.length = VERSIONS[5].dataBytes - 2;
      ver = 5;
    }
    const spec = VERSIONS[ver];

    // Bit buffer: Byte mode (0100), 8-bit length, data, terminator, padding
    const bits = [];
    const pushBits = (val, len) => {
      for (let i = len - 1; i >= 0; i--) bits.push((val >> i) & 1);
    };
    pushBits(0b0100, 4);
    pushBits(bytes.length, 8);
    for (const b of bytes) pushBits(b, 8);
    const maxBits = spec.dataBytes * 8;
    for (let i = 0; i < 4 && bits.length < maxBits; i++) bits.push(0);
    while (bits.length % 8 !== 0) bits.push(0);

    const codewords = [];
    for (let i = 0; i < bits.length; i += 8) {
      let byte = 0;
      for (let j = 0; j < 8; j++) byte = (byte << 1) | bits[i + j];
      codewords.push(byte);
    }
    const pads = [0xec, 0x11];
    let p = 0;
    while (codewords.length < spec.dataBytes) codewords.push(pads[p++ % 2]);

    const ec = rsEncode(codewords, spec.ecBytes);
    const allBytes = codewords.concat(ec);

    const n = spec.size;
    const mat = Array.from({ length: n }, () => new Array(n).fill(null));
    const reserved = Array.from({ length: n }, () => new Array(n).fill(false));

    const setMod = (r, c, v, isFunc = true) => {
      if (r < 0 || r >= n || c < 0 || c >= n) return;
      mat[r][c] = v ? 1 : 0;
      if (isFunc) reserved[r][c] = true;
    };

    const drawFinder = (r0, c0) => {
      for (let dr = -1; dr <= 7; dr++) {
        for (let dc = -1; dc <= 7; dc++) {
          const r = r0 + dr, c = c0 + dc;
          if (r < 0 || r >= n || c < 0 || c >= n) continue;
          const inside = dr >= 0 && dr <= 6 && dc >= 0 && dc <= 6;
          const dark = inside && (
            dr === 0 || dr === 6 || dc === 0 || dc === 6 ||
            (dr >= 2 && dr <= 4 && dc >= 2 && dc <= 4)
          );
          setMod(r, c, dark, true);
        }
      }
    };

    drawFinder(0, 0);
    drawFinder(0, n - 7);
    drawFinder(n - 7, 0);

    // Alignment pattern (skip finder overlaps)
    for (const ar of spec.align) {
      for (const ac of spec.align) {
        if ((ar === 6 && ac === 6) || (ar === 6 && ac === n - 7) || (ar === n - 7 && ac === 6)) continue;
        for (let dr = -2; dr <= 2; dr++) {
          for (let dc = -2; dc <= 2; dc++) {
            const dark = Math.max(Math.abs(dr), Math.abs(dc)) !== 1;
            setMod(ar + dr, ac + dc, dark, true);
          }
        }
      }
    }

    // Timing patterns
    for (let i = 8; i < n - 8; i++) {
      setMod(6, i, i % 2 === 0, true);
      setMod(i, 6, i % 2 === 0, true);
    }

    // Dark module
    setMod(n - 8, 8, true, true);

    // Reserve format info cells
    for (let i = 0; i <= 8; i++) {
      if (!reserved[8][i]) reserved[8][i] = true;
      if (!reserved[i][8]) reserved[i][8] = true;
    }
    for (let i = 0; i < 8; i++) {
      reserved[8][n - 1 - i] = true;
      reserved[n - 1 - i][8] = true;
    }

    // Place data bits in zig-zag columns
    const stream = [];
    for (const b of allBytes) {
      for (let i = 7; i >= 0; i--) stream.push((b >> i) & 1);
    }
    let idx = 0;
    let up = true;
    for (let c = n - 1; c > 0; c -= 2) {
      if (c === 6) c--;
      for (let step = 0; step < n; step++) {
        const r = up ? n - 1 - step : step;
        for (let dx = 0; dx < 2; dx++) {
          const col = c - dx;
          if (!reserved[r][col]) {
            const bit = idx < stream.length ? stream[idx++] : 0;
            // Mask pattern 0: (r + col) % 2 === 0
            mat[r][col] = bit ^ ((r + col) % 2 === 0 ? 1 : 0);
          }
        }
      }
      up = !up;
    }

    // Write format info for mask 0 (EC L)
    const fmt = FORMAT_L[0];
    const fmtBits = Array.from({ length: 15 }, (_, i) => (fmt >> i) & 1);
    const tlCoords = [
      [8, 0], [8, 1], [8, 2], [8, 3], [8, 4], [8, 5], [8, 7], [8, 8],
      [7, 8], [5, 8], [4, 8], [3, 8], [2, 8], [1, 8], [0, 8],
    ];
    for (let i = 0; i < 15; i++) mat[tlCoords[i][0]][tlCoords[i][1]] = fmtBits[i];
    for (let i = 0; i < 8; i++) mat[8][n - 1 - i] = fmtBits[i];
    for (let i = 8; i < 15; i++) mat[n - 15 + i][8] = fmtBits[i];

    return mat;
  }

  function renderSvg(text, sizePx = 172) {
    const matrix = encodeMatrix(String(text || 'MOVIEMATE'));
    const n = matrix.length;
    const quiet = 2;
    const total = n + quiet * 2;
    let paths = '';
    for (let r = 0; r < n; r++) {
      for (let c = 0; c < n; c++) {
        if (matrix[r][c]) {
          paths += `<rect x="${c + quiet}" y="${r + quiet}" width="1" height="1"/>`;
        }
      }
    }
    return `<svg xmlns="http://www.w3.org/2000/svg" width="${sizePx}" height="${sizePx}" viewBox="0 0 ${total} ${total}" shape-rendering="crispEdges" role="img" aria-label="Booking QR Code">
      <rect width="${total}" height="${total}" fill="#ffffff"/>
      <g fill="#0b1020">${paths}</g>
    </svg>`;
  }

  return { renderSvg };
})();
