/** Small pure helpers for turning raw timings into results. */

export function median(values) {
  if (values.length === 0) return Number.NaN;
  const sorted = [...values].sort((a, b) => a - b);
  const middle = Math.floor(sorted.length / 2);
  return sorted.length % 2 === 0 ? (sorted[middle - 1] + sorted[middle]) / 2 : sorted[middle];
}

/** Average change between one sample and the next; the usual definition of jitter. */
export function meanAbsoluteDifference(values) {
  if (values.length < 2) return 0;
  let total = 0;
  for (let i = 1; i < values.length; i += 1) {
    total += Math.abs(values[i] - values[i - 1]);
  }
  return total / (values.length - 1);
}

/** Bytes moved in a number of milliseconds, as megabits per second. */
export function toMbps(bytes, milliseconds) {
  return milliseconds > 0 ? (bytes * 8) / (milliseconds * 1000) : 0;
}

export function percent(part, whole) {
  return whole > 0 ? (part / whole) * 100 : 0;
}

/**
 * True once the last `window` values and the `window` before them average within `tolerance`
 * of each other. More samples would then hardly change the result.
 */
export function isSteady(values, { window = 5, tolerance = 0.05 } = {}) {
  if (values.length < window * 2) return false;
  const mean = (list) => list.reduce((total, value) => total + value, 0) / list.length;
  const latest = mean(values.slice(-window));
  const earlier = mean(values.slice(-window * 2, -window));
  return earlier > 0 && Math.abs(latest - earlier) / earlier <= tolerance;
}
