import { measureDownload } from './measure/download.js';
import { measureLatency } from './measure/latency.js';
import { measurePacketLoss } from './measure/packetLoss.js';
import { measureUpload } from './measure/upload.js';

/**
 * The test, as an ordered list of steps. Each step adds its part to the result.
 * A new measurement is a new entry here; the runner and the views do not change.
 */
export const DEFAULT_STEPS = Object.freeze([
  {
    id: 'latency',
    title: 'Measuring ping',
    run: async ({ api, signal }) => ({ latency: await measureLatency(api, { signal }) }),
  },
  {
    id: 'download',
    title: 'Measuring download speed',
    run: async ({ api, signal, onSample }) => ({ download: await measureDownload(api, { signal, onSample }) }),
  },
  {
    id: 'upload',
    title: 'Measuring upload speed',
    run: async ({ api, signal, onSample }) => ({ upload: await measureUpload(api, { signal, onSample }) }),
  },
  {
    id: 'loss',
    title: 'Checking packet loss',
    run: async ({ api, signal }) => ({ loss: await measurePacketLoss(api, { signal }) }),
  },
]);
