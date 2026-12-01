
(() => {
  "use strict";
  const MODE_KEY = "campuspath-theme"; // Existing setting
  const PALETTE_KEY = "campuspath-palette";
  const modes = new Set(["system", "light", "dark"]);
  const palettes = new Set(["green", "contrast", "pink", "purple", "red", "blue", "orange"]);
  const device = window.matchMedia("(prefers-color-scheme: dark)");
  const root = document.documentElement;

