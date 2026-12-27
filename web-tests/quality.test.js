import assert from 'node:assert/strict';
import { test } from 'node:test';
import { rateUseCases } from '../web/js/quality.js';

const result = (download, upload, pingMs, jitterMs, lossPercent) => ({
  download: { mbps: download },
  upload: { mbps: upload },
  latency: { pingMs, jitterMs },
  loss: { lossPercent },
});

test('a fast, steady line is good for everything', () => {
  assert.ok(rateUseCases(result(94.6, 41.3, 18, 3.2, 1)).every((use) => use.ok));
});

test('a slow line with high ping fails gaming and 4K', () => {
  const ratings = Object.fromEntries(rateUseCases(result(10, 2, 120, 30, 0)).map((r) => [r.label, r.ok]));
  assert.deepEqual(ratings, {
    'HD video calls': false,
    'Online gaming': false,
    '4K streaming': false,
    'Large uploads': false,
  });
});
