// Runs before the page paints so it never flashes the wrong theme.
// Kept as a plain script (not a module) so it blocks rendering; the key matches ui/theme.js.
(function applySavedTheme() {
  var theme = null;
  try {
    theme = localStorage.getItem('netcheck-theme');
  } catch (ignored) {
    // Storage can be blocked (private mode); fall back to the system setting.
  }
  if (theme !== 'light' && theme !== 'dark') {
    theme = window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }
  document.documentElement.dataset.theme = theme;
})();
