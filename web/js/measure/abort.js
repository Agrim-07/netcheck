/** An AbortController that also aborts when the parent signal does. */
export function childController(parent) {
  const controller = new AbortController();
  if (parent?.aborted) {
    controller.abort(parent.reason);
  } else {
    parent?.addEventListener('abort', () => controller.abort(parent.reason), { once: true });
  }
  return controller;
}

/** A signal that aborts after `milliseconds`, or earlier if the parent aborts. Call `clear` when done. */
export function timeoutSignal(parent, milliseconds) {
  const controller = childController(parent);
  const timer = setTimeout(() => controller.abort(new DOMException('Timed out', 'TimeoutError')), milliseconds);
  return { signal: controller.signal, clear: () => clearTimeout(timer) };
}

export function sleep(milliseconds, signal) {
  return new Promise((resolve, reject) => {
    signal?.throwIfAborted();
    const timer = setTimeout(resolve, milliseconds);
    signal?.addEventListener('abort', () => {
      clearTimeout(timer);
      reject(signal.reason);
    }, { once: true });
  });
}
