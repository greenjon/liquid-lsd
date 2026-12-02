// autopilot.js
// 24/7 Dual-Queue Autopilot (Foreground A/B Auto-VJ + Background Auto-BG) + Live Relay Client

import { embed } from './embedmode.js';
import { parseDeckPreset, parseFxChain, parseTransition } from './preset.js';
import { BeatFlywheel } from './beatclock.js';
import { chainFits, chainAnswers, dominantBand } from './pairing.js';
import { MandalaRecipes } from './mandala.js';

// Array.at / findLast need Safari 15.4; the TV supports Safari 15.0 (tools/compat.test.mjs).
const last = (a) => a[a.length - 1];

const RELAY_URL = 'wss://spaz.org/lsd-relay';
let relayEnabled = !embed;   // embed mode starts with it off (the host app turns it on with the `live` option)
let relaySocket = null;

// Wire protocol version this client speaks; see docs/developer/web_subsystem.md.
const PROTOCOL_VERSION = 2;

export const autopilotSettings = {
  fgPlaylist: 'default.lsdplay',
  bgPlaylist: 'default_bg.lsdplay',
  // Holds are counted in bars (4 beats) of the beat clock and every change lands on a bar line: the
  // crossfade starts `FadeBeats` before it and finishes on it. With no clear beat the clock runs at the
  // last tempo (120 BPM until there is one), so 16 bars is about 32 s.
  fgHoldBars: 16,
  fgFadeBeats: 4,
  fgPlaybackOrder: 'sequential',
  // AUTO ROLL (the VJ app via window.LSD; no TV control since v72): reroll the scene on air every this many bars of its hold; 0 = off.
  autoRollBars: 0,
  // FX chain / transition preset ids (web/catalog.json) the autopilot rotates through; a
  // playlist line `preset | chain` pins a chain to one preset. Empty = no FX / plain crossfade.
  fxChains: [],
  transitions: [],
  // Transition preset for the cut on a drop (a single flash, kept out of the regular rotation).
  dropTransition: null,
  // Sources too heavy for integrated GPUs and phones: their presets only rotate when the GPU probe
  // (renderer.js, at power-on) renders `gpuProbe.source` at width x height in at most maxMs per frame.
  heavySources: [],
  gpuProbe: null,
  fxPlaybackOrder: 'sequential',
  bgHoldBars: 32,
  bgFadeBeats: 8,
  bgPlaybackOrder: 'sequential',
  audioStreamUrl: 'https://radio.spaz.org:8060/radio.ogg',
  fallbackBpm: 120.0
};

export const autopilotState = {
  // Active Decks
  deckA: null,
  deckB: null,
  deckBG: null,
  mixer: {
    mode: 0,
    balance: 0.0, // 0.0 = Deck A, 1.0 = Deck B
    alpha: 1.0,
    bloom: 0.0
  },
  bgAlpha: 1.0,
  masterAlpha: 1.0,
  isLiveBroadcast: false,
  broadcaster: null,   // the live broadcaster's name, if they set one
  // Viewer HOLD: the foreground scene stays until it is released (the background keeps changing).
  hold: false,
  // Flywheel following the broadcaster's beat clock; `clock.read(performance.now())` is the beat position.
  clock: new BeatFlywheel()
};

// Internal Playlist & State Machines
// Beat positions (the beat clock the modulators read) drive both layers. The next preset is built
// during the hold, so the change starts exactly on its beat instead of after a fetch.
let lastBeats = 0;

let fgPlaylist = [];
let fgPlaylistIdx = 0;
let fgActiveDeck = 'A'; // 'A' or 'B'
let fgTransitionState = 'hold'; // 'hold' | 'crossfading'
let fgSwitchAt = 0;        // beat the next crossfade starts on
let fgFadeStart = 0;
let fgFadeStartBalance = 0.0;
let fgFadeTargetBalance = 0.0;
let fgNext = null;         // {line, deck, transition} built ahead of the switch
let fgPreparing = false;
let fgHoldStart = 0;       // beat the current scene finished fading in
const fgHistory = [];      // scenes that have been on air, newest last (a channel coming back keeps its chain)
const HISTORY_MAX = 50;
let fgStarted = false;     // startup is over: a scene is on air, or there is no playlist to tune to (nowShowing().tuning)
let tagsReady = false;     // every playlist preset's tags and source are known (loadPresetTags)
let catalogComplete = false; // ...and the background playlist is in: contentCatalog() is final (`lsd-catalog-ready`)

let bgPlaylist = [];
let bgPlaylistIdx = 0;
let bgOnAir = '';               // the background playlist line on screen (nowShowing, the OSD)
let bgTransitionState = 'hold'; // 'hold' | 'fade_out' | 'fade_in'
let bgSwitchAt = 0;
let bgFadeStart = 0;
let bgNext = null;
let bgPreparing = false;
let bgPicked = null;            // the line BACKGROUND / B asked for, until it is on air (steps go on from it)
let bgResume = '';              // the line on air when BG CHANGES went OFF: it comes back with the next mode

/** Beat the next change starts on: `fadeBeats` before the first bar line at least `holdBars` from `beats`. */
export function nextSwitchBeat(beats, holdBars, fadeBeats) {
  const barLine = Math.ceil((beats + holdBars * 4) / 4) * 4;
  return Math.max(beats, barLine - fadeBeats);
}

// A fetch that gives up on a request after FETCH_TIMEOUT_MS and asks again (FETCH_TRIES in all): on a bad
// mobile connection one stalled request would otherwise hold up whatever waits on it (the first scene) for
// minutes, and asking again usually gets an answer at once. An HTTP error is returned, not retried.
const FETCH_TIMEOUT_MS = 8000;
const FETCH_TRIES = 3;
export async function fetchTimed(url, ms = FETCH_TIMEOUT_MS) {
  const timed = typeof AbortSignal !== 'undefined' && AbortSignal.timeout;
  for (let attempt = 1; ; attempt++) {
    try {
      return await fetch(url, timed ? { signal: AbortSignal.timeout(ms) } : undefined);
    } catch (err) {
      if (!timed || attempt >= FETCH_TRIES) throw err;
      console.warn(`[autopilot] ${url}: ${err.name}, asking again`);
    }
  }
}

/** A JSON file fetched once for the whole page: renderer.js and the autopilot both read catalog.json and the
 *  Mandala recipe table at startup. Rejects (and is forgotten, to be tried again) if it can't be had. */
const sharedJsonCache = new Map();
export function sharedJson(url) {
  if (!sharedJsonCache.has(url)) {
    const p = fetchTimed(url).then((res) => { if (!res.ok) throw new Error(`${url}: HTTP ${res.status}`); return res.json(); });
    sharedJsonCache.set(url, p);
    p.catch(() => sharedJsonCache.delete(url));
  }
  return sharedJsonCache.get(url);
}

// Preset Caches
const presetCache = new Map();

async function fetchPreset(nameOrPath) {
  let path = nameOrPath.trim();
  if (!path.startsWith('/') && !path.startsWith('http') && !path.startsWith('library/') && !path.startsWith('presets/')) {
    path = `presets/${path}`;
  }
  if (!path.endsWith('.lsd') && !path.endsWith('.json')) {
    path = `${path}.lsd`;
  }

  if (presetCache.has(path)) return presetCache.get(path);

  try {
    const res = await fetchTimed(path);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = await res.json();
    presetCache.set(path, data);
    return data;
  } catch (err) {
    console.warn(`[autopilot] Failed to fetch preset '${path}':`, err.message);
    return null;
  }
}

async function loadPlaylistFile(filename) {
  let path = filename.trim();
  if (!path.startsWith('/') && !path.startsWith('http') && !path.startsWith('library/') && !path.startsWith('playlists/')) {
    path = `playlists/${path}`;
  }
  if (!path.endsWith('.lsdplay') && !path.endsWith('.json')) {
    path = `${path}.lsdplay`;
  }

  try {
    const res = await fetchTimed(path);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const text = await res.text();
    const lines = text.split(/\r?\n/)
      .map(l => l.trim())
      .filter(l => l.length > 0 && !l.startsWith('#'));
    return lines;
  } catch (err) {
    console.warn(`[autopilot] Failed to load playlist '${path}':`, err.message);
    return [];
  }
}

