import { childController } from './abort.js';
import { LimitError, TOO_MANY_REQUESTS } from './limitError.js';
import { ThroughputMeter } from './throughputMeter.js';

const RANDOM_BLOCK_BYTES = 65536; // The most crypto.getRandomValues fills in one call.
const MIN_PIECE_BYTES = RANDOM_BLOCK_BYTES;
const MAX_PIECE_BYTES = 4 * 1024 * 1024;
const QUICK_PIECE_MS = 250;

/**
 * Uploads over several streams at once until the speed is steady, the time is up or the data cap
 * is reached.
 *
 * Only bytes the server has confirmed are counted. The browser's own upload progress is not used:
 * it reports data that is still waiting in a buffer, and over HTTP/2 it can then stand still while
 * the upload goes on, which makes the result far too low.
 */
export async function measureUpload(api, {
  durationMs = 8000,
  maxBytes = 100e6,
  streams = 4,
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
  const data = randomBlob(MAX_PIECE_BYTES);

  const runStream = async () => {
    let pieceBytes = MIN_PIECE_BYTES;
    while (!controller.signal.aborted) {
      const sentAt = performance.now();
      const response = await api.upload(data.slice(0, pieceBytes), controller.signal);
      if (response.status === TOO_MANY_REQUESTS) {
        refusal ??= new LimitError(await response.json().catch(() => ({})));
        controller.abort();
        return;
      }
      if (!response.ok) throw new Error(`Upload failed with status ${response.status}`);
      meter.add(pieceBytes);
      if (meter.totalBytes >= maxBytes) controller.abort();
      pieceBytes = nextPieceBytes(pieceBytes, performance.now() - sentAt);
    }
  };

  meter.start();
  await Promise.allSettled(Array.from({ length: streams }, runStream));
  clearTimeout(timer);
  const result = meter.stop();
  signal?.throwIfAborted();
  if (refusal) throw refusal; // A test cut short by the budget would read far too low.
  if (meter.totalBytes === 0) throw new Error('The upload test could not reach the server.');
  return result;
}

/**
 * Small pieces keep the count smooth on slow lines. On fast lines they would mostly wait for
 * replies, so a piece that was confirmed quickly is followed by one twice as large.
 */
export function nextPieceBytes(pieceBytes, tookMs) {
  return tookMs < QUICK_PIECE_MS ? Math.min(pieceBytes * 2, MAX_PIECE_BYTES) : pieceBytes;
}

/** Random bytes, so nothing on the way can compress the upload and fake a higher speed. */
function randomBlob(bytes) {
  const block = crypto.getRandomValues(new Uint8Array(RANDOM_BLOCK_BYTES));
  return new Blob(Array.from({ length: Math.ceil(bytes / RANDOM_BLOCK_BYTES) }, () => block));
}
