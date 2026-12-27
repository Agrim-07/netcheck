import assert from 'node:assert/strict';
import { test } from 'node:test';
import { linearScale, logScale, METRICS, resolve } from '../web/js/metrics.js';
import { formatNumber } from '../web/js/format.js';

test('scales stay between 0 and 1', () => {
  assert.equal(linearScale(200)(300), 1);
  assert.equal(linearScale(200)(-5), 0);
  assert.equal(logScale(1, 1000)(1000), 1);
  assert.equal(logScale(1, 1000)(0.2), 0);
  assert.ok(Math.abs(logScale(1, 1000)(31.6227766) - 0.5) < 1e-6);
});

test('every metric reads its value from a result', () => {
  const result = {
    download: { mbps: 94.6, peakMbps: 102.1, samples: [] },
    upload: { mbps: 41.3, peakMbps: 44, samples: [] },
    latency: { pingMs: 18, jitterMs: 3.2 },
    loss: { sent: 200, received: 198, lost: 2, lossPercent: 1 },
  };
  const values = Object.fromEntries(METRICS.map((m) => [m.id, m.value(result)]));
  assert.deepEqual(values, { download: 94.6, upload: 41.3, ping: 18, jitter: 3.2, 'packets-lost': 2, loss: 1 });
  assert.equal(resolve(METRICS.find((m) => m.id === 'packets-lost').unit, result), 'of 200');
});

test('missing values show a dash', () => {
  assert.equal(formatNumber(undefined, 1), '—');
  assert.equal(formatNumber(Number.NaN, 1), '—');
});
