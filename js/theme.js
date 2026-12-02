(() => {
  "use strict";
  const MODE_KEY = "campuspath-theme"; // Existing setting
  const PALETTE_KEY = "campuspath-palette";
  const modes = new Set(["system", "light", "dark"]);
  const palettes = new Set(["green", "contrast", "pink", "purple", "red", "blue", "orange"]);
  const device = window.matchMedia("(prefers-color-scheme: dark)");
  const root = document.documentElement;

  function read(key) {
    try { return localStorage.getItem(key); } catch (_) { return null; }
  }
  function write(key, value) {
    try { localStorage.setItem(key, value); return true; } catch (_) { return false; }
  }
  function cleanMode(value) { return modes.has(value) ? value : "system"; }
  function cleanPalette(value) {
    if (value === "white") return "contrast"; // Migrate the removed palette
    return palettes.has(value) ? value : "green";
  }
  let mode = cleanMode(read(MODE_KEY));
  let palette = cleanPalette(read(PALETTE_KEY));

 function apply() {
    const appearance = mode === "system" ? (device.matches ? "dark" : "light") : mode;
    root.dataset.theme = appearance;
    root.dataset.themeMode = mode;
    root.dataset.palette = palette;
  }
  function save(value) {
    mode = cleanMode(value);
    const persisted = write(MODE_KEY, mode);
    apply();
    return persisted;
  }
  function savePalette(value) {
    palette = cleanPalette(value);
    const persisted = write(PALETTE_KEY, palette);
    apply();
    return persisted;
  }

  function adoptBackendMode(value) {
    if (!modes.has(read(MODE_KEY)) && modes.has(value)) {
      save(value);
    }
  }
  if (device.addEventListener) device.addEventListener("change", apply);
  else if (device.addListener) device.addListener(apply);

  window.addEventListener("storage", event => {
    if (event.key === MODE_KEY || event.key === null) mode = cleanMode(read(MODE_KEY));
    if (event.key === PALETTE_KEY || event.key === null) palette = cleanPalette(read(PALETTE_KEY));
    apply();
  });
  window.addEventListener("pageshow", event => {
    if (event.persisted) {
      const storedMode = read(MODE_KEY);
      const storedPalette = read(PALETTE_KEY);
      if (modes.has(storedMode)) mode = storedMode;
      if (storedPalette !== null) palette = cleanPalette(storedPalette);
      apply();
    }
  });
  window.CampusPathTheme = {
    save, savePalette, adoptBackendMode,
    saved: () => mode,
    savedPalette: () => palette
  };
  apply();
})();
