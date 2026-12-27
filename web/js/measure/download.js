import { childController } from './abort.js';
import { ThroughputMeter } from './throughputMeter.js';

/**
 * Downloads over several connections at once for a fixed time, or until the data cap is reached.
 */
export async function measureDownload(api, {
  durationMs = 8000,
  maxBytes = 60e6,
  streams = 4,
  requestBytes = 8e6,
  onSample,
  signal,
} = {}) {
  const meter = new ThroughputMeter({ onSample });
  const controller = childController(signal);
  const timer = setTimeout(() => controller.abort(), durationMs);

  const runStream = async () => {
    while (!controller.signal.aborted) {
      const response = await fetch(api.downloadUrl(requestBytes), { cache: 'no-store', signal: controller.signal });
      if (!response.ok) throw new Error(`Download failed with status ${response.status}`);
      const reader = response.body.getReader();
      for (;;) {
        const { done, value } = await reader.read();
        if (done) break;
        meter.add(value.byteLength);
        if (meter.totalBytes >= maxBytes) controller.abort();
      }
    }
  };

  meter.start();
  await Promise.allSettled(Array.from({ length: streams }, runStream));
  clearTimeout(timer);
  const result = meter.stop();
  signal?.throwIfAborted();
  if (meter.totalBytes === 0) throw new Error('The download test could not reach the server.');
  return result;
}
