// Writes the PWA icons as plain PNGs (no image dependency): a teal field with a white medical cross.
// The maskable variant keeps the cross inside the 80% safe zone Android crops to.
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';

const TEAL = [0x08, 0x7f, 0x7a];
const WHITE = [0xff, 0xff, 0xff];

function crc32(buf) {
  let c;
  const table = [];
  for (let n = 0; n < 256; n++) {
    c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    table[n] = c >>> 0;
  }
  let crc = 0xffffffff;
  for (const byte of buf) crc = table[(crc ^ byte) & 0xff] ^ (crc >>> 8);
  return (crc ^ 0xffffffff) >>> 0;
}

function chunk(type, data) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length);
  const body = Buffer.concat([Buffer.from(type, 'ascii'), data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(body));
  return Buffer.concat([len, body, crc]);
}

function png(size, { maskable = false } = {}) {
  const inset = maskable ? Math.round(size * 0.1) : 0;
  const inner = size - inset * 2;
  const armWidth = Math.round(inner * 0.22);
  const armLength = Math.round(inner * 0.62);
  const cx = inset + inner / 2;
  const cy = inset + inner / 2;

  const raw = Buffer.alloc(size * (size * 3 + 1));
  let p = 0;
  for (let y = 0; y < size; y++) {
    raw[p++] = 0; // filter: none
    for (let x = 0; x < size; x++) {
      const inHorizontal = Math.abs(y - cy) <= armWidth / 2 && Math.abs(x - cx) <= armLength / 2;
      const inVertical = Math.abs(x - cx) <= armWidth / 2 && Math.abs(y - cy) <= armLength / 2;
      const color = inHorizontal || inVertical ? WHITE : TEAL;
      raw[p++] = color[0];
      raw[p++] = color[1];
      raw[p++] = color[2];
    }
  }

  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(size, 0);
  ihdr.writeUInt32BE(size, 4);
  ihdr[8] = 8; // bit depth
  ihdr[9] = 2; // colour type: truecolour
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr),
    chunk('IDAT', zlib.deflateSync(raw, { level: 9 })),
    chunk('IEND', Buffer.alloc(0)),
  ]);
}

const outDir = path.resolve('apps/web/public/icons');
fs.mkdirSync(outDir, { recursive: true });
for (const [name, size, opts] of [
  ['icon-192.png', 192, {}],
  ['icon-512.png', 512, {}],
  ['icon-maskable-512.png', 512, { maskable: true }],
]) {
  const file = path.join(outDir, name);
  fs.writeFileSync(file, png(size, opts));
  console.log(`${name} ${size}x${size} ${fs.statSync(file).size} bytes`);
}