function getNextIndex(currentIdx, length, order) {
  if (length <= 1) return 0;
  if (order === 'shuffle' || order === 'random') {
    let next;
    do {
      next = Math.floor(Math.random() * length);
    } while (next === currentIdx && length > 1);
    return next;
  }
  return (currentIdx + 1) % length;
}

// Content catalog (web/catalog.json): FX chain and transition presets by id.
let catalog = { fxChains: [], transitionPresets: [] };
let mandalaRecipes = null; // MandalaRecipes, loaded at startup for the recipe roll
const contentCache = new Map();
let fxIdx = -1;
let transitionIdx = -1;

// The cache holds the promise, so a file asked for again while it is still on its way is fetched once
// (pickChain asks for a few candidates ahead); a failed fetch is dropped from it, to be tried again.
function fetchContent(list, id) {
  const entry = list.find((e) => e.id === id);
  if (!entry) { console.warn(`[autopilot] Unknown content id '${id}'`); return Promise.resolve(null); }
  if (!contentCache.has(entry.file)) {
    const p = loadContent(entry.file);
    contentCache.set(entry.file, p);
    p.then((data) => { if (!data && contentCache.get(entry.file) === p) contentCache.delete(entry.file); });
  }
  return contentCache.get(entry.file);
}

async function loadContent(file) {
  try {
    const res = await fetchTimed(file);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return await res.json();
  } catch (err) {
    console.warn(`[autopilot] Failed to fetch '${file}':`, err.message);
    return null;
  }
}

// A preset that could not be fetched is left out of the picks for a while (playable()), rather than going
// on air as a default Mandala under its name.
const UNAVAILABLE_MS = 60000;
const unavailable = new Map(); // preset name -> performance.now() it failed
const markUnavailable = (name) => unavailable.set(name, performance.now());
const isUnavailable = (name) => {
  const at = unavailable.get(name);
  if (at === undefined) return false;
  if (performance.now() - at < UNAVAILABLE_MS) return true;
  unavailable.delete(name);
  return false;
};

/**
 * A playlist line `preset` or `preset | fxchain` -> deck state: the preset's source and
 * parameters plus an FX chain (the pinned one, else the next in the settings rotation).
 * Rejects if the preset can't be fetched (and marks it unavailable for a while).
 */
async function buildDeck(line, background = false) {
  const [presetName, pinned] = line.split('|').map((p) => p.trim());
  const raw = await fetchPreset(presetName);
  if (!raw) {
    markUnavailable(presetName);
    throw new Error(`preset '${presetName}' is unavailable`);
  }
  const deck = parseDeckPreset(raw, Math.random, { mandalaRecipes });
  deck.raw = raw;    // the preset as stored, for ROLL
  deck.tags = raw?.tags ?? [];
  deck.dominant = dominantBand(raw); // the band the scene mostly follows (pairing.js)
  deck.pinned = pinned ?? null;
  deck.background = background; // a locked chain (lockChain) is for the scenes, not the backgrounds
  let dto = null;
  if (!effectsOn) dto = null;
  else if (lockedChain && !background) dto = await fetchContent(catalog.fxChains, lockedChain);
  else if (pinned && pinned !== 'none') dto = await fetchContent(catalog.fxChains, pinned);
  else if (!pinned) dto = await pickChain(deck.tags, deck.dominant);
  applyChain(deck, dto);
  deck.fxStripped = !effectsOn;   // EFFECTS OFF: gets its chain when they come back on
  return deck;
}

/**
 * Next chain in the settings rotation that suits a preset with these tags (pairing.js); null if none does.
 * EFFECTS RANDOM: any chain in the rotation, picked at random, whatever the scene (reduced motion still applies).
 */
const CHAIN_LOOKAHEAD = 4;   // chain candidates fetched at once
async function pickChain(tags, dominant = null) {
  const n = autopilotSettings.fxChains.length;
  const calmOk = (c) => !(reducedMotion && (c.tags ?? []).some((t) => CALM_SKIP_CHAIN_TAGS.includes(t)));
  if (effectsRandom) {
    const ids = [...autopilotSettings.fxChains];
    for (let i = ids.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [ids[i], ids[j]] = [ids[j], ids[i]]; }
    for (const id of ids) {
      const candidate = await fetchContent(catalog.fxChains, id);
      if (candidate && calmOk(candidate)) return candidate;
    }
    return null;
  }
  let fallback = null;
  // The rotation's next n picks, worked out up front so a few can be fetched side by side: on a slow
  // connection asking for one candidate after another held up the first scene by a round trip each.
  const order = [];
  for (let k = fxIdx, tries = 0; tries < n; tries++) order.push(k = getNextIndex(k, n, autopilotSettings.fxPlaybackOrder));
  const ids = order.map((i) => autopilotSettings.fxChains[i]);
  for (let tries = 0; tries < n; tries++) {
    for (const id of ids.slice(tries + 1, tries + CHAIN_LOOKAHEAD)) fetchContent(catalog.fxChains, id);
    fxIdx = order[tries];
    const candidate = await fetchContent(catalog.fxChains, ids[tries]);
    if (!candidate || !calmOk(candidate) || !chainFits(tags, candidate)) continue;
    if (chainAnswers(tags, dominant, candidate)) return candidate;  // follows another part of the music
    fallback ??= candidate;
  }
  return fallback;
}

// -------------------------------------------------------
// Reduced motion (ui.js: the MENU setting, or the system's prefers-reduced-motion): no hard scenes, no
// flashing chains or transitions, no cut on the drop, crossfades twice as long. ui.js also caps REACT.
// -------------------------------------------------------
let reducedMotion = false;
export function setReducedMotion(on) {
  if (!!on === reducedMotion) return;
  reducedMotion = !!on;
  if (reducedMotion) { fgPrepareToken++; fgPreparing = false; fgNext = null; dropLook = null; } // rebuild the queued scene calmly
}
const CALM_SKIP_LOOK_TAGS = ['hard'];
const CALM_SKIP_CHAIN_TAGS = ['strobe', 'glitch'];
const FLASH_TRANSITIONS = ['luminous_flash', 'cyber_datamosh', 'film_burn'];

function applyChain(deck, dto) {
  Object.assign(deck, dto ? parseFxChain(dto) : { fx: [], fxDryWet: undefined });
  deck.chainName = dto?.name ?? null;
  deck.chainDto = dto ?? null;   // the chain as stored, for ROLL
}

/** Picks the transition for the next foreground crossfade from the settings rotation. */
async function pickTransition() {
  if (lockedTransition) {
    const dto = await fetchContent(catalog.transitionPresets, lockedTransition);
    if (dto) return parseTransition(dto);
  }
  const n = autopilotSettings.transitions.length;
  if (n === 0) return { transition: 'linear_crossfade', transitionParams: {} };
  for (let tries = 0; tries < n; tries++) {
    transitionIdx = getNextIndex(transitionIdx, n, autopilotSettings.fxPlaybackOrder);
    const dto = await fetchContent(catalog.transitionPresets, autopilotSettings.transitions[transitionIdx]);
    const t = dto ? parseTransition(dto) : null;
    if (t && !(reducedMotion && FLASH_TRANSITIONS.includes(t.transition))) return t;
  }
  return { transition: 'linear_crossfade', transitionParams: {} };
}

