/**
 * Everyday uses and what each one needs. Thresholds are common rules of thumb.
 */
export const USE_CASES = Object.freeze([
  {
    label: 'HD video calls',
    test: (r) => r.download.mbps >= 4 && r.upload.mbps >= 3 && r.latency.pingMs <= 150 && r.loss.lossPercent <= 2,
  },
  {
    label: 'Online gaming',
    test: (r) => r.latency.pingMs <= 60 && r.latency.jitterMs <= 20 && r.loss.lossPercent <= 1,
  },
  { label: '4K streaming', test: (r) => r.download.mbps >= 25 },
  { label: 'Large uploads', test: (r) => r.upload.mbps >= 20 },
]);

/** Which uses a finished result supports. */
export function rateUseCases(result, useCases = USE_CASES) {
  return useCases.map(({ label, test }) => ({ label, ok: test(result) }));
}
