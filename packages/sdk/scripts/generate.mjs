// 08.01: the third-party SDK is generated from the committed contract snapshot, never hand-written.
// A hand-maintained client drifts from the API silently; this one cannot, because CI regenerates it
// and fails on any difference.
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { render } from './render.mjs';

const SNAPSHOT = new URL('../../../docs/contracts/openapi-v1.json', import.meta.url);
const OUTPUT = new URL('../src/generated/operations.ts', import.meta.url);

const snapshotText = readFileSync(SNAPSHOT, 'utf8');
const { text, count, stamp } = render(snapshotText);
mkdirSync(new URL('../src/generated/', import.meta.url), { recursive: true });
writeFileSync(OUTPUT, text);
console.log(`generated ${count} operations into src/generated/operations.ts (snapshot ${stamp})`);
