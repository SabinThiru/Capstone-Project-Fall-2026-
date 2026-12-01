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
