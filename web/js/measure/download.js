import { childController } from './abort.js';
import { LimitError, TOO_MANY_REQUESTS } from './limitError.js';
import { ThroughputMeter } from './throughputMeter.js';

/**
 * Downloads over several connections at once until the speed is steady, the time is up or the
 * data cap is reached. Stopping when steady keeps slow and normal lines cheap, so the cap can be
 * high enough to measure fast ones.
 */
export async function measureDownload(api, {
  durationMs = 8000,
  maxBytes = 150e6,
  streams = 4,
  requestBytes = 8e6,
  onSample,
  signal,
} = {}) {
  const controller = childController(signal);
  const meter = new ThroughputMeter({
    onSample: (mbps) => {
      onSample?.(mbps);
      if (meter.steady) controller.abort();
    },
  });
  let refusal = null;
  const timer = setTimeout(() => controller.abort(), durationMs);

  const runStream = async () => {
    while (!controller.signal.aborted) {
      const response = await fetch(api.downloadUrl(requestBytes), { cache: 'no-store', signal: controller.signal });
      if (response.status === TOO_MANY_REQUESTS) {
        refusal ??= new LimitError(await response.json().catch(() => ({})));
        controller.abort();
        return;
      }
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
  if (refusal) throw refusal; // A test cut short by the budget would read far too low.
  if (meter.totalBytes === 0) throw new Error('The download test could not reach the server.');
  return result;
}
