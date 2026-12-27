const formatters = new Map();

/** A number with a fixed count of decimals, or a dash when there is no value yet. */
export function formatNumber(value, digits = 0) {
  if (value === null || value === undefined || Number.isNaN(value)) return '—';
  if (!formatters.has(digits)) {
    formatters.set(digits, new Intl.NumberFormat(undefined, {
      minimumFractionDigits: digits,
      maximumFractionDigits: digits,
    }));
  }
  return formatters.get(digits).format(value);
}
