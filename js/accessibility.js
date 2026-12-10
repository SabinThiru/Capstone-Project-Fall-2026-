(function () {
  "use strict";

  var KEY = "campuspath-accessibility";
  var root = document.documentElement;

  var DEFAULTS = {
    textScale: 100, 
    ttsEnabled: false,
    ttsRate: 1 
  };

  var TEXT_SCALES = [85, 100, 115, 130, 150];
  var RATES = [0.75, 1, 1.25, 1.5];

  function read() {
    try {
      return JSON.parse(localStorage.getItem(KEY)) || {};
    } catch (e) {
      return {};
    }
  }

  function write(values) {
    try {
      localStorage.setItem(KEY, JSON.stringify(values));
      return true;
    } catch (e) {
      return false;
    }
  }

  function pick(list, value, fallback) {
    return list.indexOf(value) !== -1 ? value : fallback;
  }

  function clean(input) {
    var v = input || {};
    return {
      textScale: pick(TEXT_SCALES, Number(v.textScale), DEFAULTS.textScale),
      ttsEnabled: v.ttsEnabled === true,
      ttsRate: pick(RATES, Number(v.ttsRate), DEFAULTS.ttsRate)
    };
  }
  function readSaved() {
    return clean(read());
  }