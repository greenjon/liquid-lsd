// node --test web/tools/isf_state.test.mjs : ISFState keeps fixed-size pass targets when only the output size changes.
import test from 'node:test';
import assert from 'node:assert/strict';
import { ISFState } from '../isf.js';

function fakeGl() {
  let n = 0;
  const live = new Set();
  const make = () => { const o = { id: ++n }; live.add(o); return o; };
  const known = { live, createTexture: make, createFramebuffer: make, deleteTexture: (o) => live.delete(o), deleteFramebuffer: (o) => live.delete(o) };
  return new Proxy(known, { get: (t, k) => t[k] ?? (typeof k === 'string' && /^[A-Z]/.test(k) ? k : () => {}) });
}
const prog = () => ({ passes: [
  { target: 'grid', persistent: true, float: true, width: () => 512, height: () => 512 },
  { target: 'ctrl', persistent: false, float: false, width: () => 1, height: () => 1 },
  { target: 'trail', persistent: true, float: false, width: null, height: null },
  { target: null, persistent: false },
] });

test('a resize keeps the fixed-size targets, recreates the others and leaks nothing', () => {
  const gl = fakeGl(), p = prog(), s = new ISFState();
  s.ensure(gl, p, 1280, 720, true);
  const grid = s.persistent.get('grid'), ctrl = s.regular.get('ctrl'), trail = s.persistent.get('trail');
  const count = gl.live.size;
  s.ensure(gl, p, 960, 540, true);
  assert.equal(s.persistent.get('grid'), grid);
  assert.equal(s.regular.get('ctrl'), ctrl);
  assert.notEqual(s.persistent.get('trail'), trail);
  assert.equal(s.persistent.get('trail').front.w, 960);
  assert.equal(gl.live.has(trail.front.tex), false);
  assert.equal(gl.live.size, count);
  s.dispose(gl);
  assert.equal(gl.live.size, 0);
});

test('another shader starts from empty targets, whatever their size', () => {
  const gl = fakeGl(), s = new ISFState();
  s.ensure(gl, prog(), 1280, 720, true);
  const grid = s.persistent.get('grid');
  s.ensure(gl, prog(), 1280, 720, true);
  assert.notEqual(s.persistent.get('grid'), grid);
  assert.equal(gl.live.has(grid.front.tex), false);
});