// -------------------------------------------------------
// State machine updates
// -------------------------------------------------------
export function tickAutopilot(dt, beats, music = {}) {
  if (autopilotState.isLiveBroadcast) return;
  lastBeats = beats;
  lastMusic = music;
  if (followMusic) followSections(beats, music);
  tickRoll(beats);
  tickAutoRoll(beats);
  if (fgSwitchAt === null) fgSwitchAt = nextSwitchBeat(beats, 0, 0);
  if (bgSwitchAt === null) bgSwitchAt = nextSwitchBeat(beats, 0, 0);

  // 1. Foreground A/B crossfade, on the bar line
  if (fgPlaylist.length > 0) {
    if (fgTransitionState === 'hold') {
      if (tagsReady) prepareForeground(); // until then a heavy scene could slip past runnable()
      if (!autopilotState.hold && beats >= fgSwitchAt && fgNext) startForegroundCrossfade(beats);
    } else {
      const fade = Math.max(0.25, fgFadeLen);
      const progress = Math.min(1.0, Math.max(0, (beats - fgFadeStart) / fade));
      const t = progress * progress * (3.0 - 2.0 * progress); // smooth Hermite blend
      autopilotState.mixer.balance = fgFadeStartBalance + (fgFadeTargetBalance - fgFadeStartBalance) * t;
      if (progress >= 1.0) {
        finishForegroundCrossfade(beats);
      }
    }
  }

  // 2. Background dip to black: out over the first half of the fade, the swap, in over the second
  if (bgPlaylist.length > 0) {
    const half = Math.max(0.25, bgFadeLen * 0.5);
    switch (bgTransitionState) {
      case 'hold':
        if (bgMode === 'hold' && beats >= bgSwitchAt && bgRefreshDue()) { refreshHeldBackground(); break; }
        prepareBackground();
        if (bgMode === 'scenes' && beats >= bgSwitchAt && bgNext) startBackgroundChange(beats, autopilotSettings.bgFadeBeats);
        break;
      case 'off':
        // BG CHANGES back on: the next background fades in from black.
        if (bgMode === 'off') break;
        if (!bgNext && !bgPreparing) {
          const back = bgPlaylist.indexOf(bgResume);
          prepareBackground(back >= 0 && playable(bgResume) ? back : null);
        }
        if (bgNext) {
          autopilotState.deckBG = bgNext.deck;
          bgOnAir = bgNext.line;
          if (bgPicked === bgOnAir) bgPicked = null;
          bgNext = null;
          bgFadeLen = 4;
          bgTransitionState = 'fade_in';
          bgFadeStart = beats;
          announceBackground();
        }
        break;
      case 'fade_out':
        autopilotState.bgAlpha = Math.max(0.0, 1.0 - (beats - bgFadeStart) / half);
        if (autopilotState.bgAlpha <= 0.0) {
          if (bgMode === 'off' || !bgNext) {   // BG CHANGES OFF: stays black, and is not rendered
            autopilotState.deckBG = null;
            if (bgOnAir) bgResume = bgOnAir;
            bgOnAir = '';
            bgNext = null;
            bgTransitionState = 'off';
            break;
          }
          autopilotState.deckBG = bgNext.deck;
          bgOnAir = bgNext.line;
          if (bgPicked === bgOnAir) bgPicked = null;
          console.log(`[autopilot] Background: ${bgNext.line}`);
          announceBackground();
          bgNext = null;
          bgTransitionState = 'fade_in';
          bgFadeStart = beats;
        }
        break;
      case 'fade_in':
        autopilotState.bgAlpha = Math.min(1.0, (beats - bgFadeStart) / half);
        if (autopilotState.bgAlpha >= 1.0) {
          bgTransitionState = 'hold';
          bgSwitchAt = nextSwitchBeat(beats, autopilotSettings.bgHoldBars, autopilotSettings.bgFadeBeats);
        }
        break;
    }
  }
}

// renderer.js registers a function that loads and compiles a deck's shaders; prepared scenes are warmed
// with it during the hold, so the new scene's source and effects are ready the frame its crossfade starts.
let prewarm = () => {};
export function setPrewarm(fn) { prewarm = fn; }

/**
 * Builds the next foreground scene (and its FX chain and transition) ahead of the switch: the next
 * playlist line, or `line` when the music asks for a particular kind of scene. A newer request
 * supersedes one still being built.
 */
let fgPrepareToken = 0;
function prepareForeground(line = null) {
  if (!line && (fgNext || fgPreparing || fgPlaylist.length === 0)) return null;
  const token = ++fgPrepareToken;
  fgPreparing = true;
  if (!line) {
    const order = autopilotSettings.fgPlaybackOrder;
    const tempo = followMusic && lastMusic.locked && lastMusic.bpm && (order === 'random' || order === 'shuffle');
    const weights = tempo ? fgPlaylist.map((l) => (playable(l) ? tempoWeight(presetTags.get(l) ?? [], lastMusic.bpm) : 0)) : null;
    const pick = weights ? weightedPick(fgPlaylist, weights, fgPlaylistIdx) : -1;
    fgPlaylistIdx = pick >= 0 ? pick : nextPlayable(fgPlaylistIdx, fgPlaylist, order);
    line = fgPlaylist[fgPlaylistIdx];
    if (isUnavailable(presetName(line))) { fgPreparing = false; return null; } // nothing else to try yet: wait
  }
  return buildLook(line).then((look) => {
    if (token !== fgPrepareToken) return;
    fgNext = look;
    prewarm(look.deck, look.transition);
  }).catch((err) => console.warn(`[autopilot] ${err.message}`))
    .finally(() => { if (token === fgPrepareToken) fgPreparing = false; });
}

async function buildLook(line) {
  const [deck, transition] = await Promise.all([buildDeck(line), pickTransition()]);
  return { line, deck, transition };
}

// -------------------------------------------------------
// Following the music's sections (energy.js via dsp.js): in a breakdown the next bar line brings a calm
// or building scene; when the drop lands, a hard scene cuts in on it.
// -------------------------------------------------------
const CALM_TAGS = ['ambient', 'build'];
const DROP_TAGS = ['hard', 'bass-gated'];
const presetTags = new Map(); // playlist line -> preset tags
const presetSource = new Map(); // playlist line -> source id

// Heavy sources stay out until the GPU probe says this machine can take them (setHeavyAllowed).
let heavyAllowed = false;
export function setHeavyAllowed(on) { heavyAllowed = !!on; }
// A build without photos (an app that bundles the engine without the gallery: gallery.json lists none) never
// picks the photo-gallery background.
let galleryAllowed = true;
const galleryOk = (line) => presetSource.get(line) !== 'gallery' || galleryAllowed;
const runnable = (line) => (heavyAllowed || !autopilotSettings.heavySources.includes(presetSource.get(line)))
  && galleryOk(line)
  && !(reducedMotion && (presetTags.get(line) ?? []).some((t) => CALM_SKIP_LOOK_TAGS.includes(t)));
const playable = (line) => runnable(line) && !skipped.has(presetName(line)) && !isUnavailable(presetName(line));
const presetName = (line) => (line ?? '').split('|')[0].trim();

// -------------------------------------------------------
// Tempo-aware picks: with a locked beat, a random pick leans towards scenes that suit the tempo (slow:
// ambient, groove, mid; fast: hard, kick, hat). A weighting, not a filter, so every scene still comes up.
// -------------------------------------------------------
let lastMusic = {};
export function tempoWeight(tags, bpm) {
  const has = (...t) => t.some((x) => tags.includes(x));
  if (bpm < 95) return has('ambient', 'groove', 'mid') ? 3 : has('hard') ? 0.3 : 1;
  if (bpm <= 125) return has('groove') ? 2 : 1;
  return has('hard', 'kick', 'hat') ? 2.5 : has('ambient') ? 0.5 : 1;
}

/** Weighted random index into `list` among playable lines other than `current` (`rand` for tests). */
export function weightedPick(list, weights, current, rand = Math.random) {
  let total = 0;
  for (let i = 0; i < list.length; i++) if (i !== current) total += weights[i];
  if (total <= 0) return -1;
  let r = rand() * total;
  for (let i = 0; i < list.length; i++) {
    if (i === current) continue;
    r -= weights[i];
    if (r <= 0) return i;
  }
  return list.length - 1 === current ? list.length - 2 : list.length - 1;
}

/** Next index in `list` (as getNextIndex) whose scene this machine can play; the plain next one if none can. */
function nextPlayable(idx, list, order) {
  let next = idx;
  for (let tries = 0; tries < list.length; tries++) {
    next = getNextIndex(next, list.length, order);
    if (playable(list[next])) return next;
  }
  return getNextIndex(idx, list.length, order);
}
let lastSection = 'normal';
let lastDrops = 0;
let dropLook = null;          // hard scene built when the breakdown starts, ready for the drop

/** A random line from both playlists whose preset has one of `tags`, not the scene on air. */
function pickLine(tags) {
  const current = last(fgHistory)?.line;
  const pool = [...new Set([...fgPlaylist, ...bgPlaylist])]
    .filter((l) => l !== current && playable(l) && (presetTags.get(l) ?? []).some((t) => tags.includes(t)));
  return pool.length ? pool[Math.floor(Math.random() * pool.length)] : null;
}

