import { SpeedTestApi } from './api.js';
import { rateUseCases } from './quality.js';
import { SpeedTest } from './speedTest.js';
import { DEFAULT_STEPS } from './steps.js';
import { DetailsView } from './ui/detailsView.js';
import { MainView } from './ui/mainView.js';
import { required } from './ui/dom.js';
import { ThemeController } from './ui/theme.js';

const READY_TEXT = 'Checks ping, download, upload, packet loss and your IP in about 20 seconds.';

const api = new SpeedTestApi();
const test = new SpeedTest(api, DEFAULT_STEPS);
const theme = new ThemeController(document.documentElement, document.querySelectorAll('[data-theme-choice]'));
const mainView = new MainView(document);
const detailsView = new DetailsView(document);
const screens = { main: required(document, '#main-view'), details: required(document, '#details-view') };

let connection = null;
let lastResult = null;
let finishedAt = null;

function showScreen(name) {
  for (const [key, screen] of Object.entries(screens)) screen.hidden = key !== name;
  screens[name].querySelector('h1')?.focus();
  if (name === 'details') detailsView.drawChart();
}

function testedAgainst() {
  const server = connection?.serverName ?? 'this server';
  const time = finishedAt ? finishedAt.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '';
  return `Tested against ${server} at ${time}`;
}

test.addEventListener('step', ({ detail: { step, index } }) => {
  mainView.setStatus(step.title, `Step ${index + 1} of ${test.stepCount}. Keep this tab open.`);
});
test.addEventListener('sample', ({ detail: { step, mbps } }) => mainView.showLive(step.id, mbps));
test.addEventListener('progress', ({ detail: { result } }) => mainView.showResult(result));
test.addEventListener('done', ({ detail: { result } }) => {
  lastResult = result;
  finishedAt = new Date();
  mainView.setRunning(false);
  mainView.setStatus('Test finished', 'Press Run test to check again.');
  mainView.setSubtitle(testedAgainst());
  mainView.showUseCases(rateUseCases(result));
  mainView.setMoreInfoEnabled(true);
});
test.addEventListener('cancelled', () => {
  mainView.setRunning(false);
  mainView.setStatus('Test stopped', 'Press Run test to start again.');
});
test.addEventListener('failed', ({ detail: { error } }) => {
  mainView.setRunning(false);
  mainView.setStatus('The test could not finish', error.message);
});

mainView.onRun(() => {
  if (test.running) {
    test.cancel();
    return;
  }
  mainView.setRunning(true);
  mainView.setMoreInfoEnabled(false);
  mainView.showResult({});
  test.run();
});

mainView.onMoreInfo(() => {
  if (!lastResult) return;
  detailsView.render({
    result: lastResult,
    connection,
    ratings: rateUseCases(lastResult),
    subtitle: testedAgainst(),
  });
  showScreen('details');
});
detailsView.onBack(() => showScreen('main'));

theme.init();
theme.onChange(() => {
  if (!screens.details.hidden) detailsView.drawChart();
});

mainView.setStatus('Ready when you are', READY_TEXT);
api.connectionInfo()
  .then((info) => {
    connection = info;
    mainView.showConnection(info);
  })
  .catch(() => mainView.showConnectionUnavailable());
