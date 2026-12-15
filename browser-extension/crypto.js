(function (globalScope) {
  "use strict";

  const BASE64_ALPHABET =
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

  function toUtf8Bytes(input) {
    if (typeof TextEncoder !== "undefined") {
      return new TextEncoder().encode(input);
    }
    const encoded = unescape(encodeURIComponent(input));
    const bytes = new Uint8Array(encoded.length);
    for (let i = 0; i < encoded.length; i++) {
      bytes[i] = encoded.charCodeAt(i);
    }
    return bytes;
  }

  function base64Utf8(input) {
    const bytes = toUtf8Bytes(input);
    if (bytes.length === 0) return "";
    let out = "";
    let i = 0;
    while (i < bytes.length) {
      const b0 = bytes[i++] & 0xff;
      if (i === bytes.length) {
        out += BASE64_ALPHABET[b0 >>> 2];
        out += BASE64_ALPHABET[(b0 & 0x03) << 4];
        out += "==";
        break;
      }
      const b1 = bytes[i++] & 0xff;
      if (i === bytes.length) {
        out += BASE64_ALPHABET[b0 >>> 2];
        out += BASE64_ALPHABET[((b0 & 0x03) << 4) | (b1 >>> 4)];
        out += BASE64_ALPHABET[(b1 & 0x0f) << 2];
        out += "=";
        break;
      }
      const b2 = bytes[i++] & 0xff;
      out += BASE64_ALPHABET[b0 >>> 2];
      out += BASE64_ALPHABET[((b0 & 0x03) << 4) | (b1 >>> 4)];
      out += BASE64_ALPHABET[((b1 & 0x0f) << 2) | (b2 >>> 6)];
      out += BASE64_ALPHABET[b2 & 0x3f];
    }
    return out;
  }

  function md5LowerHex(input) {
    const bytes = toUtf8Bytes(input);
    const bitLen = bytes.length * 8;
    const paddedLen = (((bytes.length + 8) >> 6) + 1) << 6;
    const msg = new Uint8Array(paddedLen);
    msg.set(bytes);
    msg[bytes.length] = 0x80;

    // 64-bit little-endian bit length
    const lowBits = bitLen >>> 0;
    const highBits = Math.floor(bitLen / 0x100000000) >>> 0;
    msg[paddedLen - 8] = lowBits & 0xff;
    msg[paddedLen - 7] = (lowBits >>> 8) & 0xff;
    msg[paddedLen - 6] = (lowBits >>> 16) & 0xff;
    msg[paddedLen - 5] = (lowBits >>> 24) & 0xff;
    msg[paddedLen - 4] = highBits & 0xff;
    msg[paddedLen - 3] = (highBits >>> 8) & 0xff;
    msg[paddedLen - 2] = (highBits >>> 16) & 0xff;
    msg[paddedLen - 1] = (highBits >>> 24) & 0xff;

    let a0 = 0x67452301;
    let b0 = 0xefcdab89;
    let c0 = 0x98badcfe;
    let d0 = 0x10325476;

    const S = [
      7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22,
      5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20,
      4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23,
      6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21,
    ];
    const K = new Uint32Array(64);
    for (let i = 0; i < 64; i++) {
      K[i] = Math.floor(Math.abs(Math.sin(i + 1)) * 0x100000000) >>> 0;
    }

    const M = new Uint32Array(16);
    for (let offset = 0; offset < paddedLen; offset += 64) {
      for (let j = 0; j < 16; j++) {
        const idx = offset + j * 4;
        M[j] =
          (msg[idx] |
            (msg[idx + 1] << 8) |
            (msg[idx + 2] << 16) |
            (msg[idx + 3] << 24)) >>>
          0;
      }

      let A = a0;
      let B = b0;
      let C = c0;
      let D = d0;

      for (let i = 0; i < 64; i++) {
        let F;
        let g;
        if (i < 16) {
          F = (B & C) | (~B & D);
          g = i;
        } else if (i < 32) {
          F = (D & B) | (~D & C);
          g = (5 * i + 1) & 15;
        } else if (i < 48) {
          F = B ^ C ^ D;
          g = (3 * i + 5) & 15;
        } else {
          F = C ^ (B | ~D);
          g = (7 * i) & 15;
        }

        const temp = D;
        D = C;
        C = B;
        const sum = (A + (F >>> 0) + K[i] + M[g]) >>> 0;
        const rot = S[i];
        const rotated = ((sum << rot) | (sum >>> (32 - rot))) >>> 0;
        B = (B + rotated) >>> 0;
        A = temp;
      }

      a0 = (a0 + A) >>> 0;
      b0 = (b0 + B) >>> 0;
      c0 = (c0 + C) >>> 0;
      d0 = (d0 + D) >>> 0;
    }

    function wordToHex(word) {
      let hex = "";
      for (let i = 0; i < 4; i++) {
        const byte = (word >>> (i * 8)) & 0xff;
        hex += byte.toString(16).padStart(2, "0");
      }
      return hex;
    }

    return wordToHex(a0) + wordToHex(b0) + wordToHex(c0) + wordToHex(d0);
  }

  function encodeLoginPassword(plainPassword, randomToken) {
    return md5LowerHex(base64Utf8(plainPassword) + (randomToken || ""));
  }

  globalScope.HikAuthCrypto = {
    base64Utf8,
    md5LowerHex,
    encodeLoginPassword,
  };
})(typeof globalThis !== "undefined" ? globalThis : window);