let calmForBreakdown = false;  // the scene on air (or queued) was brought in by a breakdown
let calmWaiting = false;       // ...and is queued, not yet fading in: a fade already running must not push it back 16 bars
function followSections(beats, { section = 'normal', drops = 0 }) {
  if (section !== lastSection) {
    lastSection = section;
    if (section === 'breakdown' && !autopilotState.hold && fgPlaylist.length) {
      const calm = pickLine(CALM_TAGS);
      if (calm) {
        fgNext = null;
        prepareForeground(calm);
        fgSwitchAt = nextSwitchBeat(beats, 0, autopilotSettings.fgFadeBeats);
        calmForBreakdown = true;
        calmWaiting = true;
      }
      const hard = pickLine(DROP_TAGS);
      dropLook = null;
      if (hard) {
        Promise.all([buildLook(hard), dropTransition()]).then(([look, flash]) => {
          if (flash) look.transition = flash;
          dropLook = look;
          prewarm(look.deck, look.transition);
        }).catch((err) => console.warn(`[autopilot] ${err.message}`));
      }
      console.log('[autopilot] Breakdown');
    }
  }
  if (drops !== lastDrops) {
    lastDrops = drops;
    if (dropLook && !autopilotState.hold && !reducedMotion) {
      console.log('[autopilot] Drop');
      settleCrossfade();
      fgPrepareToken++;          // drop anything still being prepared
      fgPreparing = false;
      fgNext = dropLook;
      dropLook = null;
      startForegroundCrossfade(beats, 0.5); // a cut on the drop, not a fade
      calmForBreakdown = false;
    }
  }
  // The energy came back without a drop (a short dip): the calm scene goes again at the next bar line.
  if (section === 'normal' && calmForBreakdown && drops === lastDrops) {
    calmForBreakdown = false;
    if (!autopilotState.hold) {
      fgPrepareToken++;
      fgPreparing = false;
      fgNext = null;
      fgSwitchAt = nextSwitchBeat(beats, 0, autopilotSettings.fgFadeBeats);
    }
  }
}

async function dropTransition() {
  if (!autopilotSettings.dropTransition) return null;
  const dto = await fetchContent(catalog.transitionPresets, autopilotSettings.dropTransition);
  return dto ? parseTransition(dto) : null;
}

/** Learns one playlist line's tags and source (runnable() needs the source); false if its preset can't be had. */
async function learnPreset(line) {
  if (presetSource.has(line)) return true;
  const raw = await fetchPreset(presetName(line));
  if (!raw) { markUnavailable(presetName(line)); return false; }
  presetTags.set(line, raw.tags ?? []);
  presetSource.set(line, raw.visualSourceType ?? null);
  return true;
}

/** Loads every playlist preset's tags (cached), so section changes can pick a fitting scene. */
// A few at a time, so a channel change (or a shader the scene on air needs) isn't queued behind them:
// browsers ask an HTTP/1.1 server (spaz.org) for at most six files at once.
async function loadPresetTags(lines = [...fgPlaylist, ...bgPlaylist]) {
  const todo = [...new Set(lines)];
  const worker = async () => { for (let line = todo.shift(); line !== undefined; line = todo.shift()) await learnPreset(line); };
  await Promise.all(Array.from({ length: 3 }, worker));
}

/**
 * The first of playlist indices `order` whose scene this machine can play, learning each unknown one's source
 * on the way (until loadPresetTags has them all); -1 if none can. Lets the first scene and channel changes
 * go ahead without waiting for every preset.
 */
async function firstPlayable(order) {
  for (const i of order) {
    const line = fgPlaylist[i];
    if (!tagsReady && !presetSource.has(line) && !(await learnPreset(line))) continue;
    if (playable(line)) return i;
  }
  return -1;
}
const shuffled = (list) => {
  const a = [...list];
  for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [a[i], a[j]] = [a[j], a[i]]; }
  return a;
};

let bgPrepareToken = 0;
function prepareBackground(idx = null) {
  if (idx === null && (bgNext || bgPreparing || bgPlaylist.length === 0)) return null;
  const token = ++bgPrepareToken;
  bgPreparing = true;
  bgPlaylistIdx = idx ?? nextPlayable(bgPlaylistIdx, bgPlaylist, autopilotSettings.bgPlaybackOrder);
  const line = bgPlaylist[bgPlaylistIdx];
  if (idx === null && isUnavailable(presetName(line))) { bgPreparing = false; return null; } // nothing else to try yet
  return buildDeck(line, true).then((deck) => {
    if (token !== bgPrepareToken) return false;
    bgNext = { line, deck };
    prewarm(deck, null);
    return true;
  }).catch((err) => { console.warn(`[autopilot] ${err.message}`); return false; })
    .finally(() => { if (token === bgPrepareToken) bgPreparing = false; });
}

// HOLD keeps the background but not its effects: every 2x TIME the line on air is built again (the next FX
// chain from the rotation, its random values rolled) and comes back in through the usual dip to black. A
// line with its own chain (`preset | chain`, or `| none`) would come back the same, so it is left alone.
let bgRefresh = false;   // a rebuild of the background on air is being fetched
const bgRefreshDue = () => effectsOn && !!bgOnAir && !bgPicked && !bgOnAir.includes('|') && !bgRefresh;
function refreshHeldBackground() {
  const idx = bgPlaylist.indexOf(bgOnAir);
  const later = () => { bgSwitchAt = nextSwitchBeat(lastBeats, autopilotSettings.bgHoldBars, autopilotSettings.bgFadeBeats); };
  if (idx < 0) { later(); return; }
  bgRefresh = true;
  bgNext = null;   // the next line the rotation queued; it is queued again after
  Promise.resolve(prepareBackground(idx)).then((ok) => {
    bgRefresh = false;
    if (ok && bgMode === 'hold' && bgTransitionState === 'hold' && bgNext?.line === bgOnAir && !autopilotState.isLiveBroadcast) {
      startBackgroundChange(lastBeats, autopilotSettings.bgFadeBeats);
    } else later();
  });
}

let bgFadeLen = 8;          // beats this background change takes (a dip to black and back)
function startBackgroundChange(beats, fadeBeats) {
  bgFadeLen = fadeBeats;
  bgTransitionState = 'fade_out';
  bgFadeStart = beats;
}

function announceBackground() {
  if (typeof window !== 'undefined') window.dispatchEvent(new CustomEvent('lsd-background', { detail: nowShowing() }));
}

let fgFadeLen = 4;          // beats this crossfade takes
function startForegroundCrossfade(beats, fadeBeats = autopilotSettings.fgFadeBeats) {
  finishRoll();
  calmWaiting = false;
  fgFadeLen = reducedMotion ? fadeBeats * 2 : fadeBeats;
  const { line, deck, transition } = fgNext;
  fgNext = null;
  Object.assign(autopilotState.mixer, transition);
  // Load the next preset onto the off-air deck and fade the crossfader over to it.
  fgFadeStartBalance = autopilotState.mixer.balance;
  if (fgActiveDeck === 'A') {
    autopilotState.deckB = deck;
    fgFadeTargetBalance = 1.0;
    fgActiveDeck = 'B';
  } else {
    autopilotState.deckA = deck;
    fgFadeTargetBalance = 0.0;
    fgActiveDeck = 'A';
  }
  fgFadeStart = beats;
  fgTransitionState = 'crossfading';
  fgHistory.push({ line, deck, transition });
  if (fgHistory.length > HISTORY_MAX) fgHistory.shift();
  console.log(`[autopilot] Crossfading to FG: ${line} (Deck ${fgActiveDeck})`);
  announce();
}

function finishForegroundCrossfade(beats) {
  autopilotState.mixer.balance = fgFadeTargetBalance;
  fgTransitionState = 'hold';
  fgHoldStart = beats;
  fgSwitchAt = nextSwitchBeat(beats, calmWaiting ? 0 : autopilotSettings.fgHoldBars, autopilotSettings.fgFadeBeats);
  planAutoRoll(beats);
}

/** The next change after the current hold, or the next bar line if that has already passed. */
function replanForeground() {
  const { fgHoldBars, fgFadeBeats } = autopilotSettings;
  fgSwitchAt = Math.max(nextSwitchBeat(fgHoldStart, fgHoldBars, fgFadeBeats), nextSwitchBeat(lastBeats, 0, fgFadeBeats));
}

