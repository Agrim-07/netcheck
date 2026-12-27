import { formatNumber } from '../format.js';
import { resolve } from '../metrics.js';
import { element } from './dom.js';

/** One line of the main results list: name, hint, bar and value. */
export class MetricRow {
  #metric;
  #hint;
  #fill;
  #value;
  #unit;

  constructor(metric) {
    this.#metric = metric;
    this.node = element('li', { className: 'metric' });

    const label = element('div', { className: 'metric__label' });
    label.append(element('span', { className: 'metric__name', text: metric.label }));
    this.#hint = element('span', { className: 'metric__hint', text: resolve(metric.hint, {}) });
    label.append(this.#hint);

    const bar = element('div', { className: 'bar' });
    bar.setAttribute('aria-hidden', 'true');
    this.#fill = element('div', { className: 'bar__fill' });
    bar.append(this.#fill);

    const value = element('div', { className: 'metric__value' });
    this.#value = element('span', { className: 'metric__number', text: '—' });
    this.#unit = element('span', { className: 'metric__unit', text: resolve(metric.unit, {}) });
    value.append(this.#value, this.#unit);

    this.node.append(label, bar, value);
  }

  show(result) {
    this.#hint.textContent = resolve(this.#metric.hint, result);
    this.#unit.textContent = resolve(this.#metric.unit, result);
    this.#setValue(this.#metric.value(result));
  }

  showLive(value) {
    this.#setValue(value);
  }

  #setValue(value) {
    this.#value.textContent = formatNumber(value, this.#metric.digits);
    const share = value === undefined || Number.isNaN(value) ? 0 : this.#metric.scale(value);
    this.#fill.style.transform = `scaleX(${share})`;
  }
}
