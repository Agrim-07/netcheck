import { childController } from './abort.js';
import { LimitError, TOO_MANY_REQUESTS } from './limitError.js';
import { ThroughputMeter } from './throughputMeter.js';

const RANDOM_BLOCK_BYTES = 65536; // The most crypto.getRandomValues fills in one call.

/**
 * Uploads over several connections at once until the speed is steady, the time is up or the data
 * cap is reached.
 * Uses XMLHttpRequest because fetch() cannot report upload progress.
 */
export async function measureUpload(api, {
  durationMs = 8000,
  maxBytes = 100e6,
  streams = 3,
  requestBytes = 4e6,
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
  const body = randomBlob(requestBytes);

  const onProgress = (bytes) => {
    meter.add(bytes);
    if (meter.totalBytes >= maxBytes) controller.abort();
  };
  const runStream = async () => {
    while (!controller.signal.aborted) {
      try {
        await uploadOnce(api.uploadUrl(), body, onProgress, controller.signal);
      } catch (error) {
        if (error instanceof LimitError) {
          refusal ??= error;
          controller.abort();
        }
        throw error;
      }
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

/** Random bytes, so nothing on the way can compress the upload and fake a higher speed. */
function randomBlob(bytes) {
  const block = crypto.getRandomValues(new Uint8Array(RANDOM_BLOCK_BYTES));
  return new Blob(Array.from({ length: Math.ceil(bytes / RANDOM_BLOCK_BYTES) }, () => block));
}

function uploadOnce(url, body, onProgress, signal) {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    let reported = 0;
    const abort = () => xhr.abort();
    const finish = (settle) => (value) => {
      signal.removeEventListener('abort', abort);
      settle(value);
    };

    xhr.upload.onprogress = (event) => {
      onProgress(event.loaded - reported);
      reported = event.loaded;
    };
    xhr.onload = finish(() => (xhr.status < 300 ? resolve() : reject(uploadError(xhr))));
    xhr.onerror = finish(() => reject(new Error('Upload failed')));
    xhr.onabort = finish(() => reject(new DOMException('Aborted', 'AbortError')));
    signal.addEventListener('abort', abort, { once: true });

    xhr.open('POST', url);
    xhr.send(body);
  });
}

function uploadError(xhr) {
  if (xhr.status !== TOO_MANY_REQUESTS) return new Error(`Upload failed with status ${xhr.status}`);
  try {
    return new LimitError(JSON.parse(xhr.responseText));
  } catch {
    return new LimitError();
  }
}
