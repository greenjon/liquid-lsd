// Checklist items from the 2026-11-26 (v71), 2026-11-28 (v72) and 2026-12-02 (v80) web TV audits that a headless browser can see.
import { test, expect } from '@playwright/test';
import { sealOff, openTV, note } from './tv';
const only = (n: string) => test.skip(test.info().project.name !== n);
/** Every message the OSD shows, in order. */
async function watchMessages(page: any) {
  await page.evaluate(() => { const w = window as any; w.__msgs = []; const el = document.getElementById('osd-msg')!;
    new MutationObserver(() => { const t = el.textContent?.trim(); if (t && w.__msgs.at(-1) !== t) w.__msgs.push(t); }).observe(el, { childList: true, characterData: true, subtree: true, attributes: true }); });
}
test('checklist 16d: a ?tape= link with a made-up id says SHOW NOT FOUND, then the radio', async ({ page, context }) => {
  only('chromium'); test.setTimeout(90_000);
  await sealOff(context);
  await context.route(/\.(ogg|mp3|m4a|opus)(\?|$)/, (r) => new URL(r.request().url()).hostname === '127.0.0.1' && !/tape/.test(r.request().url()) ? r.continue() : r.fulfill({ status: 404, body: 'nope' }));
  const tv = await openTV(page, 'tape=no_such_show_zz_1999-01-01');
  await watchMessages(page);
  await tv.on(); await page.waitForTimeout(8000);
  const msgs = await page.evaluate(() => (window as any).__msgs);
  const tape = await tv.lsd('LSD.viewerState.tapes?.current ?? null');
  note('tape_bad_id', { msgs, tape });
  expect(tape).toBeNull();
  expect(msgs.join(' | ')).toMatch(/NOT FOUND/);
});
test('checklist 16e/16d: MENU pages: SOUND has no REACT; PICTURE has VIDEO, MOTION, REDUCED MOTION, BIG GPU SCENES; TV has SPAZ LOGOS and RESET', async ({ page, context }) => {
  only('chromium');
  await sealOff(context);
  const tv = await openTV(page); await tv.on();
  await page.keyboard.press('m'); await page.waitForTimeout(300);
  const pages: Record<string, string[]> = {};
  for (const tab of ['SOUND', 'EQ', 'PICTURE', 'TV']) {
    await page.locator('#tv-menu .menu-title').getByText(tab, { exact: true }).click(); await page.waitForTimeout(250);
    pages[tab] = await page.locator('#tv-menu .menu-label').allInnerTexts();
  }
  note('menu_pages', pages);
  const find = (k: string) => pages[k] ?? [];
  expect(find('SOUND').join(' ')).not.toMatch(/REACT/);
  for (const l of ['VIDEO', 'MOTION', 'REDUCED MOTION', 'BIG GPU SCENES']) expect(find('PICTURE')).toContain(l);
  expect(find('TV')).toContain('SPAZ LOGOS');
  expect(find('TV')).toContain('RESET');
  expect(tv.errors).toEqual([]);
});
test('checklist 16e: the ? page lists V and O', async ({ page, context }) => {
  only('chromium');
  await sealOff(context);
  const tv = await openTV(page); await tv.on();
  await page.keyboard.press('?'); await page.waitForTimeout(400);
  const text = await page.evaluate(() => { const p = [...document.querySelectorAll('section,div,aside')].find((e) => (e as HTMLElement).id && /keys/i.test((e as HTMLElement).id) && !(e as HTMLElement).hidden); return (p as HTMLElement)?.innerText ?? ''; });
  note('keys_page', text.slice(0, 2000));
  expect(text).toMatch(/(^|\s)V(\s|$)/m);
  expect(text).toMatch(/(^|\s)O(\s|$)/m);
});
test('checklist 16d: chat closed, reload: not in the room until C', async ({ page, context }) => {
  only('chromium'); test.setTimeout(60_000);
  let sockets = 0;
  await sealOff(context, { chat: () => { sockets++; } });
  const tv = await openTV(page); await tv.on(); await page.waitForTimeout(3000);
  await page.evaluate(() => localStorage.setItem('lsd.chat.open', '0'));
  await page.reload(); await page.waitForFunction(() => (window as any).LSD, null, { timeout: 30000 });
  sockets = 0;
  await page.click('#tv-screen-area', { position: { x: 50, y: 50 } }); await page.waitForTimeout(4000);
  const before = sockets;
  await page.keyboard.press('c'); await page.waitForTimeout(3000);
  note('chat_join', { beforeC: before, afterC: sockets });
  expect(before).toBe(0);
  expect(sockets).toBeGreaterThan(0);
});
test('checklist 16e: AUDIO ONLY (V): radio card, picture controls dimmed and say why, chat/tapes/schedule still open', async ({ page, context }) => {
  only('chromium'); test.setTimeout(60_000);
  await sealOff(context);
  const tv = await openTV(page); await tv.on(); await watchMessages(page);
  const offNow = () => page.evaluate(() => document.getElementById('motionSwitch')?.getAttribute('aria-disabled') === 'true');
  for (let i = 0; i < 4 && !(await offNow()); i++) { await page.keyboard.press('v'); await page.waitForTimeout(400); }
  expect(await offNow()).toBe(true);
  await page.waitForTimeout(8000);   // past the power-on ident
  const dims = await page.evaluate(() => Object.fromEntries(['holdBtn', 'timeDial', 'reactDial', 'chUp', 'chDown', 'motionSwitch'].map((id) => [id, document.getElementById(id)?.getAttribute('aria-disabled')])));
  const card = await page.evaluate(() => { const c = document.getElementById('radio-card')!; const r = c.getBoundingClientRect(); return { shown: r.width > 0 && r.height > 0 && getComputedStyle(c).visibility !== 'hidden' && getComputedStyle(c).opacity !== '0', text: c.textContent?.replace(/\s+/g, ' ').trim(), rect: [r.x, r.y, r.width, r.height] }; });
  await page.screenshot({ path: 'tests/web/out/audio_only.png' });
  for (const k of ['h', 'n', 'j', 'o']) { await page.keyboard.press(k); await page.waitForTimeout(300); }
  const msgs = await page.evaluate(() => (window as any).__msgs);
  const pages: Record<string, boolean> = {};
  for (const [k, id] of [['s', 'scheduleBtn'], ['t', 'tapesBtn'], ['m', 'menuBtn']] as const) {
    await page.keyboard.press(k); await page.waitForTimeout(400);
    pages[k] = await page.evaluate((i) => document.getElementById(i)!.classList.contains('down'), id);
    await page.keyboard.press('Escape'); await page.waitForTimeout(300);
  }
  note('audio_only', { dims, card, msgs, pages });
  for (const v of Object.values(dims)) expect(v).toBe('true');
  expect(card.shown).toBe(true);
  expect(card.text).toMatch(/SPAZ RADIO/);
  expect(msgs.join(' | ')).toMatch(/AUDIO ONLY/);
  expect(Object.values(pages).every(Boolean)).toBe(true);
  expect(tv.errors).toEqual([]);
});
test('checklist 16f: COLLAGE + SLIDES with HOLD on: a live show starting keeps it held', async ({ page, context }) => {
  only('chromium'); test.setTimeout(90_000);
  let sock: any = null;
  await sealOff(context, { relay: (ws) => { sock = ws; } });
  const tv = await openTV(page); await tv.on(); await watchMessages(page);
  const vt = (id: string) => page.evaluate((i) => document.getElementById(i)?.getAttribute('aria-valuetext'), id);
  for (let i = 0; i < 4 && (await vt('videoSwitch')) !== 'COLLAGE'; i++) { await page.keyboard.press('v'); await page.waitForTimeout(400); }
  for (let i = 0; i < 3 && (await vt('motionSwitch')) !== 'SLIDES'; i++) { await page.keyboard.press('o'); await page.waitForTimeout(400); }
  await page.waitForTimeout(8000);   // past the power-on ident
  await page.keyboard.press('h'); await page.waitForTimeout(500);
  const before = { video: await vt('videoSwitch'), motion: await vt('motionSwitch'), hold: await tv.lsd('LSD.autopilotState.hold'), pressed: await page.getAttribute('#holdBtn', 'aria-pressed') };
  const t0 = Date.now(); while (!sock && Date.now() - t0 < 15000) await page.waitForTimeout(200);
  expect(sock, 'the TV connects to the relay').not.toBeNull();
  sock.send(JSON.stringify({ type: 'state_full', v: 2, clock: { bpm: 128, beats: 16, t: Date.now() }, preset: { deckA: { source: 'metaballs', params: {} }, deckB: null, deckBG: null, mixer: { balance: 0, alpha: 1 }, broadcaster: 'DJ Test' } }));
  const live = await page.waitForFunction(() => (window as any).LSD.autopilotState.isLiveBroadcast, null, { timeout: 8000 }).then(() => true, () => false);
  await page.waitForTimeout(1500);
  const after = { video: await vt('videoSwitch'), motion: await vt('motionSwitch'), hold: await tv.lsd('LSD.autopilotState.hold'), pressed: await page.getAttribute('#holdBtn', 'aria-pressed'), holdDisabled: await page.getAttribute('#holdBtn', 'aria-disabled') };
  note('16f_slides_hold_live', { before, live, after, msgs: await page.evaluate(() => (window as any).__msgs) });
  expect(before).toEqual({ video: 'COLLAGE', motion: 'SLIDES', hold: true, pressed: 'true' });
  expect(live).toBe(true);
  expect(after).toEqual({ video: 'COLLAGE', motion: 'SLIDES', hold: true, pressed: 'true', holdDisabled: 'false' });
  expect(tv.errors).toEqual([]);
});
test('checklist 16e: during a live show VIDEO and MOTION still switch, and the collage stays the collage', async ({ page, context }) => {
  only('chromium'); test.setTimeout(90_000);
  let sock: any = null;
  await sealOff(context, { relay: (ws) => { sock = ws; } });
  const tv = await openTV(page); await tv.on();
  const vt = (id: string) => page.evaluate((i) => document.getElementById(i)?.getAttribute('aria-valuetext'), id);
  for (let i = 0; i < 4 && (await vt('videoSwitch')) !== 'COLLAGE'; i++) { await page.keyboard.press('v'); await page.waitForTimeout(400); }
  const t0 = Date.now(); while (!sock && Date.now() - t0 < 15000) await page.waitForTimeout(200);
  expect(sock, 'the TV connects to the relay').not.toBeNull();
  sock.send(JSON.stringify({ type: 'state_full', v: 2, clock: { bpm: 128, beats: 16, t: Date.now() }, preset: { deckA: { source: 'metaballs', params: {} }, deckB: null, deckBG: null, mixer: { balance: 0, alpha: 1 }, broadcaster: 'DJ Test' } }));
  await page.waitForFunction(() => (window as any).LSD.autopilotState.isLiveBroadcast, null, { timeout: 8000 });
  await page.waitForTimeout(2000);
  const seen: Record<string, unknown> = { liveVideo: await vt('videoSwitch'), liveMotion: await vt('motionSwitch') };
  await page.keyboard.press('o'); await page.waitForTimeout(500); seen.motionAfterO = await vt('motionSwitch');
  await page.keyboard.press('v'); await page.waitForTimeout(800); seen.videoAfterV = await vt('videoSwitch');
  seen.stillLive = await tv.lsd('LSD.autopilotState.isLiveBroadcast');
  note('16e_live_switches', seen);
  expect(seen.liveVideo).toBe('COLLAGE');
  expect(seen.motionAfterO).not.toBe(seen.liveMotion);
  expect(seen.videoAfterV).toBe('FULL VIDEO');
  expect(seen.stillLive).toBe(true);
  expect(tv.errors).toEqual([]);
});
test('checklist 16: Space holds the scene with no tape in, and lets go again', async ({ page, context }) => {
  only('chromium'); test.setTimeout(60_000);
  await sealOff(context);
  const tv = await openTV(page); await tv.on(); await page.waitForTimeout(3000);
  const h0 = await tv.lsd('LSD.autopilotState.hold');
  await page.keyboard.press('Space'); await page.waitForTimeout(500); const h1 = await tv.lsd('LSD.autopilotState.hold');
  await page.keyboard.press('Space'); await page.waitForTimeout(500); const h2 = await tv.lsd('LSD.autopilotState.hold');
  note('space_hold', { h0, h1, h2 });
  expect([h0, h1, h2]).toEqual([false, true, false]);
  expect(tv.errors).toEqual([]);
});
