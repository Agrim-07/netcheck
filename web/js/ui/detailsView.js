import { formatNumber } from '../format.js';
import { METRICS, resolve } from '../metrics.js';
import { drawSpeedChart } from './chart.js';
import { element, required } from './dom.js';

/** The More info screen: a card for every metric, the speed chart and connection details. */
export class DetailsView {
  #cards;
  #facts;
  #quality;
  #chart;
  #subtitle;
  #back;
  #samples = { download: [], upload: [] };

  constructor(root) {
    this.#cards = required(root, '#detail-cards');
    this.#facts = required(root, '#connection-facts');
    this.#quality = required(root, '#quality-list');
    this.#chart = required(root, '#speed-chart');
    this.#subtitle = required(root, '#details-subtitle');
    this.#back = required(root, '#back-button');
  }

  onBack(handler) {
    this.#back.addEventListener('click', handler);
  }

  render({ result, connection, ratings, subtitle }) {
    this.#subtitle.textContent = subtitle;
    this.#cards.replaceChildren(...METRICS.map((metric) => DetailsView.#card(metric, result)));
    this.#facts.replaceChildren(...DetailsView.#factRows(connection).flatMap(([term, detail]) => [
      element('dt', { text: term }),
      element('dd', { text: detail }),
    ]));
    this.#quality.replaceChildren(...ratings.map(({ label, ok }) => {
      const item = element('li', { className: ok ? 'quality quality--ok' : 'quality quality--no' });
      item.append(element('span', { text: label }), element('span', { className: 'quality__verdict', text: ok ? 'Good' : 'Not ideal' }));
      return item;
    }));
    this.#samples = { download: result.download?.samples ?? [], upload: result.upload?.samples ?? [] };
  }

  /** Call once the view is visible, so the canvas has a size. */
  drawChart() {
    drawSpeedChart(this.#chart, this.#samples);
  }

  static #card(metric, result) {
    const card = element('li', { className: 'card stat-card' });
    const value = element('p', { className: 'stat-card__value' });
    value.append(
      element('span', { className: 'stat-card__number', text: formatNumber(metric.value(result), metric.digits) }),
      element('span', { className: 'stat-card__unit', text: resolve(metric.unit, result) }),
    );
    const bar = element('div', { className: 'bar bar--thin' });
    bar.setAttribute('aria-hidden', 'true');
    const fill = element('div', { className: 'bar__fill' });
    const share = metric.value(result);
    fill.style.transform = `scaleX(${share === undefined ? 0 : metric.scale(share)})`;
    bar.append(fill);
    card.append(
      element('p', { className: 'stat-card__label', text: metric.label }),
      value,
      bar,
      element('p', { className: 'stat-card__note', text: resolve(metric.note, result) }),
    );
    return card;
  }

  static #factRows(connection) {
    const unknown = 'Unknown';
    const network = navigator.connection?.effectiveType;
    return [
      ['IP address', connection?.ip ?? unknown],
      ['IP version', connection?.ipVersion ?? unknown],
      ['Provider', connection?.isp ?? unknown],
      ['Location', connection?.location ?? unknown],
      ['Test server', connection?.serverName ?? unknown],
      ['Network type', network ? network.toUpperCase() : 'Not reported'],
    ];
  }
}
