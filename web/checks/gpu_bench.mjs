// GPU cost per source: node web/checks/gpu_bench.mjs [--phone] [WxH ...] [source ...]
// Renders each source (its first web-* preset, or its stock-* one) at the given sizes, waits for the GPU after every
// frame and prints ms per frame, so it measures the GPU, not the (throttled) frame timer.
// Without --phone it runs in headless Firefox on this machine. With --phone it prints an address to open in the
// phone's browser and waits; the numbers show on the phone and here. It serves only web/, until the phone reports.
// Over 33 ms (under 30 fps) at the internal render size is too heavy; over ~15 ms at 768x432 belongs in heavySources.
import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const web = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const args = process.argv.slice(2);
const phone = args.includes('--phone');
const PHONE_PORT = 8765;
const sizeArgs = args.filter((a) => /^\d+x\d+$/.test(a));
const only = args.filter((a) => !a.startsWith('--') && !sizeArgs.includes(a));
const sizes = sizeArgs.length ? sizeArgs : ['1280x720', '768x432'];
// On a phone: the scenes in question, a light one to compare with, and three the TV already treats as heavy.
const PHONE_SOURCES = ['kuramoto', 'multipole', 'chladni_cymatics', 'lenia', 'reaction_diffusion', 'pseudo_kleinian'];
const catalog = JSON.parse(fs.readFileSync(path.join(web, 'catalog.json'), 'utf8'));
const presetFiles = fs.readdirSync(path.join(web, 'presets')).filter((f) => /^(web|stock)-/.test(f))
  .sort((a, b) => b.startsWith('web-') - a.startsWith('web-') || (a < b ? -1 : 1)); // stock-* only for a source without a web-* preset
const bySource = new Map();
for (const f of presetFiles) {
  const src = JSON.parse(fs.readFileSync(path.join(web, 'presets', f), 'utf8')).visualSourceType;
  if (!bySource.has(src) && catalog.sources.some((s) => s.id === src)) bySource.set(src, f.replace('.lsd', ''));
}
const mime = { '.html': 'text/html', '.js': 'text/javascript', '.json': 'application/json' };
let resolveReport;
const server = http.createServer((req, res) => {
  const url = new URL(req.url, 'http://x');
  if (url.pathname === '/report') { let b = ''; req.on('data', (c) => (b += c)); req.on('end', () => { res.end('ok'); resolveReport(JSON.parse(b)); }); return; }
  if (url.pathname === '/') { res.writeHead(302, { Location: page }); return res.end(); } // a short address to type on a phone
  const p = path.normalize(path.join(web, decodeURIComponent(url.pathname)));
  if (!p.startsWith(web + path.sep) || !fs.existsSync(p) || fs.statSync(p).isDirectory()) { res.statusCode = 404; return res.end(); }
  res.setHeader('Content-Type', mime[path.extname(p)] || 'text/plain');
  res.end(fs.readFileSync(p));
});
await new Promise((r) => server.listen(phone ? PHONE_PORT : 0, phone ? '0.0.0.0' : '127.0.0.1', r));
const wanted = only.length ? only : phone ? PHONE_SOURCES : [...bySource.keys()];
const unknown = wanted.filter((s) => !bySource.has(s));
if (unknown.length) { console.error(`No web preset for: ${unknown.join(', ')}`); process.exit(1); }
const page = `/checks/gpu_bench.html?sizes=${sizes.join(',')}&n=${phone ? 60 : 20}&presets=${wanted.map((s) => bySource.get(s)).join(',')}`;
const reported = new Promise((r) => { resolveReport = r; });
let rep;
if (phone) {
  const lan = Object.values(os.networkInterfaces()).flat().filter((i) => i.family === 'IPv4' && !i.internal).map((i) => `http://${i.address}:${PHONE_PORT}/`);
  console.log(`On the phone (same Wi-Fi) open:  ${lan.join('  or  ')}`);
  console.log(`Or over USB: adb reverse tcp:${PHONE_PORT} tcp:${PHONE_PORT}, then open http://localhost:${PHONE_PORT}/`);
  console.log('Keep the screen on until it says Done. Ctrl+C to give up.');
  rep = await reported;
} else {
  const profile = fs.mkdtempSync(path.join(os.tmpdir(), 'lsd-ff-'));
  fs.writeFileSync(path.join(profile, 'user.js'), 'user_pref("webgl.sanitize-unmasked-renderer", false);\n');
  const ff = spawn('firefox', ['--headless', '--no-remote', '--profile', profile, `http://127.0.0.1:${server.address().port}${page}`], { stdio: 'ignore' });
  rep = await Promise.race([reported, new Promise((r) => { setTimeout(() => r({ fatal: 'timeout' }), 300000 * sizes.length); })]);
  ff.kill('SIGKILL');
  fs.rmSync(profile, { recursive: true, force: true });
}
if (rep.fatal) { console.error(rep.fatal); process.exit(1); }
console.log(`GPU: ${rep.renderer}   (ms per frame, source only; 33 ms = 30 fps)`);
console.log('source'.padEnd(22) + sizes.map((s) => s.padStart(11)).join(''));
for (const r of rep.results.sort((a, b) => b.ms[0] - a.ms[0])) {
  console.log(r.source.padEnd(22) + r.ms.map((m) => m.toFixed(1).padStart(11)).join(''));
}
process.exit(0); // the phone keeps its connection open, and the timeout timer is still pending
