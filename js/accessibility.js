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

  var current = readSaved();

  // Read aloud feature
  var speechSupported =
    "speechSynthesis" in window && "SpeechSynthesisUtterance" in window;
  var widget = null;
  var playBtn = null;
  var statusEl = null;
  var speaking = false;
  var paused = false;
  var queue = [];
  var runId = 0;

  function chunkText(text) {
    var sentences = String(text).replace(/\s+/g, " ").match(/[^.!?]+[.!?]*\s*/g) || [];
    var chunks = [];
    var buffer = "";
    sentences.forEach(function (sentence) {
      if ((buffer + sentence).length > 220 && buffer) {
        chunks.push(buffer.trim());
        buffer = "";
      }
      buffer += sentence;
    });
    if (buffer.trim()) chunks.push(buffer.trim());
    return chunks;
  }

  function setPlayState(label, pressed) {
    if (!playBtn) return;
    playBtn.textContent = label;
    playBtn.setAttribute("aria-pressed", pressed ? "true" : "false");
  }
  function say(message) {
    if (statusEl) statusEl.textContent = message;
  }

  function stopSpeaking(announce) {
    if (!speechSupported) return;
    runId += 1;
    queue = [];
    speaking = false;
    paused = false;
    window.speechSynthesis.cancel();
    setPlayState("Read aloud", false);
    if (announce) say("Stopped reading.");
  }

  function speakNext(id) {
    if (id !== runId) return;
    if (!queue.length) {
      speaking = false;
      setPlayState("Read aloud", false);
      say("Finished reading.");
      return;
    }
    var utterance = new SpeechSynthesisUtterance(queue.shift());
    utterance.lang = root.lang || "en-US";
    utterance.rate = current.ttsRate;
    utterance.onend = function () { speakNext(id); };
    utterance.onerror = function (event) {
      if (event.error === "canceled" || event.error === "interrupted") return;
      stopSpeaking(false);
      say("Sorry, the page could not be read aloud.");
    };
    window.speechSynthesis.speak(utterance);
  }

  function speak(text) {
    var chunks = chunkText(text);
    if (!chunks.length) return false;
    stopSpeaking(false);
    queue = chunks;
    speaking = true;
    paused = false;
    setPlayState("Pause", true);
    speakNext(runId);
    return true;
  }
  function pageText() {
    var selected = window.getSelection ? String(window.getSelection()).trim() : "";
    if (selected) return selected;
    var area = document.querySelector("main") || document.body;
    return area.innerText || "";
  }

  function onPlayClick() {
    if (!speaking) {
      say(speak(pageText()) ? "Reading." : "There is nothing to read on this page.");
      return;
    }
    if (paused) {
      window.speechSynthesis.resume();
      paused = false;
      setPlayState("Pause", true);
      say("Resumed reading.");
    } else {
      window.speechSynthesis.pause();
      paused = true;
      setPlayState("Resume", true);
      say("Paused.");
    }
  }
  function buildWidget() {
    if (widget || !document.body) return;
    widget = document.createElement("div");
    widget.className = "cp-tts";
    widget.setAttribute("role", "group");
    widget.setAttribute("aria-label", "Read aloud controls");
    playBtn = document.createElement("button");
    playBtn.type = "button";
    playBtn.className = "cp-tts-btn";
    playBtn.textContent = "Read aloud";
    playBtn.setAttribute("aria-pressed", "false");
    playBtn.title = "Reads highlighted text, or the whole page if nothing is highlighted";
    playBtn.addEventListener("click", onPlayClick);
    var stopBtn = document.createElement("button");
    stopBtn.type = "button";
    stopBtn.className = "cp-tts-btn cp-tts-stop";
    stopBtn.textContent = "Stop";
    stopBtn.addEventListener("click", function () { stopSpeaking(true); });
    statusEl = document.createElement("span");
    statusEl.className = "cp-tts-status";
    statusEl.setAttribute("role", "status");
    statusEl.setAttribute("aria-live", "polite");
    widget.appendChild(playBtn);
    widget.appendChild(stopBtn);
    widget.appendChild(statusEl);
    document.body.appendChild(widget);
  }

  function syncWidget() {
    if (speechSupported && current.ttsEnabled) {
      buildWidget();
      if (widget) widget.hidden = false;
    } else {
      stopSpeaking(false);
      if (widget) widget.hidden = true;
    }
  }

  function apply(values) {
    current = clean(values);
    root.style.setProperty("--cp-text-scale", String(current.textScale / 100));
    syncWidget();
  }
  function preview(values) {
    apply(values);
  }
  function save(values) {
    var next = clean(values);
    apply(next);
    return write(next);
  }
  apply(current);
  document.addEventListener("DOMContentLoaded", syncWidget);

  window.addEventListener("storage", function (event) {
    if (event.key === KEY || event.key === null) apply(readSaved());
  });
  window.addEventListener("pageshow", function (event) {
    if (event.persisted) apply(readSaved());
  });
  window.addEventListener("pagehide", function () {
    if (speechSupported) window.speechSynthesis.cancel();
  });

  window.CampusPathAccessibility = {
    defaults: function () { return clean(DEFAULTS); },
    saved: readSaved,
    preview: preview,
    save: save,
    speechSupported: speechSupported
  };
})();