/** What is on air, for the on-screen display: {name, chain, channel, channels}. Fires `lsd-now-showing`. */
export function nowShowing() {
  const deck = fgActiveDeck === 'A' ? autopilotState.deckA : autopilotState.deckB;
  const line = last(fgHistory)?.line ?? fgPlaylist[fgPlaylistIdx] ?? '';
  const name = line.split('|')[0].trim();
  const background = bgOnAir.split('|')[0].trim() || null;
  const backgroundPicked = (bgPicked ?? bgOnAir).split('|')[0].trim() || null;   // BACKGROUND's row: where a step is going
  return { name, chain: deck?.chainName ?? null, background, backgroundPicked, channel: fgPlaylist.indexOf(line) + 1, channels: fgPlaylist.length,
    skipped: skipped.has(name), effects: effectsOn, bgMode, tuning: !fgStarted && fgHistory.length === 0 };
}

function announce() {
  if (typeof window !== 'undefined') window.dispatchEvent(new CustomEvent('lsd-now-showing', { detail: nowShowing() }));
}

// -------------------------------------------------------
// Viewer controls (ui.js). All of them do nothing during a live broadcast.
// -------------------------------------------------------

/** Ends a crossfade in progress at once, so a control acts on a settled pair of decks. */
function settleCrossfade() {
  if (fgTransitionState === 'crossfading') finishForegroundCrossfade(lastBeats);
}

/**
 * CH up / down: the playable scene `dir` (+1 / -1) channels from the one on air (or the one being tuned
 * to), in playlist order, now. A scene that was on air before comes back with the chain it had.
 */
let fgTuning = null;       // the line a channel change is building, so quick presses keep counting
async function changeChannel(dir) {
  const n = fgPlaylist.length;
  if (autopilotState.isLiveBroadcast || n === 0) return;
  const from = fgPlaylist.indexOf(fgTuning ?? last(fgHistory)?.line);
  const start = from < 0 ? fgPlaylistIdx : from;
  const order = Array.from({ length: n }, (_, k) => (((start + dir * (k + 1)) % n) + n) % n);
  const idx = order.find((i) => tagsReady && playable(fgPlaylist[i])) ?? await firstPlayable(order);
  // A preset that can't be fetched is now marked unavailable: the next press-worth of channels is tried.
  if (await tuneChannel(idx >= 0 ? idx : order[0]) === 'failed' && order.some((i) => playable(fgPlaylist[i]))) return changeChannel(dir);
}

/** R: a playable channel picked at random, never the one on air (or being tuned to). */
async function randomChannel(rand = Math.random) {
  const n = fgPlaylist.length;
  if (autopilotState.isLiveBroadcast || n === 0) return;
  const current = fgTuning ?? last(fgHistory)?.line;
  if (!tagsReady) {
    // Some sources still unknown: try a random order, learning as it goes.
    const idx = await firstPlayable(shuffled([...fgPlaylist.keys()].filter((i) => fgPlaylist[i] !== current)));
    if (idx < 0) return;
    if (await tuneChannel(idx) === 'failed') return randomChannel(rand);
    return;
  }
  const choices = [];
  for (let i = 0; i < n; i++) if (fgPlaylist[i] !== current && playable(fgPlaylist[i])) choices.push(i);
  if (!choices.length) return;
  if (await tuneChannel(choices[Math.floor(rand() * choices.length)]) === 'failed') return randomChannel(rand);
}

/** Puts playlist line `idx` on air now (shared by CH up / down and R); 'failed' if its preset can't be had. */
async function tuneChannel(idx) {
  const line = fgPlaylist[idx];
  fgPlaylistIdx = idx;
  fgNext = null;
  if (fgTuning) {
    fgPrepareToken++;        // drop the change still being built
    fgPreparing = false;
    fgTuning = null;
  }
  if (line === last(fgHistory)?.line) return; // back to the one on air (or the only channel)
  const seen = [...fgHistory].reverse().find((h) => h.line === line);
  if (seen) {
    // Back with the chain it had, but a fresh transition (reduced motion may have come on since).
    fgNext = { ...seen, transition: await pickTransition() };
    // A locked chain (lockChain) wins over the chain it had.
    if (effectsOn && (seen.deck.fxStripped || (lockedChain && seen.deck.chainName !== lockedChainName()))) await rechain(seen.deck);
    if (fgTuning) return; // a newer press is building another channel
  } else {
    fgTuning = line;
    await prepareForeground(line);
    if (fgTuning !== line) return; // a later press took over
    fgTuning = null;
    if (fgNext?.line !== line && isUnavailable(presetName(line))) return 'failed';
  }
  settleCrossfade();
  if (fgNext?.line === line && !autopilotState.isLiveBroadcast) startForegroundCrossfade(lastBeats);
}

export const advanceForeground = () => changeChannel(1);
export const previousForeground = () => changeChannel(-1);
export const randomForeground = () => randomChannel();

/** Puts the next suitable FX chain on the scene on air, now. */
export async function nextFxChain() {
  if (autopilotState.isLiveBroadcast) return;
  if (!effectsOn) return 'off';
  const deck = fgActiveDeck === 'A' ? autopilotState.deckA : autopilotState.deckB;
  if (!deck) return;
  finishRoll();
  applyChain(deck, await pickChain(deck.tags ?? [], deck.dominant));
  prewarm(deck, null);
  announce();
}

/** MOTION › SLIDES (renderer.js): no scene crossfade is under way. */
export const sceneSettled = () => fgTransitionState === 'hold';
/** ...and the background is not dipping out or in. */
export const backgroundSettled = () => bgTransitionState === 'hold' || bgTransitionState === 'off';

/** HOLD: keep the current scene until released; on release the scene changes at the next bar line due. */
export function setHold(on) {
  autopilotState.hold = !!on;
  if (!on) replanForeground();
}

/** How long a scene holds, in bars; the background holds twice as long. */
let viewerHoldBars = null; // the TIME dial's setting; outlives settings.json loading after it
export function setHoldBars(bars) {
  viewerHoldBars = bars;
  autopilotSettings.fgHoldBars = bars;
  autopilotSettings.bgHoldBars = bars * 2;
  replanForeground();
}

// -------------------------------------------------------
// ROLL: the scene on air rerolls its random parameters (the preset's and its FX chain's). Continuous
// values glide to the new ones and land on the next bar line at least 2 beats away; stepped ones (a
// colour mode, a petal count, Mandala's recipe) snap there. Gliding keeps feedback simulations (Lenia,
// Reaction Diffusion) from breaking on a jump. The deck is changed in place, so its history entry (CH
// back to it) keeps the rolled version.
// -------------------------------------------------------
// renderer.js registers how to tell a stepped parameter: (source or filter id, kind, name) -> bool.
let isStepped = () => false;
export function setSteppedLookup(fn) { isStepped = fn; }
const MANDALA_STEPPED = new Set(['Lobes', 'Recipe Select']);

let roll = null;   // {deck, items: [{param, from, to, step}], start, end}

/** The glide for one parameter bag: every parameter whose settled base differs in `fresh`. */
function rollItems(bag, fresh, stepped) {
  const items = [];
  for (const [name, param] of Object.entries(bag ?? {})) {
    const next = fresh?.[name];
    if (!param || typeof param !== 'object' || !next || typeof next !== 'object') continue;
    const from = param.baseValue ?? 0, to = next.baseValue ?? 0;
    if (from === to) continue;
    // Mandala's recipe also clears modulators on Lobes / Recipe Select; take the fresh dto whole at the snap.
    items.push({ param, from, to, step: stepped(name), next });
  }
  return items;
}

/** Rerolls the scene on air (ROLL). Returns false when it has nothing that rolls (or during a broadcast). */
export function rollScene() {
  if (autopilotState.isLiveBroadcast) return false;
  settleCrossfade();
  finishRoll();
  const deck = fgActiveDeck === 'A' ? autopilotState.deckA : autopilotState.deckB;
  if (!deck?.raw) return false;
  const fresh = parseDeckPreset(deck.raw, Math.random, { mandalaRecipes });
  const source = deck.source;
  const items = rollItems(deck.params, fresh.params,
    (n) => (source === 'mandala' ? MANDALA_STEPPED.has(n) : isStepped('sources', source, n)));
  if (deck.chainDto) {
    const chain = parseFxChain(deck.chainDto);
    deck.fx?.forEach((slot, i) => {
      const next = chain.fx[i];
      if (slot && next && slot.id === next.id) items.push(...rollItems(slot.params, next.params, (n) => isStepped('filters', slot.id, n)));
    });
  }
  if (!items.length) return false;
  const start = lastBeats;
  roll = { deck, items, start, end: Math.ceil((start + 2) / 4) * 4 };
  planAutoRoll(roll.end);
  return true;
}

