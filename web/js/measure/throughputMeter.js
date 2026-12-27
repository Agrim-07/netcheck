import { isSteady, toMbps } from './stats.js';

/**
 * Counts bytes moved and samples the speed at a fixed rate.
 * The first part of a transfer is skipped in the final result, because connections start slowly.
 */
export class ThroughputMeter {
  #sampleEveryMs;
  #warmupMs;
  #onSample;
  #bytes = 0;
  #samples = [];
  #startedAt = 0;
  #lastBytes = 0;
  #lastAt = 0;
  #warmupBytes = null;
  #warmupAt = 0;
  #timer = null;

  constructor({ sampleEveryMs = 200, warmupMs = 1000, onSample } = {}) {
    this.#sampleEveryMs = sampleEveryMs;
    this.#warmupMs = warmupMs;
    this.#onSample = onSample;
  }

  get totalBytes() {
    return this.#bytes;
  }

  /** True once the speed after the warm-up has settled, so the transfer can stop early. */
  get steady() {
    return isSteady(this.#samples.filter((sample) => sample.atMs > this.#warmupMs).map((sample) => sample.mbps));
  }

  start() {
    this.#startedAt = performance.now();
    this.#lastAt = this.#startedAt;
    this.#timer = setInterval(() => this.#sample(), this.#sampleEveryMs);
  }

  add(bytes) {
    this.#bytes += bytes;
  }

  /** Stops sampling and returns { mbps, peakMbps, samples }. */
  stop() {
    clearInterval(this.#timer);
    const now = performance.now();
    const fromBytes = this.#warmupBytes ?? 0;
    const fromAt = this.#warmupBytes === null ? this.#startedAt : this.#warmupAt;
    const mbps = toMbps(this.#bytes - fromBytes, now - fromAt);
    // A very fast line can finish before the first sample, so the average also counts as a peak.
    const peakMbps = this.#samples.reduce((peak, sample) => Math.max(peak, sample.mbps), mbps);
    return { mbps, peakMbps, samples: this.#samples };
  }

  #sample() {
    const now = performance.now();
    const mbps = toMbps(this.#bytes - this.#lastBytes, now - this.#lastAt);
    this.#samples.push({ atMs: now - this.#startedAt, mbps });
    this.#lastBytes = this.#bytes;
    this.#lastAt = now;
    if (this.#warmupBytes === null && now - this.#startedAt >= this.#warmupMs) {
      this.#warmupBytes = this.#bytes;
      this.#warmupAt = now;
    }
    this.#onSample?.(mbps);
  }
}
