import { cvState, tick, suspendAudio, resumeAudio } from './dsp.js';
import { powerState, viewerState } from './ui.js';
import { autopilotState, autopilotSettings, tickAutopilot, startAutopilot, handleRelayMessage, advanceForeground, setPrewarm, setHeavyAllowed, setSteppedLookup, fetchTimed, sharedJson,
  sceneSettled, backgroundSettled } from './autopilot.js';
import { evaluateParameter, makeEvalContext, paramSpec } from './evaluator.js';
import { lookupParam } from './isf.js';
import { AudioTextures, audioFrame } from './audiotex.js';
import { Library, DeckPipeline, MixerPipeline, Target } from './graph.js';
import { MandalaRecipes } from './mandala.js';
import { Gallery } from './gallery.js';
import { heardBeats, DelayLine } from './sync.js';
import { DropEnvelope } from './energy.js';
import { installEmbedApi } from './embed.js';
import { embed } from './embedmode.js';
import { startLite, visualsChoice, rememberSlow, initLite, liteState, forcedFull as addressSaysFull, motionState, SLIDE_FADE_BEATS } from './lite.js';
import { createFrameLoop } from './frameloop.js';

async function loadText(url) {
  const res = await fetchTimed(url);
  if (!res.ok) {
    throw new Error(`Failed to load ${url}: status ${res.status}`);
  }
  return res.text();
}

function createShader(gl, type, source) {
  const shader = gl.createShader(type);
  gl.shaderSource(shader, source);
  gl.compileShader(shader);
  if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) {
    const info = gl.getShaderInfoLog(shader);
    gl.deleteShader(shader);
    throw new Error(`Shader compilation failed:\n${info}\nSource:\n${source}`);
  }
  return shader;
}

function createProgram(gl, vertSource, fragSource) {
  const vs = createShader(gl, gl.VERTEX_SHADER, vertSource);
  const fs = createShader(gl, gl.FRAGMENT_SHADER, fragSource);
  const prog = gl.createProgram();
  gl.attachShader(prog, vs);
  gl.attachShader(prog, fs);
  gl.linkProgram(prog);
  if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) {
    const info = gl.getProgramInfoLog(prog);
    gl.deleteProgram(prog);
    throw new Error(`Program link failed: ${info}`);
  }
  return prog;
}

function getUniformLocations(gl, program, names) {
  const locs = {};
  for (const name of names) {
    locs[name] = gl.getUniformLocation(program, name);
  }
  return locs;
}

/** The photo collage (or AUDIO ONLY) instead of the visuals (lite.js). Embedded, the host app shows its own visuals instead. */
function goLite(reason, video = 'collage') {
  if (embed) return false;
  startLite(reason, video);
  return true;
}

// The visuals once init() has set them up: pause() while lite mode is the picture, resume() after.
let visuals = null;
let starting = false;       // init() is setting the visuals up (asked again meanwhile, it still runs once)
initLite({
  powerState, viewerState,
  pause: () => visuals?.pause(),
  run: () => { if (visuals) visuals.resume(); else if (!starting) init().catch(initFailed); },   // lite -> full
});