function tickRoll(beats) {
  if (!roll) return;
  const p = Math.min(1, Math.max(0, (beats - roll.start) / Math.max(0.25, roll.end - roll.start)));
  if (p >= 1) { finishRoll(); return; }
  const t = p * p * (3 - 2 * p);
  for (const it of roll.items) if (!it.step) it.param.baseValue = it.from + (it.to - it.from) * t;
}

/** Lands a roll in progress at once (a crossfade or another control is about to act on the deck). */
function finishRoll() {
  if (!roll) return;
  for (const it of roll.items) {
    if (it.step && it.next.modulators) it.param.modulators = it.next.modulators;
    it.param.baseValue = it.to;
  }
  roll = null;
}

// AUTO ROLL: every `autoRollBars` bars of a hold, on the bar line, never while a change is due within a bar.
let autoRollAt = null;
function planAutoRoll(from) {
  const bars = autopilotSettings.autoRollBars;
  autoRollAt = bars > 0 ? Math.ceil(from / 4) * 4 + bars * 4 : null;
}
function tickAutoRoll(beats) {
  if (autoRollAt === null || beats < autoRollAt || fgTransitionState !== 'hold') return;
  const changeSoon = !autopilotState.hold && fgSwitchAt - beats < 4;
  if (changeSoon || !rollScene()) planAutoRoll(beats);
}
export function setAutoRollBars(bars) {
  autopilotSettings.autoRollBars = bars;
  planAutoRoll(lastBeats);
}

// -------------------------------------------------------
// EFFECTS (the VJ app via window.LSD; no TV control since v72): AUTO puts FX chains that suit them on the scenes and backgrounds, RANDOM any chain on
// anything (pickChain), OFF plays the sources clean.
// -------------------------------------------------------
let effectsOn = true;
let effectsRandom = true;    // the default: RANDOM
function stripChain(deck) {
  if (!deck || deck.empty) return;
  if (roll?.deck === deck) finishRoll();
  applyChain(deck, null);
  deck.fxStripped = true;
}
async function rechain(deck) {
  if (!deck || deck.empty) return;
  const dto = lockedChain && !deck.background ? await fetchContent(catalog.fxChains, lockedChain) : deck.pinned && deck.pinned !== 'none' ? await fetchContent(catalog.fxChains, deck.pinned)
    : deck.pinned === 'none' ? null : await pickChain(deck.tags ?? [], deck.dominant);
  applyChain(deck, dto);
  deck.fxStripped = false;
  prewarm(deck, null);
}
/** `on`: true (AUTO), 'random' (RANDOM) or false (OFF). AUTO <-> RANDOM changes the picks from the next chain on. */
export async function setEffects(on) {
  const wasRandom = effectsRandom;
  effectsRandom = on === 'random';
  if (!!on === effectsOn) { if (wasRandom !== effectsRandom) announce(); return; }
  effectsOn = !!on;
  const onAir = [fgActiveDeck === 'A' ? autopilotState.deckA : autopilotState.deckB, autopilotState.deckBG];
  const queued = [fgNext?.deck, dropLook?.deck, bgNext?.deck];
  if (!effectsOn) {
    for (const d of [autopilotState.deckA, autopilotState.deckB, ...onAir, ...queued]) stripChain(d);
  } else if (!autopilotState.isLiveBroadcast) {
    await Promise.all([...new Set([...onAir, ...queued])].map((d) => rechain(d)));
  }
  announce();
}

// FOLLOW MUSIC (the VJ app via window.LSD; no TV control since v72): off = no calm scene in a breakdown, no cut on the drop, no tempo-weighted picks.
let followMusic = true;
export function setFollowMusic(on) {
  followMusic = !!on;
  if (!followMusic) { dropLook = null; calmForBreakdown = false; lastSection = 'normal'; }
}

// -------------------------------------------------------
// Background: the VJ app (window.LSD) can change it now; BG CHANGES picks 'scenes' (every 2x TIME), 'hold'
// (stays until changed by hand, with new effects every 2x TIME: refreshHeldBackground) or 'off' (faded out and not rendered).
// -------------------------------------------------------
let bgMode = 'scenes';    // the default: a new background every 2x TIME
export function setBackgroundMode(mode) {
  if (!['scenes', 'hold', 'off'].includes(mode) || mode === bgMode) return;
  bgMode = mode;
  if (mode === 'off' && bgTransitionState !== 'off' && autopilotState.deckBG) {
    bgPrepareToken++; bgPreparing = false; bgNext = null; bgPicked = null;
    startBackgroundChange(lastBeats, 4);
    if (autopilotState.bgAlpha < 1) bgFadeStart = lastBeats - (1 - autopilotState.bgAlpha) * 2; // carry on from a fade in progress
  }
  if (mode === 'scenes') bgSwitchAt = nextSwitchBeat(lastBeats, autopilotSettings.bgHoldBars, autopilotSettings.bgFadeBeats);
}

/** The background `dir` (+1 / -1) along the background playlist, now: a 2-beat dip. Returns its line, or a reason. */
export async function stepBackground(dir = 1) {
  if (autopilotState.isLiveBroadcast) return 'live';
  if (bgMode === 'off') return 'off';
  const n = bgPlaylist.length;
  if (n === 0) return 'none';
  // From the one on screen (or the one a step is already fading to), not the one the rotation has queued.
  let idx = bgPlaylist.indexOf(bgPicked ?? bgOnAir);
  if (idx < 0) idx = bgPlaylistIdx;
  for (let tries = 0; tries < n; tries++) {
    idx = (idx + dir + n) % n;
    if (playable(bgPlaylist[idx])) break;
  }
  return changeBackground(idx);
}

/** Background line `idx` of the background playlist, now (a 2-beat dip). Same returns as stepBackground. */
export async function tuneBackground(idx) {
  if (autopilotState.isLiveBroadcast) return 'live';
  if (bgMode === 'off') return 'off';
  if (!(idx >= 0 && idx < bgPlaylist.length)) return 'range';
  return changeBackground(idx);
}

async function changeBackground(idx) {
  const line = bgPicked = bgPlaylist[idx];
  const ok = await Promise.resolve(prepareBackground(idx)).catch(() => false);
  if (!ok && bgPicked === line) bgPicked = null;
  if (!ok || bgMode === 'off' || autopilotState.isLiveBroadcast) return 'superseded';
  if (bgTransitionState === 'hold' || bgTransitionState === 'fade_in') startBackgroundChange(lastBeats, 2);
  return bgNext?.line ?? bgOnAir;
}

// -------------------------------------------------------
// Host controls (embed.js: an app driving the picture). A chosen FX chain or transition can be locked:
// every scene that comes on air takes it instead of the rotation's pick, until unlocked (null).
// -------------------------------------------------------
let lockedChain = null;
let lockedTransition = null;
const lockedChainName = () => catalog.fxChains.find((c) => c.id === lockedChain)?.name ?? null;

/** Puts FX chain `id` (catalog.json fxChains) on the scene on air now; null = none. Returns 'ok', 'off', 'live' or 'unknown'. */
export async function setChain(id) {
  if (autopilotState.isLiveBroadcast) return 'live';
  if (!effectsOn) return 'off';
  const deck = fgActiveDeck === 'A' ? autopilotState.deckA : autopilotState.deckB;
  if (!deck) return 'unknown';
  const dto = id ? await fetchContent(catalog.fxChains, id) : null;
  if (id && !dto) return 'unknown';
  finishRoll();
  applyChain(deck, dto);
  prewarm(deck, null);
  announce();
  return 'ok';
}

/** Locks FX chain `id` for every scene from now on (and puts it on now); null unlocks. */
export async function lockChain(id) {
  if (id && !catalog.fxChains.some((c) => c.id === id)) return 'unknown';
  lockedChain = id || null;
  fgPrepareToken++; fgPreparing = false; fgNext = null; // the queued scene was built with the old pick
  const r = lockedChain ? await setChain(lockedChain) : 'ok';
  announce();
  return r;
}

/** Locks transition preset `id` (catalog.json transitionPresets) for every change from now on; null unlocks. */
export function lockTransition(id) {
  if (id && !catalog.transitionPresets.some((t) => t.id === id)) return 'unknown';
  lockedTransition = id || null;
  fgPrepareToken++; fgPreparing = false; fgNext = null;
  announce();
  return 'ok';
}

