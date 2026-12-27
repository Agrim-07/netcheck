import { METRICS } from '../metrics.js';
import { element, required } from './dom.js';
import { MetricRow } from './metricRow.js';

/** The split-panel screen: Run button and status on the left, results on the right. */
export class MainView {
  #rows;
  #runButton;
  #runLabel;
  #statusTitle;
  #statusText;
  #subtitle;
  #ipValue;
  #ipMeta;
  #useCases;
  #moreInfo;

  constructor(root) {
    this.#runButton = required(root, '#run-button');
    this.#runLabel = required(root, '#run-label');
    this.#statusTitle = required(root, '#status-title');
    this.#statusText = required(root, '#status-text');
    this.#subtitle = required(root, '#results-subtitle');
    this.#ipValue = required(root, '#ip-value');
    this.#ipMeta = required(root, '#ip-meta');
    this.#useCases = required(root, '#good-for');
    this.#moreInfo = required(root, '#more-info');

    const list = required(root, '#metric-list');
    this.#rows = new Map(METRICS.filter((m) => m.summary).map((m) => [m, new MetricRow(m)]));
    list.append(...[...this.#rows.values()].map((row) => row.node));
  }

  onRun(handler) {
    this.#runButton.addEventListener('click', handler);
  }

  onMoreInfo(handler) {
    this.#moreInfo.addEventListener('click', handler);
  }

  setRunning(running) {
    this.#runButton.classList.toggle('is-running', running);
    this.#runLabel.textContent = running ? 'Stop' : 'Run test';
    this.#runButton.setAttribute('aria-label', running ? 'Stop the test' : 'Run the speed test');
  }

  setStatus(title, text) {
    this.#statusTitle.textContent = title;
    this.#statusText.textContent = text;
  }

  setSubtitle(text) {
    this.#subtitle.textContent = text;
  }

  showResult(result) {
    this.#rows.forEach((row) => row.show(result));
  }

  showLive(stepId, mbps) {
    for (const [metric, row] of this.#rows) {
      if (metric.live === stepId) row.showLive(mbps);
    }
  }

  showConnection(info) {
    this.#ipValue.textContent = info.ip;
    this.#ipMeta.textContent = [info.isp, info.location].filter(Boolean).join(' · ');
  }

  showConnectionUnavailable() {
    this.#ipValue.textContent = 'Not available';
    this.#ipMeta.textContent = 'The server could not be reached.';
  }

  showUseCases(ratings) {
    this.#useCases.replaceChildren(...ratings.map(({ label, ok }) => {
      const chip = element('li', { className: `chip ${ok ? 'chip--ok' : 'chip--no'}`, text: label });
      chip.setAttribute('aria-label', `${label}: ${ok ? 'good' : 'not ideal'}`);
      return chip;
    }));
  }

  setMoreInfoEnabled(enabled) {
    this.#moreInfo.disabled = !enabled;
  }
}
