import { formatNumber } from './format.js';

/** Maps a value onto 0..1 for the bars. */
export const linearScale = (max) => (value) => Math.min(Math.max(value / max, 0), 1);
export const logScale = (min, max) => (value) =>
  Math.min(Math.max(Math.log(Math.max(value, min) / min) / Math.log(max / min), 0), 1);

/** A field may be a fixed value or depend on the result. */
export const resolve = (field, result) => (typeof field === 'function' ? field(result) : field);

/**
 * Everything the page shows about a result. The views render whatever is listed here,
 * so adding a metric means adding an entry, not editing the views.
 * `summary` marks the metrics in the main list; every metric gets a card in More info.
 */
export const METRICS = Object.freeze([
  {
    id: 'download',
    label: 'Download',
    hint: 'How fast you receive',
    unit: 'Mbps',
    digits: 1,
    summary: true,
    live: 'download',
    value: (r) => r.download?.mbps,
    scale: logScale(1, 1000),
    note: (r) => (r.download ? `Peak ${formatNumber(r.download.peakMbps, 1)} Mbps` : 'Not measured yet'),
  },
  {
    id: 'upload',
    label: 'Upload',
    hint: 'How fast you send',
    unit: 'Mbps',
    digits: 1,
    summary: true,
    live: 'upload',
    value: (r) => r.upload?.mbps,
    scale: logScale(1, 1000),
    note: (r) => (r.upload ? `Peak ${formatNumber(r.upload.peakMbps, 1)} Mbps` : 'Not measured yet'),
  },
  {
    id: 'ping',
    label: 'Ping',
    hint: 'Response time',
    unit: 'ms',
    digits: 0,
    summary: true,
    value: (r) => r.latency?.pingMs,
    scale: linearScale(200),
    note: 'Lower is better',
  },
  {
    id: 'jitter',
    label: 'Jitter',
    hint: 'Ping stability',
    unit: 'ms',
    digits: 1,
    summary: true,
    value: (r) => r.latency?.jitterMs,
    scale: linearScale(50),
    note: 'Lower is steadier',
  },
  {
    id: 'packets-lost',
    label: 'Packets lost',
    hint: 'Test packets that never came back',
    unit: (r) => (r.loss ? `of ${r.loss.sent}` : ''),
    digits: 0,
    summary: false,
    value: (r) => r.loss?.lost,
    scale: linearScale(20),
    note: (r) => (r.loss ? `${r.loss.received} arrived safely` : 'Not measured yet'),
  },
  {
    id: 'loss',
    label: 'Packet loss',
    hint: (r) => (r.loss ? `${r.loss.lost} of ${r.loss.sent} test packets lost` : 'Share of test packets lost'),
    unit: '%',
    digits: 1,
    summary: true,
    value: (r) => r.loss?.lossPercent,
    scale: linearScale(10),
    note: 'Fine below 2%',
  },
]);
