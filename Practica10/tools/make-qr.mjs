import QRCode from '../backend/node_modules/qrcode/lib/index.js';
import { mkdirSync, readFileSync } from 'node:fs';

const out = new URL('../docs/qr/', import.meta.url);
mkdirSync(out, { recursive: true });
const items = JSON.parse(readFileSync(new URL('../backend/data/content.json', import.meta.url)));
const extra = [{ id: 'nope' }, { id: 'bad' }];
for (const c of [...items, ...extra]) {
  const text = c.id === 'bad' ? 'http://evil.example/x' : `ESC10:1:C:${c.id}`;
  await QRCode.toFile(new URL(`content-${c.id}.png`, out).pathname, text, { width: 400, margin: 2 });
  console.log(c.id, text);
}
