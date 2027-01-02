import assert from 'node:assert/strict';
import { test } from 'node:test';
import { setTimeout as wait } from 'node:timers/promises';
import { LimitError } from '../web/js/measure/limitError.js';
import { measureUpload, nextPieceBytes } from '../web/js/measure/upload.js';

const KB = 1024;
const confirmed = { ok: true, status: 200 };

/** A server behind a line of a fixed speed: pieces queue up and are confirmed once they are through. */
function serverBehindLine(mbps, roundTripMs) {
  let lineFreeAt = 0;
  return {
    async upload(body, signal) {
      const now = performance.now();
      lineFreeAt = Math.max(lineFreeAt, now) + (body.size * 8) / (mbps * 1000);
      await wait(lineFreeAt - now + roundTripMs, undefined, { signal });
      return confirmed;
    },
  };
}

for (const mbps of [5, 50]) {
  test(`a line of ${mbps} Mbps is measured as about ${mbps} Mbps`, async () => {
    const { mbps: measured } = await measureUpload(serverBehindLine(mbps, 60), { durationMs: 4000 });
    assert.ok(Math.abs(measured - mbps) / mbps < 0.2, `measured ${measured.toFixed(1)} Mbps`);
  });
}

test('data the server never confirms is not counted', async () => {
  const silentServer = { upload: (body, signal) => wait(60_000, confirmed, { signal }) };
  await assert.rejects(measureUpload(silentServer, { durationMs: 300 }), /could not reach the server/);
});

test('a used-up data budget is reported instead of a low speed', async () => {
  const refusing = {
    upload: async () => ({ ok: false, status: 429, json: async () => ({ limit: 'client', retryAfterSeconds: 90 }) }),
  };
  await assert.rejects(measureUpload(refusing, { durationMs: 1000 }), LimitError);
});

test('the test stops at the data cap', async () => {
  let sent = 0;
  const fastServer = {
    async upload(body, signal) {
      await wait(5, undefined, { signal });
      sent += body.size;
      return confirmed;
    },
  };
  await measureUpload(fastServer, { maxBytes: 1e6, durationMs: 5000 });
  assert.ok(sent >= 1e6 && sent < 6e6, `sent ${sent} bytes`);
});

test('pieces grow only while they are confirmed quickly, up to 4 MB', () => {
  assert.equal(nextPieceBytes(64 * KB, 80), 128 * KB);
  assert.equal(nextPieceBytes(64 * KB, 900), 64 * KB);
  assert.equal(nextPieceBytes(4096 * KB, 80), 4096 * KB);
});
