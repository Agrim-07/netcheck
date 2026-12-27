import { meanAbsoluteDifference, median } from './stats.js';

/**
 * Times a series of tiny requests. Ping is the median round trip; jitter is how much it moves around.
 */
export async function measureLatency(api, { samples = 20, signal } = {}) {
  await api.ping(signal); // Warm-up: the first request also opens the connection, which would skew the result.
  const roundTrips = [];
  for (let i = 0; i < samples; i += 1) {
    const start = performance.now();
    await api.ping(signal);
    roundTrips.push(performance.now() - start);
  }
  return { pingMs: median(roundTrips), jitterMs: meanAbsoluteDifference(roundTrips) };
}