/** What a host can choose from: scenes (by channel), backgrounds, FX chains, transitions. */
export function contentCatalog() {
  const scene = (line, i) => {
    const name = presetName(line);
    return { channel: i + 1, name, tags: presetTags.get(line) ?? [], source: presetSource.get(line) ?? null,
      pinnedChain: line.split('|')[1]?.trim() || null, skipped: skipped.has(name), runnable: runnable(line) };
  };
  const rotation = new Set(autopilotSettings.fxChains);
  return {
    // false while the presets' tags and sources are still loading: backgrounds may be missing, and a scene whose
    // source is not known yet (source null) reports runnable even if it is a heavy one. `lsd-catalog-ready` fires
    // (and an embed host gets a state push with catalogComplete) when it turns true.
    complete: catalogComplete,
    scenes: fgPlaylist.map(scene),
    backgrounds: bgPlaylist.map((line, i) => ({ index: i, name: presetName(line), source: presetSource.get(line) ?? null, tags: presetTags.get(line) ?? [], runnable: runnable(line) })),
    fxChains: catalog.fxChains.map((c) => ({ id: c.id, name: c.name, inRotation: rotation.has(c.id) })),
    transitions: catalog.transitionPresets.map((t) => ({ id: t.id, name: t.name, inRotation: autopilotSettings.transitions.includes(t.id) })),
  };
}

/** The controls' settings, for a host's display (nowShowing has what is on air). */
export function controlState() {
  return { hold: autopilotState.hold, holdBars: autopilotSettings.fgHoldBars, autoRollBars: autopilotSettings.autoRollBars,
    follow: followMusic, effects: effectsOn, effectsRandom, bgMode, lockedChain, lockedTransition, catalogComplete,
    live: autopilotState.isLiveBroadcast, broadcaster: autopilotState.broadcaster ?? null };
}

// -------------------------------------------------------
// Channel skip, like an old TV's: a skipped channel keeps its number but never comes up by itself (the
// rotation, R, CH up / down, the breakdown and drop picks). Typing its number tunes to it. Kept by preset
// name, so a playlist change can't move a skip; ui.js stores the list. At least SKIP_FLOOR channels stay.
// -------------------------------------------------------
const skipped = new Set();
export const SKIP_FLOOR = 8;
export function setSkipped(names) { skipped.clear(); for (const n of names ?? []) skipped.add(n); }
/** The skipped channels in this playlist, in channel order: [{channel, name}]. */
export function skippedChannels() {
  return fgPlaylist.map((l, i) => ({ channel: i + 1, name: presetName(l) })).filter((c) => skipped.has(c.name));
}
/** Names stored as skipped that this playlist still has (the rest are dropped). */
export function prunedSkips() { const live = new Set(fgPlaylist.map(presetName)); return [...skipped].filter((n) => live.has(n)); }

/**
 * X: skips the channel on air and tunes to the next one, or restores it if it is skipped.
 * Returns {action: 'skipped' | 'restored' | 'floor' | 'none', channel, name}.
 */
export function toggleSkip() {
  if (autopilotState.isLiveBroadcast) return { action: 'none' };
  const line = fgTuning ?? last(fgHistory)?.line;
  if (!line) return { action: 'none' };
  const name = presetName(line), channel = fgPlaylist.indexOf(line) + 1;
  if (skipped.has(name)) { skipped.delete(name); announce(); return { action: 'restored', channel, name }; }
  const left = fgPlaylist.filter((l) => playable(l) && presetName(l) !== name).length;
  if (left < SKIP_FLOOR) return { action: 'floor', channel, name };
  skipped.add(name);
  changeChannel(1);
  return { action: 'skipped', channel, name };
}
/** Takes `name` off the skip list (the SKIPPED page, undo); with `tune`, also tunes to it. */
export function restoreChannel(name, tune = false) {
  skipped.delete(name);
  if (tune) { const idx = fgPlaylist.findIndex((l) => presetName(l) === name); if (idx >= 0) return tuneTo(idx + 1); }
  announce();
}
export function restoreAllChannels() { skipped.clear(); announce(); }

/** Direct tuning (digits, the SKIPPED page): channel `n`, skipped or not. Returns 'ok', 'live', 'range' or 'heavy'. */
export function tuneTo(n) {
  if (autopilotState.isLiveBroadcast) return 'live';
  const idx = n - 1;
  if (!(idx >= 0 && idx < fgPlaylist.length)) return 'range';
  if (!runnable(fgPlaylist[idx])) return 'heavy';
  tuneChannel(idx);
  return 'ok';
}

// The autopilot's picture (decks, mixer, background) while a live broadcast has the screen: put aside on the
// first full snapshot, back when the broadcast ends, so the viewer does not keep the broadcaster's master FX,
// levels and background.
let autopilotPicture = null;
function setAutopilotBackground(deck) {
  if (autopilotPicture) { autopilotPicture.deckBG = deck; autopilotPicture.bgAlpha = 1.0; return; } // the broadcast has the screen
  autopilotState.deckBG = deck;
  autopilotState.bgAlpha = 1.0;
}

/** Applies one relay message (state_full / state_delta / broadcaster_offline) to the live state. */
export function handleRelayMessage(msg) {
  if (tapeHold) { noteStationAir(msg); return; }
  switch (msg.type) {
    case 'state_full':
      if (msg.v !== PROTOCOL_VERSION) {
        console.warn(`[autopilot] Ignoring state_full with protocol v${msg.v}; this client speaks v${PROTOCOL_VERSION}`);
        break;
      }
      const wasLive = autopilotState.isLiveBroadcast;
      autopilotState.isLiveBroadcast = true;
      noteClock(msg.clock);
      if (!autopilotPicture) {
        const { deckA, deckB, deckBG, mixer, bgAlpha } = autopilotState;
        autopilotPicture = { deckA, deckB, deckBG, mixer, bgAlpha };
      }
      if (msg.preset) {
        autopilotState.deckA = msg.preset.deckA || null;
        autopilotState.deckB = msg.preset.deckB || null;
        autopilotState.deckBG = msg.preset.deckBG || null;
        // Replace, don't merge: keys absent from a full snapshot (e.g. a cleared FX slot) must go.
        autopilotState.mixer = Object.assign({ balance: 0.0, alpha: 1.0 }, msg.preset.mixer);
        autopilotState.bgAlpha = 1.0;
        // Optional (desktop Preferences > Web Broadcast > Broadcaster name); deltas update it like any key.
        autopilotState.broadcaster = typeof msg.preset.broadcaster === 'string' ? msg.preset.broadcaster : null;
      }
      if (!wasLive) broadcastStatus(true);
      break;

    case 'state_delta':
      if (!autopilotState.isLiveBroadcast) break; // wait for a full snapshot of a known version
      noteClock(msg.clock);
      if (msg.patch) {
        applyPatch(autopilotState, msg.patch);
      }
      break;

    case 'broadcaster_offline':
      if (autopilotState.isLiveBroadcast) {
        autopilotState.isLiveBroadcast = false;
        autopilotState.broadcaster = null;
        autopilotState.clock.reset();
        if (autopilotPicture) { Object.assign(autopilotState, autopilotPicture); autopilotPicture = null; }
        broadcastStatus(false);
        console.log('[autopilot] Broadcaster offline — returning to autopilot');
        // Pick the autopilot up again at the next bar line (planned on the next tick, from the current beat).
        fgSwitchAt = null;
        bgSwitchAt = null;
      }
      break;
  }
}

// A tape in the deck (tapedeck.js): a broadcast's picture follows the live sound, not the tape, so it does not
// take over. The relay is still listened to, so the LIVE button can pulse, and the viewer's controls stay theirs.
export const stationAir = { onAir: false, broadcaster: null };
let tapeHold = false;

function noteStationAir(msg) {
  if (msg.type === 'state_full' && msg.v === PROTOCOL_VERSION) {
    stationAir.onAir = true;
    if (msg.preset) stationAir.broadcaster = typeof msg.preset.broadcaster === 'string' ? msg.preset.broadcaster : null;
  } else if (msg.type === 'state_delta') {
    stationAir.onAir = true;
    if (typeof msg.patch?.broadcaster === 'string') stationAir.broadcaster = msg.patch.broadcaster;
  } else if (msg.type === 'broadcaster_offline') {
    stationAir.onAir = false;
    stationAir.broadcaster = null;
  }
}

