import { sleep, timeoutSignal } from './abort.js';
import { percent } from './stats.js';

/**
 * Sends many small test requests and counts the ones that never come back in time.
 *
 * Browsers do not let a page send raw network packets, so this counts lost test packets
 * at the request level. It catches drop-outs and heavy loss; light loss that TCP repairs
 * by resending shows up as higher ping and jitter instead.
 */
export async function measurePacketLoss(api, {
  count = 200,
  concurrency = 4,
  gapMs = 20,
  timeoutMs = 2000,
  signal,
} = {}) {
  let lost = 0;

  const sendProbe = async () => {
    const timeout = timeoutSignal(signal, timeoutMs);
    try {
      await api.ping(timeout.signal);
    } catch (error) {
      signal?.throwIfAborted();
      lost += 1;
    } finally {
      timeout.clear();
    }
  };

  const runWorker = async (probes) => {
    for (let i = 0; i < probes; i += 1) {
      await sendProbe();
      await sleep(gapMs, signal);
    }
  };

  const perWorker = Array.from({ length: concurrency }, (_, i) =>
    Math.floor(count / concurrency) + (i < count % concurrency ? 1 : 0));
  await Promise.all(perWorker.map(runWorker));

  return { sent: count, received: count - lost, lost, lossPercent: percent(lost, count) };
}
