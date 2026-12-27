const STORAGE_KEY = 'netcheck-theme'; // Same key as theme-init.js.

/** Switches between light and dark, remembers the choice and tells listeners. */
export class ThemeController {
  #root;
  #buttons;
  #listeners = new Set();

  constructor(root, buttons) {
    this.#root = root;
    this.#buttons = [...buttons];
  }

  get current() {
    return this.#root.dataset.theme;
  }

  init() {
    for (const button of this.#buttons) {
      button.addEventListener('click', () => this.set(button.dataset.themeChoice));
    }
    this.#syncButtons();
  }

  set(theme) {
    this.#root.dataset.theme = theme;
    try {
      localStorage.setItem(STORAGE_KEY, theme);
    } catch (ignored) {
      // Storage can be blocked; the choice then lasts until the page closes.
    }
    this.#syncButtons();
    this.#listeners.forEach((listener) => listener(theme));
  }

  onChange(listener) {
    this.#listeners.add(listener);
  }

  #syncButtons() {
    for (const button of this.#buttons) {
      button.setAttribute('aria-pressed', String(button.dataset.themeChoice === this.current));
    }
  }
}
