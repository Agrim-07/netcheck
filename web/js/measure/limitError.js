/** The server's data budget ran out, so the speed could not be measured. */
export class LimitError extends Error {
  constructor({ limit, retryAfterSeconds } = {}) {
    super(LimitError.#describe(limit, retryAfterSeconds));
    this.name = 'LimitError';
  }

  static #describe(limit, retryAfterSeconds) {
    const reason = limit === 'server'
      ? 'This free server has used its test data for today.'
      : 'Your network has used its test data for this hour.';
    return `${reason} Try again in ${waitText(retryAfterSeconds)}.`;
  }
}

function waitText(seconds) {
  if (!(seconds > 0)) return 'a while';
  const minutes = Math.ceil(seconds / 60);
  if (minutes < 60) return minutes === 1 ? '1 minute' : `${minutes} minutes`;
  const hours = Math.ceil(minutes / 60);
  return hours === 1 ? '1 hour' : `${hours} hours`;
}

export const TOO_MANY_REQUESTS = 429;