export function setTapeHold(on) {
  if (!!on === tapeHold) return;
  if (on) {
    stationAir.onAir = autopilotState.isLiveBroadcast;
    stationAir.broadcaster = autopilotState.broadcaster;
    if (stationAir.onAir) handleRelayMessage({ type: 'broadcaster_offline' }); // back to the autopilot's picture
    tapeHold = true;
    return;
  }
  tapeHold = false;
  const wasOnAir = stationAir.onAir;
  stationAir.onAir = false;
  stationAir.broadcaster = null;
  // The deltas we ignored are gone. A new connection gets the relay's cached snapshot and the broadcast takes over.
  if (wasOnAir && relayEnabled) {
    relaySocket?.close();
    relaySocket = null;
    connectRelay();
  }
}

/** Tells the UI the desktop went on or off air (`lsd-broadcast-status`, detail {live}). */
function broadcastStatus(live) {
  if (typeof window !== 'undefined') window.dispatchEvent(new CustomEvent('lsd-broadcast-status', { detail: { live } }));
}

// -------------------------------------------------------
// Relay Client for Live Takeover
// -------------------------------------------------------
function connectRelay() {
  // ?nolive keeps test runs (tools/render_check.mjs) from picking up a real broadcast.
  if (new URLSearchParams(location.search).has('nolive')) return;
  if (!relayEnabled || relaySocket) return;
  let ws;
  try {
    ws = new WebSocket(RELAY_URL);
  } catch (err) {
    console.warn('[autopilot] WebSocket unavailable:', err.message);
    return;
  }
  relaySocket = ws;

  ws.addEventListener('open', () => {
    console.log('[autopilot] Connected to relay server');
  });

  ws.addEventListener('message', (event) => {
    let msg;
    try { msg = JSON.parse(event.data); } catch { return; }
    handleRelayMessage(msg);
  });

  ws.addEventListener('close', () => {
    if (relaySocket === ws) relaySocket = null;
    if (relayEnabled) setTimeout(connectRelay, 5000);
  });
}

/** Turns the live-broadcast connection on or off (embed mode); off also returns to the autopilot. */
export function setRelayEnabled(on) {
  relayEnabled = !!on;
  if (relayEnabled) connectRelay();
  else {
    relaySocket?.close();
    relaySocket = null;
    handleRelayMessage({ type: 'broadcaster_offline' });
  }
}

function noteClock(clock) {
  if (clock && Number.isFinite(clock.beats) && Number.isFinite(clock.bpm)) {
    autopilotState.clock.anchor(clock.beats, clock.bpm, performance.now());
  }
}

// Keys a patch may never write: they would reach Object.prototype (audit W5-5; the relay has the same guard).
const UNSAFE_KEYS = new Set(['__proto__', 'constructor', 'prototype']);

function applyPatch(target, patch) {
  if (typeof patch !== 'object' || patch === null || Array.isArray(patch)) return;
  for (const [key, val] of Object.entries(patch)) {
    if (UNSAFE_KEYS.has(key)) continue;
    if (
      typeof val === 'object' && val !== null && !Array.isArray(val) &&
      typeof target[key] === 'object' && target[key] !== null
    ) {
      applyPatch(target[key], val);
    } else {
      target[key] = val;
    }
  }
}

// -------------------------------------------------------
// Startup
// -------------------------------------------------------
export async function startAutopilot() {
  // Resolves once the first scene is on air (renderer.js starts drawing then); the background, the other
  // presets' tags and the relay follow on their own. Only what the first scene needs is waited for: on a slow
  // connection the old start (every preset in both playlists first) left the screen black for 20 s and more.
  // 1. settings.json, Mandala's recipe table (each mandala scene rolls one recipe as it loads, preset.js) and the
  //    content catalog (FX chain and transition presets), side by side.
  await Promise.all([
    fetchTimed('settings.json').then(async (res) => {
      if (!res.ok) return;
      Object.assign(autopilotSettings, await res.json());
      if (viewerHoldBars) { autopilotSettings.fgHoldBars = viewerHoldBars; autopilotSettings.bgHoldBars = viewerHoldBars * 2; }
      console.log('[autopilot] Loaded settings.json:', autopilotSettings);
    }).catch(() => console.warn('[autopilot] Could not load settings.json, using defaults.')),
    sharedJson('mandala_recipes.json').then((table) => {
      mandalaRecipes = new MandalaRecipes(table);
    }).catch(() => console.warn('[autopilot] Could not load mandala_recipes.json; mandala scenes keep their stored recipe.')),
    sharedJson('catalog.json').then((data) => {
      catalog = data;
    }).catch(() => console.warn('[autopilot] Could not load catalog.json; no FX chains or transitions.')),
  ]);

  // 2. Foreground playlist and its first scene
  fgPlaylist = await loadPlaylistFile(autopilotSettings.fgPlaylist);
  if (fgPlaylist.length === 0) {
    // Fallback: check autopilot.json
    try {
      const res = await fetchTimed('autopilot.json');
      if (res.ok) {
        const list = await res.json();
        if (list.length > 0) {
          const first = list[0].preset;
          autopilotState.deckA = first.deckA || first;
          autopilotState.deckB = first.deckB || first;
          autopilotState.mixer = Object.assign(autopilotState.mixer, first.mixer || {});
        }
      }
    } catch (e) {}
    fgStarted = true;
  } else {
    // A random playable channel to start on, so every visit doesn't open on the same scene. Only the
    // candidates' own presets are fetched (runnable() needs each one's source), not the whole playlist.
    const pick = await firstPlayable(shuffled([...fgPlaylist.keys()]));
    const idx = pick >= 0 ? pick : Math.floor(Math.random() * fgPlaylist.length);
    const first = fgPlaylist[idx];
    // No preset could be had at all (offline with nothing cached): the default scene, rather than nothing.
    const deck = await buildDeck(first).catch(() => {
      const d = parseDeckPreset(null, Math.random, { mandalaRecipes });
      applyChain(d, null);
      return Object.assign(d, { raw: null, tags: [], dominant: null, pinned: null, background: false, fxStripped: !effectsOn });
    });
    // A CH press while this was loading has already put the viewer's pick on air: it stays.
    if (!fgHistory.length) {
      fgPlaylistIdx = idx;
      const deckB = await buildDeck(first).catch(() => deck);
      const target = autopilotPicture ?? autopilotState; // an embed host's live broadcast may already have the screen
      target.deckA = deck;
      target.deckB = deckB;
      target.mixer.balance = 0.0;
      fgActiveDeck = 'A';
      fgHistory.push({ line: first, deck, transition: {} });
      fgSwitchAt = nextSwitchBeat(lastBeats, autopilotSettings.fgHoldBars, autopilotSettings.fgFadeBeats);
    }
    fgStarted = true;
    announce();
  }

  // 3. The rest, without holding up the picture
  startBackground().catch((err) => console.warn('[autopilot] Background start failed:', err));
  // 4. Connect to live relay
  connectRelay();
}

/** Background playlist, every preset's tags and source, the first background. */
async function startBackground() {
  // The rotation (tickAutopilot) sees the background playlist only once its first line is on air.
  const list = await loadPlaylistFile(autopilotSettings.bgPlaylist);
  await loadPresetTags([...fgPlaylist, ...list]);
  tagsReady = true;
  try {
    const res = await fetchTimed('gallery.json');
    const m = res.ok ? await res.json() : {};
    galleryAllowed = (m.images?.length ?? 0) > 0;
  } catch (e) {
    galleryAllowed = true; // offline web TV with no cached list: gallery.js copes by itself
  }
  if (list.length > 0) {
    // The first background line (the TV starts on the photos), or the first one this build can show.
    const first = list.findIndex((l) => playable(l));
    const deck = first >= 0 ? await buildDeck(list[first], true).catch(() => null) : null;
    bgPlaylist = list;
    if (deck) {
      bgPlaylistIdx = first;
      setAutopilotBackground(deck);
      bgOnAir = list[first];
      bgSwitchAt = nextSwitchBeat(lastBeats, autopilotSettings.bgHoldBars, autopilotSettings.bgFadeBeats);
      announceBackground();
    } else {
      // None could be had yet: dark, and the rotation fades one in when it can (the 'off' state).
      bgPlaylistIdx = list.length - 1;
      bgTransitionState = 'off';
    }
  }
  catalogComplete = true;
  if (typeof window !== 'undefined') window.dispatchEvent(new CustomEvent('lsd-catalog-ready'));
}
