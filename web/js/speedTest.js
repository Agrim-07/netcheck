/**
 * Runs the steps in order and reports progress as events:
 * `step` (a step started), `sample` (live speed), `progress` (a step finished),
 * `done`, `cancelled` and `failed`.
 */
export class SpeedTest extends EventTarget {
  #api;
  #steps;
  #controller = null;

  constructor(api, steps) {
    super();
    this.#api = api;
    this.#steps = steps;
  }

  get running() {
    return this.#controller !== null;
  }

  get stepCount() {
    return this.#steps.length;
  }

  async run() {
    if (this.running) return;
    this.#controller = new AbortController();
    const { signal } = this.#controller;
    let result = {};
    try {
      for (const [index, step] of this.#steps.entries()) {
        this.#emit('step', { step, index });
        const onSample = (mbps) => this.#emit('sample', { step, mbps });
        result = { ...result, ...(await step.run({ api: this.#api, signal, onSample })) };
        this.#emit('progress', { step, result });
      }
      this.#emit('done', { result });
    } catch (error) {
      this.#emit(signal.aborted ? 'cancelled' : 'failed', { error, result });
    } finally {
      this.#controller = null;
    }
  }

  cancel() {
    this.#controller?.abort();
  }

  #emit(type, detail) {
    this.dispatchEvent(new CustomEvent(type, { detail }));
  }
}
