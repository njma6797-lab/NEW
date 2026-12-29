/*!
 * NEGM NEWS — Pure Offline ISO/IEC 18004 QR Code Generator (Byte mode, Versions 1..6, EC Level M)
 * Zero external requests, zero tracking. Produces scannable SVG or Canvas QR codes for any article URL.
 */
(function (root) {
  "use strict";

  // Version capacities & RS block specs for EC Level M (versions 1..8)
  var VER_SPECS = [
    null,
    { size: 21, total: 26, data: 16, ecPerBlock: 10, b1: 1, d1: 16, b2: 0, d2: 0, align: [] },
    { size: 25, total: 44, data: 28, ecPerBlock: 16, b1: 1, d1: 28, b2: 0, d2: 0, align: [6, 18] },
    { size: 29, total: 70, data: 44, ecPerBlock: 26, b1: 1, d1: 44, b2: 0, d2: 0, align: [6, 22] },
    { size: 33, total: 100, data: 64, ecPerBlock: 18, b1: 2, d1: 32, b2: 0, d2: 0, align: [6, 26] },
    { size: 37, total: 134, data: 86, ecPerBlock: 24, b1: 2, d1: 43, b2: 0, d2: 0, align: [6, 30] },
    { size: 41, total: 172, data: 108, ecPerBlock: 16, b1: 4, d1: 27, b2: 0, d2: 0, align: [6, 34] },
    { size: 45, total: 196, data: 124, ecPerBlock: 18, b1: 4, d1: 31, b2: 0, d2: 0, align: [6, 22, 38] },
    { size: 49, total: 242, data: 154, ecPerBlock: 22, b1: 2, d1: 38, b2: 2, d2: 39, align: [6, 24, 42] }
  ];

  // GF(256) log/exp tables with primitive polynomial 0x11D
  var EXP = new Uint8Array(512);
  var LOG = new Uint8Array(256);
  (function initGf() {
    var x = 1;
    for (var i = 0; i < 255; i++) {
      EXP[i] = x;
      LOG[x] = i;
      x <<= 1;
      if (x & 256) x ^= 0x11d;
    }
    for (var j = 255; j < 512; j++) EXP[j] = EXP[j - 255];
  })();

  function gfMul(a, b) {
    return a === 0 || b === 0 ? 0 : EXP[LOG[a] + LOG[b]];
  }

  function rsGeneratorPoly(degree) {
    var poly = [1];
    for (var i = 0; i < degree; i++) {
      var next = new Array(poly.length + 1).fill(0);
      var factor = EXP[i];
      for (var j = 0; j < poly.length; j++) {
        next[j] ^= poly[j];
        next[j + 1] ^= gfMul(poly[j], factor);
      }
      poly = next;
    }
    return poly;
  }

  function rsEncode(data, ecLen) {
    var gen = rsGeneratorPoly(ecLen);
    var res = new Uint8Array(data.length + ecLen);
    res.set(data);
    for (var i = 0; i < data.length; i++) {
      var coef = res[i];
      if (coef !== 0) {
        for (var j = 0; j < gen.length; j++) {
          res[i + j] ^= gfMul(gen[j], coef);
        }
      }
    }
    return res.slice(data.length);
  }

  function utf8Bytes(str) {
    if (typeof TextEncoder !== "undefined") return Array.from(new TextEncoder().encode(String(str || "")));
    var out = [];
    for (var i = 0; i < str.length; i++) {
      var c = str.charCodeAt(i);
      if (c < 128) out.push(c);
      else if (c < 2048) out.push(192 | (c >> 6), 128 | (c & 63));
      else out.push(224 | (c >> 12), 128 | ((c >> 6) & 63), 128 | (c & 63));
    }
    return out;
  }

  function pickVersion(byteLen) {
    for (var v = 1; v < VER_SPECS.length; v++) {
      var cap = VER_SPECS[v].data - 2; // 4-bit mode + 8-bit count (+4-bit term fits in padding)
      if (byteLen <= cap) return v;
    }
    return VER_SPECS.length - 1;
  }

  function buildCodewords(bytes, spec) {
    var bits = [];
    function pushBits(val, len) {
      for (var i = len - 1; i >= 0; i--) bits.push((val >> i) & 1);
    }
    var maxBytes = spec.data - 2;
    var payload = bytes.slice(0, maxBytes);
    pushBits(0b0100, 4); // Byte mode
    pushBits(payload.length, 8);
    for (var i = 0; i < payload.length; i++) pushBits(payload[i], 8);
    var totalDataBits = spec.data * 8;
    var term = Math.min(4, totalDataBits - bits.length);
    pushBits(0, term);
    while (bits.length % 8 !== 0) bits.push(0);

    var dataBytes = new Uint8Array(spec.data);
    for (var b = 0; b < bits.length / 8; b++) {
      var byte = 0;
      for (var k = 0; k < 8; k++) byte = (byte << 1) | bits[b * 8 + k];
      dataBytes[b] = byte;
    }
    var pads = [0xec, 0x11];
    var pIdx = 0;
    for (var idx = bits.length / 8; idx < spec.data; idx++) {
      dataBytes[idx] = pads[pIdx % 2];
      pIdx++;
    }

    var blocks = [];
    var ecBlocks = [];
    var offset = 0;
    for (var g1 = 0; g1 < spec.b1; g1++) {
      var blk1 = dataBytes.slice(offset, offset + spec.d1);
      offset += spec.d1;
      blocks.push(blk1);
      ecBlocks.push(rsEncode(blk1, spec.ecPerBlock));
    }
    for (var g2 = 0; g2 < spec.b2; g2++) {
      var blk2 = dataBytes.slice(offset, offset + spec.d2);
      offset += spec.d2;
      blocks.push(blk2);
      ecBlocks.push(rsEncode(blk2, spec.ecPerBlock));
    }

    var out = [];
    var maxD = Math.max(spec.d1, spec.d2);
    for (var c = 0; c < maxD; c++) {
      for (var r = 0; r < blocks.length; r++) {
        if (c < blocks[r].length) out.push(blocks[r][c]);
      }
    }
    for (var ec = 0; ec < spec.ecPerBlock; ec++) {
      for (var er = 0; er < ecBlocks.length; er++) {
        out.push(ecBlocks[er][ec]);
      }
    }
    return out;
  }

  function formatInfoBits(ecLevelBits, maskId) {
    var data = (ecLevelBits << 3) | maskId;
    var rem = data << 10;
    var gen = 0x537;
    for (var i = 14; i >= 10; i--) {
      if ((rem >> i) & 1) rem ^= gen << (i - 10);
    }
    return ((data << 10) | rem) ^ 0x5412;
  }

  function versionInfoBits(version) {
    if (version < 7) return 0;
    var rem = version << 12;
    var gen = 0x1f25;
    for (var i = 17; i >= 12; i--) {
      if ((rem >> i) & 1) rem ^= gen << (i - 12);
    }
    return (version << 12) | rem;
  }

  function createMatrix(text) {
    var bytes = utf8Bytes(text);
    var version = pickVersion(bytes.length);
    var spec = VER_SPECS[version];
    var n = spec.size;
    var mat = Array.from({ length: n }, function () { return new Int8Array(n).fill(-1); });
    var isFunc = Array.from({ length: n }, function () { return new Uint8Array(n); });

    function setFunc(r, c, v) {
      if (r < 0 || c < 0 || r >= n || c >= n) return;
      mat[r][c] = v ? 1 : 0;
      isFunc[r][c] = 1;
    }

    function drawFinder(top, left) {
      for (var dr = -1; dr <= 7; dr++) {
        for (var dc = -1; dc <= 7; dc++) {
          var r = top + dr, c = left + dc;
          if (r < 0 || c < 0 || r >= n || c >= n) continue;
          var inBox = dr >= 0 && dr <= 6 && dc >= 0 && dc <= 6;
          var dark = inBox && (
            dr === 0 || dr === 6 || dc === 0 || dc === 6 ||
            (dr >= 2 && dr <= 4 && dc >= 2 && dc <= 4)
          );
          setFunc(r, c, dark ? 1 : 0);
        }
      }
    }

    function drawAlign(cr, cc) {
      for (var dr = -2; dr <= 2; dr++) {
        for (var dc = -2; dc <= 2; dc++) {
          var dark = Math.max(Math.abs(dr), Math.abs(dc)) !== 1;
          setFunc(cr + dr, cc + dc, dark ? 1 : 0);
        }
      }
    }

    drawFinder(0, 0);
    drawFinder(0, n - 7);
    drawFinder(n - 7, 0);

    for (var t = 8; t < n - 8; t++) {
      setFunc(6, t, t % 2 === 0 ? 1 : 0);
      setFunc(t, 6, t % 2 === 0 ? 1 : 0);
    }

    if (spec.align.length) {
      for (var i = 0; i < spec.align.length; i++) {
        for (var j = 0; j < spec.align.length; j++) {
          var ar = spec.align[i], ac = spec.align[j];
          if (isFunc[ar][ac]) continue;
          drawAlign(ar, ac);
        }
      }
    }

    // Reserve format info areas & dark module
    for (var f = 0; f <= 8; f++) {
      if (f !== 6) {
        if (!isFunc[8][f]) setFunc(8, f, 0);
        if (!isFunc[f][8]) setFunc(f, 8, 0);
      }
    }
    for (var f2 = 0; f2 < 8; f2++) {
      setFunc(8, n - 1 - f2, 0);
      if (f2 < 7) setFunc(n - 1 - f2, 8, 0);
    }
    setFunc(n - 8, 8, 1);

    if (version >= 7) {
      var vBits = versionInfoBits(version);
      for (var vi = 0; vi < 18; vi++) {
        var vDark = (vBits >> vi) & 1;
        var vr = Math.floor(vi / 3);
        var vc = vi % 3;
        setFunc(n - 11 + vc, vr, vDark);
        setFunc(vr, n - 11 + vc, vDark);
      }
    }

    // Place data codewords
    var codewords = buildCodewords(bytes, spec);
    var streamBits = [];
    for (var ci = 0; ci < codewords.length; ci++) {
      for (var bi = 7; bi >= 0; bi--) streamBits.push((codewords[ci] >> bi) & 1);
    }
    var bitIdx = 0;
    var up = true;
    for (var col = n - 1; col >= 1; col -= 2) {
      if (col === 6) col = 5;
      for (var step = 0; step < n; step++) {
        var row = up ? n - 1 - step : step;
        for (var dx = 0; dx < 2; dx++) {
          var cc = col - dx;
          if (!isFunc[row][cc]) {
            var bit = bitIdx < streamBits.length ? streamBits[bitIdx++] : 0;
            // Mask pattern 0: (row + cc) % 2 === 0
            if ((row + cc) % 2 === 0) bit ^= 1;
            mat[row][cc] = bit;
          }
        }
      }
      up = !up;
    }

    // Write format info for EC Level M (00), Mask 0 (000) in exact ISO/IEC 18004 positions
    // Top-left copy: (8,0..5,7,8) = bits 14..7, (7,8)=6, (5..0,8)=bits 5..0
    var fmt = formatInfoBits(0b00, 0b000);
    var tlCoords = [
      [8, 0], [8, 1], [8, 2], [8, 3], [8, 4], [8, 5], [8, 7], [8, 8],
      [7, 8], [5, 8], [4, 8], [3, 8], [2, 8], [1, 8], [0, 8]
    ];
    for (var fi = 0; fi < 15; fi++) {
      setFunc(tlCoords[fi][0], tlCoords[fi][1], (fmt >> (14 - fi)) & 1);
    }
    // Second copy: bottom-left (n-1..n-7, 8) = bits 14..8; top-right (8, n-8..n-1) = bits 7..0
    for (var fj = 0; fj < 7; fj++) {
      setFunc(n - 1 - fj, 8, (fmt >> (14 - fj)) & 1);
    }
    for (var fk = 0; fk < 8; fk++) {
      setFunc(8, n - 8 + fk, (fmt >> (7 - fk)) & 1);
    }
    setFunc(n - 8, 8, 1);

    return mat;
  }

  function toSvg(text, sizePx) {
    var px = Math.max(120, Number(sizePx) || 220);
    var mat = createMatrix(text);
    var n = mat.length;
    var quiet = 4;
    var vb = n + quiet * 2;
    var rects = [];
    for (var r = 0; r < n; r++) {
      for (var c = 0; c < n; c++) {
        if (mat[r][c] === 1) {
          rects.push('<rect x="' + (c + quiet) + '" y="' + (r + quiet) + '" width="1" height="1"/>');
        }
      }
    }
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ' + vb + ' ' + vb + '" width="' + px + '" height="' + px + '" shape-rendering="crispEdges" role="img" aria-label="QR Code"><rect width="' + vb + '" height="' + vb + '" fill="#ffffff"/><g fill="#0A1F44">' + rects.join("") + "</g></svg>";
  }

  function drawToCanvas(canvas, text, sizePx) {
    var px = Math.max(160, Number(sizePx) || 280);
    var mat = createMatrix(text);
    var n = mat.length;
    var quiet = 4;
    var total = n + quiet * 2;
    var cell = Math.max(2, Math.floor(px / total));
    var actual = cell * total;
    canvas.width = actual;
    canvas.height = actual;
    var ctx = canvas.getContext("2d");
    ctx.fillStyle = "#ffffff";
    ctx.fillRect(0, 0, actual, actual);
    ctx.fillStyle = "#0A1F44";
    for (var r = 0; r < n; r++) {
      for (var c = 0; c < n; c++) {
        if (mat[r][c] === 1) {
          ctx.fillRect((c + quiet) * cell, (r + quiet) * cell, cell, cell);
        }
      }
    }
    return actual;
  }

  root.NegmQR = { createMatrix: createMatrix, toSvg: toSvg, drawToCanvas: drawToCanvas };
})(typeof window !== "undefined" ? window : globalThis);