async function init() {
  // COLLAGE or AUDIO ONLY picked (the VIDEO switch, ?video=, ?lite=1), or this device was too slow on an earlier
  // visit: no WebGL context, and none of the shaders or scenes are fetched.
  const choice = embed ? 'full' : visualsChoice();
  if (choice !== 'full') { goLite(choice === 'lite-auto' ? 'slow' : 'chosen', choice === 'off' ? 'off' : 'collage'); return; }
  starting = true;
  const canvas = document.getElementById('glCanvas');
  const gl = canvas.getContext('webgl2', {
    alpha: false,
    depth: false,
    antialias: false,
    preserveDrawingBuffer: false,
    powerPreference: 'high-performance'
  });

  if (!gl) {
    if (goLite('no-webgl')) return;
    throw new Error('WebGL 2 not supported');
  }
  // Context loss (GPU reset, driver update, a phone reclaiming the tab's GPU): every program, texture and target
  // is gone and each draw does nothing. Asking for it back (preventDefault) and reloading once it is restored
  // rebuilds them all; an embed host hears `failed` meanwhile and can show its own visuals.
  canvas.addEventListener('webglcontextlost', (e) => {
    e.preventDefault();
    console.warn('[lsd] WebGL context lost; reloading when it is restored');
    if (embed) window.LSDHost?.failed?.('WebGL context lost');
  });
  canvas.addEventListener('webglcontextrestored', () => location.reload());

  const extFloat = gl.getExtension('EXT_color_buffer_float');
  const fmt = { internalFormat: gl.RGBA16F, format: gl.RGBA, type: gl.HALF_FLOAT };

  if (extFloat) {
    console.log('EXT_color_buffer_float supported: using RGBA16F render targets.');
  } else {
    console.warn('EXT_color_buffer_float not supported: falling back to RGBA8.');
    fmt.internalFormat = gl.RGBA8;
    fmt.type = gl.UNSIGNED_BYTE;
  }

  const [
    blitVertSrc,
    blitFragSrc,
    mandalaVertSrc,
    mandalaFragSrc,
    mixerFragSrc,
    crtFragSrc,
    catalog,
    mandalaTable
  ] = await Promise.all([
    loadText('shaders/blit.vert'),
    loadText('shaders/blit.frag'),
    loadText('shaders/mandala.vert'),
    loadText('shaders/mandala.frag'),
    loadText('shaders/mixer.frag'),
    loadText('shaders/crt_post.frag'),
    sharedJson('catalog.json'),
    sharedJson('mandala_recipes.json')
  ]);

  const mandalaProgram = createProgram(gl, mandalaVertSrc, mandalaFragSrc);
  const mixerProgram   = createProgram(gl, blitVertSrc, mixerFragSrc);
  const blitProgram    = createProgram(gl, blitVertSrc, blitFragSrc);
  const crtProgram     = createProgram(gl, blitVertSrc, crtFragSrc);

  const mandalaLocs = getUniformLocations(gl, mandalaProgram, [
    'uL1', 'uL2', 'uL3', 'uL4', 'uA', 'uB', 'uC', 'uD',
    'uMaxR',
    'uYaw', 'uPitch', 'uPersp',
    'uThickness', 'uGlobalScale', 'uGlobalRotation', 'uAspectRatio',
    'uZoom', 'uRotateZ',
    'uHueOffset', 'uHueSweep', 'uAlpha', 'uDepth'
  ]);

  const crtUniforms = getUniformLocations(gl, crtProgram, [
    'uTexture', 'uResolution', 'uTime',
    'uPowerOn', 'uWarmupProgress', 'uShutdownProgress', 'uNoSignal'
  ]);

  // Fullscreen quad VAO
  const quadVAO = gl.createVertexArray();
  gl.bindVertexArray(quadVAO);
  const quadVBO = gl.createBuffer();
  gl.bindBuffer(gl.ARRAY_BUFFER, quadVBO);
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([
    -1.0, -1.0,  0.0, 0.0,
     1.0, -1.0,  1.0, 0.0,
    -1.0,  1.0,  0.0, 1.0,
     1.0,  1.0,  1.0, 1.0
  ]), gl.STATIC_DRAW);
  gl.enableVertexAttribArray(0);
  gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 16, 0);
  gl.enableVertexAttribArray(1);
  gl.vertexAttribPointer(1, 2, gl.FLOAT, false, 16, 8);
  gl.bindVertexArray(null);

  // Mandala ribbon VAO
  const mandalaVAO = gl.createVertexArray();
  gl.bindVertexArray(mandalaVAO);
  const mandalaVBO = gl.createBuffer();
  gl.bindBuffer(gl.ARRAY_BUFFER, mandalaVBO);
  const MANDALA_POINTS = 2048;
  const mandalaVertices = new Float32Array(MANDALA_POINTS * 2 * 2);
  for (let i = 0; i < MANDALA_POINTS; i++) {
    const phase = i / (MANDALA_POINTS - 1);
    mandalaVertices[(i * 2 + 0) * 2 + 0] = phase;
    mandalaVertices[(i * 2 + 0) * 2 + 1] = -1.0;
    mandalaVertices[(i * 2 + 1) * 2 + 0] = phase;
    mandalaVertices[(i * 2 + 1) * 2 + 1] = 1.0;
  }
  gl.bufferData(gl.ARRAY_BUFFER, mandalaVertices, gl.STATIC_DRAW);
  gl.enableVertexAttribArray(0);
  gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 8, 0);
  gl.bindVertexArray(null);

  // Initial sizing
  const dpr = window.devicePixelRatio || 1;
  let curWidth  = Math.max(1, Math.floor(window.innerWidth  * dpr));
  let curHeight = Math.max(1, Math.floor(window.innerHeight * dpr));
  canvas.width  = curWidth;
  canvas.height = curHeight;

  // Start dual-queue autopilot
  await startAutopilot();

  let lastTime        = performance.now();
  let elapsedTime     = 0;
  let frameCount      = 0;
  let frameDt         = 0;

  const evalCtx = makeEvalContext();
  const audioDelay = new DelayLine();
  const AUDIO_KEYS = ['audio_amp', 'audio_bass', 'audio_mid', 'audio_himid', 'audio_high', 'audio_flux_amp', 'audio_flux_bass', 'audio_flux_mid', 'audio_flux_himid', 'audio_flux_high',
    'audio_energy', 'audio_energy_bass', 'audio_energy_mid', 'audio_energy_himid', 'audio_energy_high'];
  const drop = new DropEnvelope();
  const REACT_KEYS = AUDIO_KEYS.slice(0, 10), SECTION_KEYS = AUDIO_KEYS.slice(10);
  let reactK = 1;
  const react = (v) => Math.min(1, v * reactK);
  function updateEvalContext() {
    // Live broadcast: the desktop's beat clock (phase-locked flywheel). Standalone: the web's own
    // beat detector (dsp.js) integrates tempo into total beats, so a tempo change never jumps the phase.
    const live = autopilotState.isLiveBroadcast && autopilotState.clock.valid;
    const bpm = live ? autopilotState.clock.bpm : cvState.bpm;
    // SYNC (sync.js): the beat and the audio signals the picture reads are those the viewer hears now.
    const now = performance.now();
    const beats = heardBeats(now, viewerState.syncMs);
    const values = {};
    for (const key of AUDIO_KEYS) values[key] = cvState[key];
    audioDelay.push(now, values);
    const heard = audioDelay.read(now, viewerState.syncMs); // read only: no copy
    drop.report(cvState.drops, cvState.dropLag, heardBeats(now, 0), bpm); // dated in analysis time, read at the heard beat
    evalCtx.time = elapsedTime;
    evalCtx.beats = beats;
    evalCtx.frame = frameCount;
    evalCtx.dt = frameDt;
    evalCtx.bpm = bpm;
    // REACT dial: scales every audio signal (not the beat) after auto gain and clamps to 0..1, like the
    // desktop's Audio Response, so the dial is about taste, not the stream's level.
    reactK = viewerState.reducedNow ? Math.min(viewerState.react, 0.6) : viewerState.react; // reduced motion caps it
    // One object, filled in place each frame (no per-frame garbage on phones).
    const cv = evalCtx.cv;
    for (const key of REACT_KEYS) cv[key] = react(heard[key]);
    // Song sections are not scaled by REACT (like Audio Response on the desktop); reduced motion softens the hit.
    for (const key of SECTION_KEYS) cv[key] = heard[key] ?? 0;
    cv.audio_drop = drop.value(beats) * (viewerState.reducedNow ? 0.6 : 1);
    cv.beatSine = Math.sin(beats * 2 * Math.PI);
    cv.bpm = bpm;
  }
  updateEvalContext();

  function evalP(paramObj, fallback = 0.0, spec) {
    return evaluateParameter(paramObj, evalCtx, spec, fallback);
  }

  // ISF input value: looks the NAME up in a parameter bag, then runs the modulation maths
  // with the input's range as the spec.
  function evalInput(bag, input) {
    return evalP(lookupParam(bag, input), input.DEFAULT ?? 0.0, paramSpec(input) ?? undefined);
  }

  // 1x1 transparent texture bound in place of a pass target that is the current render target.
  const dummyTex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, dummyTex);
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array(4));

  const ctx = {
    gl, quadVAO, dummyTex, fmt,
    hasFloat: !!extFloat,
    audio: new AudioTextures(gl),   // spectrum / waveform for audio shaders (isf.js binds them)
    library: new Library(gl, blitVertSrc, catalog),
    input: evalInput,
    scalar: (raw, fallback) => evalP(raw, fallback),
    blit: { program: blitProgram, uTexture: gl.getUniformLocation(blitProgram, 'uTexture') },
    mixerProg: {
      program: mixerProgram,
      ...Object.fromEntries(['uTex1', 'uTexBG', 'uTexLogo', 'uProgress', 'uBgAlpha', 'uLogoAlpha', 'uLevelA', 'uLevelB', 'uLevelBG', 'uMasterLevel']
        .map((n) => [n, gl.getUniformLocation(mixerProgram, n)]))
    }
  };

  // Adaptive render resolution: the decks and the mixer render at a fraction of the canvas and the CRT pass
  // scales the picture up. Internal size is capped at 1080p worth of pixels (a 4K screen gets 1080p scaled
  // up), and steps down while frames take longer than ~22 ms (the GPU cannot keep up), back up when there
  // is headroom. A step that turns out too slow is not tried again, so the size never oscillates.
  // Embedded in a phone app, smooth beats sharp: a 720p-class budget, finer steps down to a quarter, and a
  // quicker reaction to a slow frame.
  const SCALES = embed ? [1.0, 0.85, 0.7, 0.55, 0.42, 0.32, 0.25] : [1.0, 0.85, 0.7, 0.55, 0.4];
  let maxPixels = embed ? 1280 * 720 : 1920 * 1080; // embed: the host can raise it (setOption 'maxPixels')
  const SLOW_DT = embed ? 1 / 52 : 1 / 45, SLOW_FOR = embed ? 1 : 2, STEP_GAP_MS = embed ? 1500 : 3000;
  const adapt = { idx: 0, ceiling: 0, ema: 1 / 60, slow: 0, fast: 0, lastChange: 0, wentUp: false };
  function renderSize(w, h) {
    const cap = Math.min(1, Math.sqrt(maxPixels / (w * h)));
    const k = cap * SCALES[adapt.idx];
    return [Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k))];
  }
  // `dt`: the real frame time, up to 0.5 s (not the 0.1 s the animation clamps to), so a device at 1-2 fps
  // steps down every STEP_GAP_MS like any other, instead of after minutes.
  function adaptScale(dt, now) {
    adapt.ema += (dt - adapt.ema) * 0.05;
    if (now - adapt.lastChange < STEP_GAP_MS) return false;
    adapt.slow = adapt.ema > SLOW_DT ? adapt.slow + dt : 0;
    adapt.fast = adapt.ema < 1 / 57 ? adapt.fast + dt : 0;
    if (adapt.slow > SLOW_FOR && adapt.idx < SCALES.length - 1) {
      if (adapt.wentUp) adapt.ceiling = adapt.idx + 1; // the last step up was one too many
      adapt.idx++;
      adapt.wentUp = false;
    } else if (adapt.fast > 15 && adapt.idx > adapt.ceiling) {
      adapt.idx--;
      adapt.wentUp = true;
    } else {
      return false;
    }
    adapt.lastChange = now;
    adapt.slow = adapt.fast = 0;
    return true;
  }
  // Shader prewarm for scenes the autopilot has queued (Library.get starts the fetch and compile).
  setPrewarm((deck, transition) => {
    if (deck?.source && !['mandala', 'gallery'].includes(deck.source)) ctx.library.get('sources', deck.source.toLowerCase());
    for (const slot of deck?.fx ?? []) if (slot?.id) ctx.library.get('filters', slot.id);
    if (transition?.transition) ctx.library.get('transitions', transition.transition);
  });
  // ROLL snaps stepped inputs (STEP, long, VALUES) instead of gliding them through every step.
  setSteppedLookup((kind, id, name) => {
    const prog = ctx.library.get(kind, kind === 'sources' ? String(id).toLowerCase() : id);
    const input = prog?.header.INPUTS.find((i) => i.NAME === name || i.LABEL === name);
    return (input && paramSpec(input)?.steps > 1) || false;
  });
  // GPU probe, once, at the first power-on: render the heaviest source a few times and wait for the GPU and let
  // the heavy sources (settings.json heavySources) into the rotation only if it is fast enough. Integrated
  // GPUs and phones keep the light scenes; discrete GPUs, Apple Silicon and fast integrated chips get all.
  // ?heavy=1 / ?heavy=0 overrides it. The result is window.LSD.gpu.
  const gpu = { state: 'pending', ms: null, heavy: false };
  const heavyParam = new URLSearchParams(location.search).get('heavy');
  if (heavyParam !== null) {
    gpu.state = 'override';
    gpu.heavy = heavyParam === '1';
    setHeavyAllowed(gpu.heavy);
  } else if (autopilotSettings.gpuProbe) {
    ctx.library.get('sources', autopilotSettings.gpuProbe.source); // fetch + compile now, ready by power-on
  }
  let probeWaitedSince = null;
  function probeGpu(now) {
    const probe = autopilotSettings.gpuProbe;
    if (gpu.state !== 'pending' || !probe) return;
    if (!ctx.library.get('sources', probe.source)) {
      // Still compiling; if it never becomes ready (failed), stay with the light scenes.
      probeWaitedSince ??= now;
      if (now - probeWaitedSince > 8000 || ctx.library.failed.has(`sources/${probe.source}`)) gpu.state = 'failed';
      return;
    }
    const pipe = new DeckPipeline(ctx, probe.width, probe.height);
    const deck = { source: probe.source, params: {} };
    const frame = (i) => ({ time: 10 + i / 60, dt: 1 / 60, index: i });
    // Reading a pixel waits for the GPU. gl.finish() doesn't, in Chromium: it returned in 0.3 ms on an Intel iGPU and a Pixel 7a alike.
    const finish = () => {
      gl.bindFramebuffer(gl.FRAMEBUFFER, pipe.clean.fbo); // the target itself: the driver only has to finish what it reads
      const type = gl.getParameter(gl.IMPLEMENTATION_COLOR_READ_TYPE);
      const px = type === gl.UNSIGNED_BYTE ? new Uint8Array(4) : type === gl.FLOAT ? new Float32Array(4) : new Uint16Array(4);
      gl.readPixels(0, 0, 1, 1, gl.getParameter(gl.IMPLEMENTATION_COLOR_READ_FORMAT), type, px);
      gl.bindFramebuffer(gl.FRAMEBUFFER, null);
    };
    pipe.renderSource(deck, frame(0)); pipe.renderSource(deck, frame(1)); // warm up
    finish();
    // Up to 4 timed frames; a slow GPU is obvious after one, so it stops there (the probe stays ~100 ms).
    let total = 0, n = 0;
    while (n < 4 && !(n > 0 && total / n > 2 * probe.maxMs)) {
      const t0 = performance.now();
      pipe.renderSource(deck, frame(2 + n));
      finish();
      total += performance.now() - t0;
      n++;
    }
    gpu.ms = total / n;
    // Embedded on a phone the probe can't be trusted (gl.finish() returned in 0.4 ms on a Pixel 7a): heavy scenes
    // stay off until the host asks for quality 'high'.
    gpu.heavy = gpu.ms <= probe.maxMs && !embed;
    gpu.state = 'done';
    pipe.dispose();
    if (viewerState.heavyMode === 'auto') setHeavyAllowed(gpu.heavy); // the MENU's ON / OFF wins
    console.log(`[lsd] GPU probe: ${probe.source} at ${probe.width}x${probe.height} in ${gpu.ms.toFixed(1)} ms; heavy sources ${gpu.heavy ? 'on' : 'off'}`);
  }
  let [renderW, renderH] = renderSize(curWidth, curHeight);
  const pipeA  = new DeckPipeline(ctx, renderW, renderH);
  const pipeB  = new DeckPipeline(ctx, renderW, renderH);
  const pipeBG = new DeckPipeline(ctx, renderW, renderH);
  const mixerPipe = new MixerPipeline(ctx, renderW, renderH);
  const logoTarget = new Target(gl, renderW, renderH, fmt);   // the Spaz logos layer (MENU › SPAZ LOGOS)
  let logoLevel = viewerState.logos ? 1 : 0;                  // eased towards on / off, so a toggle fades

  window.LSD = { cvState, audioFrame, autopilotState, powerState, viewerState, library: ctx.library, handleRelayMessage, advanceForeground,
    renderSize: () => [renderW, renderH, SCALES[adapt.idx]], gpu, frames: () => frameCount };

  const frameInfoObj = { time: 0, dt: 0, index: 0 };   // reused every call: the frame loop allocates nothing
  function frameInfo() {
    frameInfoObj.time = elapsedTime; frameInfoObj.dt = frameDt; frameInfoObj.index = frameCount;
    return frameInfoObj;
  }
  const logoOpts = { dt: 0, bpm: 0, beats: 0, calm: false };

  // Draws a deck's source (ISF via the graph, or mandala here) then runs its FX chain.
  // Returns the deck's final texture.
  function renderDeck(deckData, pipe) {
    if (!deckData || deckData.empty) {
      if (!pipe.blank) { pipe.clean.clear(); pipe.blank = true; }
      return pipe.clean.tex;
    }
    pipe.blank = false;
    const srcType = (deckData.source || 'mandala').toLowerCase();
    if (srcType === 'mandala') renderMandala(deckData, pipe.clean);
    else if (srcType === 'gallery') gallery.render(pipe.clean, { dt: frameDt, bpm: evalCtx.bpm, beats: evalCtx.beats, calm: viewerState.reducedNow });
    else if (!ctx.library.has('sources', srcType)) pipe.clean.clear(); // a source the web cannot draw
    else if (!pipe.renderSource(deckData, frameInfo())) return null; // still loading
    return pipe.renderFx(deckData, frameInfo());
  }

  // Clamp ranges of Mandala's parameters (library/sources/mandala/meta.json); ADD modulation
  // scales by the range, so the evaluator needs them.
  const MANDALA_SPECS = {
    Lobes: { min: 3, max: 26, steps: null },
  };
  const UNIT_SPEC = { min: 0, max: 1, steps: null };
  const mandalaRecipes = new MandalaRecipes(mandalaTable);
  const gallery = new Gallery(gl, quadVAO);   // the Spaz Radio photo gallery (gallery.js); loads on first use
  const logos = new Gallery(gl, quadVAO, { set: 'logo' });   // ...and its logos, the layer between background and scene

  function renderMandala(deckData, target) {
    target.bind();
    gl.disable(gl.BLEND);
    gl.clearColor(0.0, 0.0, 0.0, 0.0);
    gl.clear(gl.COLOR_BUFFER_BIT);

    gl.useProgram(mandalaProgram);
    gl.bindVertexArray(mandalaVAO);
    // Live broadcast: the desktop sends the shader-ready uniforms. Autopilot: derive them from
    // the preset's parameters exactly as Mandala.kt does (recipe table, normalised arms).
    const bag = deckData.params ?? {};
    const m = deckData.mandala
      ?? mandalaRecipes.uniforms((name, fallback) => evalP(bag[name], fallback, MANDALA_SPECS[name] ?? UNIT_SPEC));
    const locs = mandalaLocs;
    for (const name of ['uL1', 'uL2', 'uL3', 'uL4', 'uA', 'uB', 'uC', 'uD',
      'uThickness', 'uHueOffset', 'uHueSweep', 'uDepth', 'uMaxR']) {
      gl.uniform1f(locs[name], m[name] ?? 0);
    }
    gl.uniform1f(locs.uAspectRatio, curWidth / curHeight);
    gl.uniform1f(locs.uZoom,        evalP(deckData.viewZoom, 1.0));
    gl.uniform1f(locs.uRotateZ,     evalP(deckData.viewRotateZ, 0.0));
    gl.uniform1f(locs.uAlpha,       evalP(deckData.globalAlpha, 1.0));
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, MANDALA_POINTS * 2);
  }

  let noSignal = 0;
  let paused = false;       // embed mode: the host hid the picture
  let stopped = false;      // too slow: lite.js (or, embedded, the host app) took over for good
  let forceResize = false;

  // Too slow for the visuals: frames are counted over 8 s windows of wall time, with the TV on and the page
  // visible, from 5 s after power-on (the warm-up, the first shaders and the GPU probe stutter). Two windows
  // in a row under 12 fps at the coarsest render step (one could be a shader compiling) and the device cannot
  // run the visuals: the photo slideshow takes over, and the next visit starts with it (the VIDEO switch,
  // FULL, tries again). At 1 fps that is about 30 s after power-on: ~12 s for the scaler to step down, then 16 s.
  const SLOW_WINDOW_MS = 8000, SLOW_GRACE_MS = 5000, SLOW_FPS = 12, SLOW_WINDOWS = 2, GAP_MS = 3000;
  const speed = { since: 0, frames: 0, last: 0, onAt: 0, slowWindows: 0 };
  const loop = createFrameLoop(render);   // the only place a frame is requested: start() cancels a pending one first
  let liteHold = liteState.on;   // lite mode is the picture (maybe picked again while this loaded): the loop
                                 // rests, everything stays ready to come back
  visuals = {
    pause() { liteHold = true; },
    resume() {
      if (!liteHold) return;
      liteHold = false;
      slide.on = false;   // SLIDES: a fresh still
      lastTime = performance.now();
      speed.onAt = 0; speed.since = 0; speed.slowWindows = 0;   // measure afresh
      forceResize = true;
      loop.start();
    },
  };
  const forcedFull = addressSaysFull();   // ?video=full or ?lite=0: full, however slow
  function tooSlow(now) {
    if (forcedFull || slide.on) return false;   // SLIDES draws a few frames now and then: nothing to measure
    if (!powerState.on || document.hidden) { speed.since = 0; speed.onAt = 0; speed.slowWindows = 0; return false; }
    if (!speed.onAt) speed.onAt = now;
    if (now - speed.last > GAP_MS) { speed.since = 0; speed.slowWindows = 0; }   // hidden or stalled: start over
    speed.last = now;
    if (now - speed.onAt < SLOW_GRACE_MS) return false;
    if (!speed.since) { speed.since = now; speed.frames = 0; return false; }
    speed.frames++;
    if (now - speed.since < SLOW_WINDOW_MS) return false;
    const fps = (speed.frames * 1000) / (now - speed.since);
    speed.since = now; speed.frames = 0;
    speed.slowWindows = fps < SLOW_FPS && adapt.idx === SCALES.length - 1 ? speed.slowWindows + 1 : 0;
    return speed.slowWindows >= SLOW_WINDOWS;
  }
  function handOver() {
    console.warn('[lsd] too slow for the visuals here; switching to the lite picture');
    if (embed) { stopped = true; window.LSDHost?.failed?.('too slow'); return; }   // the app shows its own visuals
    rememberSlow();
    goLite('slow');   // pauses the loop (visuals.pause); VIDEO › FULL resumes it
  }

  // Off: once the shutdown animation has drawn its last (black) frame the screen stays as it is, so nothing
  // is drawn and the loop slows to OFF_TICK_MS (the radio clock and the autopilot still move along).
  // Power-on is picked up at the next tick; any requestAnimationFrame(render) (resume) takes the timer over.
  const OFF_TICK_MS = 100;
  let offTimer = 0;
  let darkDrawn = false;
  function nextFrame(off, ms = OFF_TICK_MS) {
    if (off) offTimer = setTimeout(() => { offTimer = 0; render(performance.now()); }, ms);
    else loop.start();
  }

  // MOTION › SLIDES (lite.js motionState): the visuals hold still. The autopilot runs as ever; while a still is up
  // nothing is drawn (the canvas keeps showing it) and the loop ticks the analysis and the autopilot every
  // REST_TICK_MS. A scene change (its crossfade) wakes the decks: they render offscreen with the live audio, which
  // also warms up feedback scenes, and when the change is over (on the bar) the mixer's picture is copied into a
  // still and cut in, the old still fading out over it in SLIDE_FADE_BEATS. Over a live broadcast, which changes
  // on the desktop's clock, a still comes every TIME on the bar instead, the decks waking LIVE_WARM_BEATS ahead.
  // The first still comes FIRST_WARM_MS after the slides start; a resize (which clears the stills) brings a new one.
  // Snow (no signal) and the power-on warm-up animate as usual. Embedded, the host's picture always moves.
  const REST_TICK_MS = 50, FIRST_WARM_MS = 1500, LIVE_WARM_BEATS = 4, BG_WAIT_BEATS = 2;
  const slide = { on: false, phase: 'warm', warmUntil: 0, settledAt: 0, cur: null, prev: null, mix: null, has: false, fadeStart: 0, fadeMs: 0, dueBeat: null, cuts: 0 };
  let presents = 0;   // pictures drawn to the screen (the checks: SLIDES at rest draws none)
  window.LSD.slides = () => ({ on: slide.on, phase: slide.phase, cuts: slide.cuts, presents, dueBeat: slide.dueBeat, logoClock: logos.clock });
  /** The still targets at the render size (made on first use: animated viewers never pay for them). */
  function slideTargets() {
    for (const k of ['cur', 'prev', 'mix']) {
      if (!slide[k]) slide[k] = new Target(gl, renderW, renderH, fmt);
      else if (slide[k].w !== renderW || slide[k].h !== renderH) slide[k].resize(renderW, renderH);
    }
  }
  /** Draws `tex` into `target`, over what is there with `alpha` (1: replaces it). */
  function blitInto(target, tex, alpha = 1) {
    target.bind();
    if (alpha < 1) { gl.enable(gl.BLEND); gl.blendColor(0, 0, 0, alpha); gl.blendFunc(gl.CONSTANT_ALPHA, gl.ONE_MINUS_CONSTANT_ALPHA); }
    else gl.disable(gl.BLEND);
    gl.useProgram(ctx.blit.program);
    gl.bindVertexArray(quadVAO);
    gl.activeTexture(gl.TEXTURE0);
    gl.bindTexture(gl.TEXTURE_2D, tex);
    gl.uniform1i(ctx.blit.uTexture, 0);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    gl.disable(gl.BLEND);
  }
  /** The next bar line at least TIME bars from `beats`. */
  const slideDue = (beats) => Math.ceil((beats + (autopilotSettings.fgHoldBars || 16) * 4 - 0.25) / 4) * 4;

  function render(now) {
    if (offTimer) { clearTimeout(offTimer); offTimer = 0; }
    if (paused || stopped || liteHold) return;
    if (tooSlow(now)) { handOver(); return; }
    const frameMs = now - lastTime;
    const dt = Math.min(frameMs / 1000, 0.1);
    lastTime = now;
    elapsedTime += dt;
    frameDt = dt;
    frameCount++;
    if (frameCount === 3) window.LSDHost?.ready?.();   // embed: the host app's WebView bridge (Spaz Radio)

    // Tick DSP analysis and autopilot scheduler
    tick(dt);
    if (!(slide.on && slide.phase === 'rest')) ctx.audio.update(audioFrame);   // SLIDES at rest: no shader reads it
    updateEvalContext();
    tickAutopilot(dt, evalCtx.beats, { section: cvState.section, drops: cvState.drops, bpm: cvState.bpm, locked: cvState.beatLocked });

    if (powerState.on) {
      probeGpu(now);
      if (powerState.warmupProgress < 1.0) {
        powerState.warmupProgress = Math.min(1.0, powerState.warmupProgress + dt / 1.5);
      }
    } else {
      if (powerState.shutdownProgress < 1.0) {
        powerState.shutdownProgress = Math.min(1.0, powerState.shutdownProgress + dt / 0.85);
        if (powerState.shutdownProgress >= 1.0) {
          const tvBody = document.getElementById('tv-body');
          if (tvBody) {
            tvBody.classList.remove('shutting-down');
          }
        }
      }
    }

    const dark = !powerState.on && powerState.shutdownProgress >= 1.0;
    if (dark && darkDrawn) { nextFrame(true); return; }
    darkDrawn = dark;

    // SLIDES: in or out, and resting between stills (see slideTargets above).
    const snowing = (cvState.noSignal && !autopilotState.isLiveBroadcast) || now < cvState.glitchUntil || noSignal > 0.02;
    const slidesNow = motionState.slides && !embed && powerState.on && powerState.warmupProgress >= 1 && !snowing;
    if (slidesNow && !slide.on) Object.assign(slide, { on: true, phase: 'warm', warmUntil: now + FIRST_WARM_MS, has: false, dueBeat: null });
    else if (!slidesNow && slide.on) slide.on = false;
    if (slide.on && slide.phase === 'rest') {
      const resized = canvas.width !== Math.max(1, Math.floor((canvas.clientWidth || window.innerWidth) * (window.devicePixelRatio || 1)))
        || canvas.height !== Math.max(1, Math.floor((canvas.clientHeight || window.innerHeight) * (window.devicePixelRatio || 1))) || forceResize;
      const live = autopilotState.isLiveBroadcast;
      // A live show starting (or ending) switches clocks: count TIME again from here.
      if (slide.dueBeat === null || Math.abs(slide.dueBeat - evalCtx.beats) > 2 * 4 * (autopilotSettings.fgHoldBars || 16)) slide.dueBeat = slideDue(evalCtx.beats);
      const wake = resized || (live ? evalCtx.beats >= slide.dueBeat - LIVE_WARM_BEATS : !sceneSettled());
      if (!wake) {
        // The photos and logos move on unseen, so the next still catches them where they would be by then.
        const aspect = renderW / renderH, calm = viewerState.reducedNow;
        logos.advance(aspect, frameDt, evalCtx.bpm, evalCtx.beats, calm);
        gallery.advance(aspect, frameDt, evalCtx.bpm, evalCtx.beats, calm);
        nextFrame(true, REST_TICK_MS);
        return;
      }
      slide.phase = 'warm';
      slide.warmUntil = 0;
      if (resized) { slide.has = false; slide.warmUntil = now + 300; slide.dueBeat = null; }   // the stills go with the old size
    }

    const displayW = canvas.clientWidth  || window.innerWidth;
    const displayH = canvas.clientHeight || window.innerHeight;
    const targetW  = Math.max(1, Math.floor(displayW * (window.devicePixelRatio || 1)));
    const targetH  = Math.max(1, Math.floor(displayH * (window.devicePixelRatio || 1)));
    const rescaled = powerState.on && !slide.on && adaptScale(Math.min(frameMs / 1000, 0.5), now);
    if (canvas.width !== targetW || canvas.height !== targetH || rescaled || forceResize) {
      forceResize = false;
      canvas.width  = targetW;
      canvas.height = targetH;
      curWidth  = targetW;
      curHeight = targetH;
      [renderW, renderH] = renderSize(curWidth, curHeight);
      pipeA.resize(renderW, renderH);
      pipeB.resize(renderW, renderH);
      pipeBG.resize(renderW, renderH);
      mixerPipe.resize(renderW, renderH);
      logoTarget.resize(renderW, renderH);
      // SLIDES mid-fade (e.g. fullscreen toggled): the stills are the old size, so take a fresh one, without a fade.
      if (slide.on && slide.phase === 'fade') { slide.phase = 'warm'; slide.has = false; slide.warmUntil = now + 300; slide.dueBeat = null; }
    }

    gl.disable(gl.BLEND);
    gl.disable(gl.DEPTH_TEST);

    let finalTex = null;
    if (slide.on && slide.phase === 'fade') {
      // The old still fades out over the new one (no deck renders: both are pictures already).
      const t = Math.min(1, (now - slide.fadeStart) / slide.fadeMs);
      blitInto(slide.mix, slide.cur.tex);
      blitInto(slide.mix, slide.prev.tex, 1 - t);
      finalTex = t >= 1 ? slide.cur.tex : slide.mix.tex;
      if (t >= 1) slide.phase = 'rest';
    } else if (powerState.on || powerState.warmupProgress > 0 || (powerState.shutdownProgress > 0.0 && powerState.shutdownProgress < 0.42)) {
      const texA = renderDeck(autopilotState.deckA, pipeA) ?? pipeA.clean.tex;
      const texB = renderDeck(autopilotState.deckB, pipeB) ?? pipeB.clean.tex;
      const texBG = renderDeck(autopilotState.deckBG, pipeBG);
      // The Spaz logos, between the background and the scene: MENU › SPAZ LOGOS, never over a live broadcast's
      // picture (the desktop's own). A toggle fades them over about half a second; off, they are not drawn.
      const logosWanted = viewerState.logos && !autopilotState.isLiveBroadcast;
      logoLevel = logosWanted ? Math.min(1, logoLevel + frameDt * 2) : Math.max(0, logoLevel - frameDt * 2);
      if (logoLevel > 0) {
        logoOpts.dt = frameDt; logoOpts.bpm = evalCtx.bpm; logoOpts.beats = evalCtx.beats; logoOpts.calm = viewerState.reducedNow;
        logos.render(logoTarget, logoOpts);
      }
      const mix = autopilotState.mixer || {};
      finalTex = mixerPipe.render(
        mix, texA, texB, texBG ?? pipeBG.clean.tex,
        (autopilotState.deckBG && !autopilotState.deckBG.empty) ? (autopilotState.bgAlpha ?? 1.0) : 0.0,
        logoTarget.tex, logoLevel,
        (mix.alpha ?? 1.0) * autopilotState.masterAlpha,
        frameInfo());
      if (slide.on && slide.phase === 'warm') {
        // Warming up: the canvas keeps the still until the change is over (on the bar), then this picture cuts in.
        const live = autopilotState.isLiveBroadcast;
        // A background change under way gets up to BG_WAIT_BEATS to finish, so the still rarely catches it half dark.
        if (!sceneSettled()) slide.settledAt = 0; else slide.settledAt ||= now;
        const bgDone = backgroundSettled() || now - slide.settledAt > BG_WAIT_BEATS * 60000 / Math.max(60, evalCtx.bpm || 120);
        const ready = now >= slide.warmUntil && (live ? slide.dueBeat === null || evalCtx.beats >= slide.dueBeat
          : sceneSettled() && bgDone);
        if (!ready) { nextFrame(false); return; }
        slideTargets();
        [slide.prev, slide.cur] = [slide.cur, slide.prev];
        blitInto(slide.cur, finalTex);
        slide.cuts++;
        slide.dueBeat = slideDue(evalCtx.beats);
        if (slide.has) {
          slide.phase = 'fade';
          slide.fadeStart = now;
          slide.fadeMs = SLIDE_FADE_BEATS * 60000 / Math.min(180, Math.max(60, evalCtx.bpm || 120));
          blitInto(slide.mix, slide.prev.tex);   // this frame: still all old
          finalTex = slide.mix.tex;
        } else {
          slide.phase = 'rest';
          finalTex = slide.cur.tex;
        }
        slide.has = true;
      }
    }

    // 5. CRT Post-Processing -> Canvas Screen
    gl.bindFramebuffer(gl.FRAMEBUFFER, null);
    gl.viewport(0, 0, curWidth, curHeight);
    gl.useProgram(crtProgram);
    gl.bindVertexArray(quadVAO);

    gl.activeTexture(gl.TEXTURE0);
    gl.bindTexture(gl.TEXTURE_2D, finalTex ?? mixerPipe.composite.tex);
    gl.uniform1i(crtUniforms.uTexture, 0);

    gl.uniform2f(crtUniforms.uResolution,          curWidth, curHeight);
    gl.uniform1f(crtUniforms.uTime,                elapsedTime);
    gl.uniform1f(crtUniforms.uPowerOn,             powerState.on ? 1.0 : 0.0);
    gl.uniform1f(crtUniforms.uWarmupProgress,      powerState.warmupProgress);
    gl.uniform1f(crtUniforms.uShutdownProgress,    powerState.shutdownProgress);
    // Snow fades in over ~1 s when the stream drops (not during a live broadcast: the picture comes from the desktop).
    // A tape going in or out rolls the picture through the same snow, briefly (cvState.glitchUntil).
    const snow = (cvState.noSignal && !autopilotState.isLiveBroadcast) || performance.now() < cvState.glitchUntil;
    noSignal += ((snow ? 1 : 0) - noSignal) * Math.min(1, dt * (performance.now() < cvState.glitchUntil ? 8 : 2));
    gl.uniform1f(crtUniforms.uNoSignal,            noSignal);

    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    presents++;

    if (slide.on && slide.phase === 'rest') nextFrame(true, REST_TICK_MS);   // the still is up: rest
    else nextFrame(false);
  }

  loop.start();

  installEmbedApi({
    frames: () => frameCount,
    isPaused: () => paused,
    pause() { if (paused) return; paused = true; suspendAudio(); },
    resume() {
      if (!paused || stopped || liteHold) return;
      paused = false;
      lastTime = performance.now();
      resumeAudio();
      loop.start();
    },
    // Quality floor: the render scale never goes finer than SCALES[index]'s step (0 = adaptive over all steps).
    setQuality(index) {
      adapt.ceiling = index;
      if (adapt.idx < index) { adapt.idx = index; forceResize = true; }
    },
    // Render budget in pixels (a host driving an external display raises it to the display's size).
    setMaxPixels(n) {
      if (n === maxPixels) return;
      maxPixels = n;
      adapt.idx = adapt.ceiling; adapt.wentUp = false; // a new budget: let the scaler find its level again
      forceResize = true;
    },
  });
}

function initFailed(err) {
  starting = false;
  console.error('Liquid LSD WebGL2 init error:', err);
  window.LSDHost?.failed?.(String(err));   // embed: the host falls back to its own visuals
  goLite('error');                         // standalone: the photo slideshow
}

window.addEventListener('DOMContentLoaded', () => init().catch(initFailed));
