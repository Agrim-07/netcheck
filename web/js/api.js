/**
 * Talks to the NetCheck server. All test traffic goes through here. The address is relative to the
 * page, so NetCheck also works under a path such as https://example.com/netcheck/.
 */
export class SpeedTestApi {
  #base;

  constructor(base = 'api') {
    this.#base = base;
  }

  async ping(signal) {
    const response = await fetch(`${this.#base}/ping`, { cache: 'no-store', signal });
    if (!response.ok) {
      throw new Error(`Ping failed with status ${response.status}`);
    }
  }

  downloadUrl(bytes) {
    return `${this.#base}/download?bytes=${Math.round(bytes)}`;
  }

  /** Settles when the server has received the whole body and replied. */
  upload(body, signal) {
    return fetch(`${this.#base}/upload`, { method: 'POST', body, cache: 'no-store', signal });
  }

  async connectionInfo() {
    const response = await fetch(`${this.#base}/info`, { cache: 'no-store' });
    if (!response.ok) {
      throw new Error(`Connection info failed with status ${response.status}`);
    }
    return response.json();
  }
}
