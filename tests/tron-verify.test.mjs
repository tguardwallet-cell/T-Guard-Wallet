import { readFileSync } from 'fs';
import assert from 'assert';
import { keccak256, recoverTronSigner } from '../worker/tron-verify.js';
const hex = b => [...b].map(x => x.toString(16).padStart(2,'0')).join('');
assert.strictEqual(hex(keccak256(new Uint8Array())), 'c5d2460186f7233c927e7db2dcc703c0e500b653ca82273b7bfad8045d85a470');
assert.strictEqual(hex(keccak256(new TextEncoder().encode('abc'))), '4e03657aea45a94fc7d47ba826c8d667c0d1e6e33a64a036ec44f58fa12d6c45');
const vecs = JSON.parse(readFileSync(new URL('./tron_vectors.json', import.meta.url)));
assert.strictEqual(vecs[0].addr, 'TMVQGm1qAQYVdetCeGRRkTWYYrLXuHK2HC'); // well-known address of private key 1
for (const v of vecs) {
  let ok = 0;
  for (const rec of ['1b', '1c']) { // exactly one recovery id yields the signer
    const a = await recoverTronSigner(v.msg, v.r_s + rec);
    if (a === v.addr) ok++;
  }
  assert.strictEqual(ok, 1, 'signer not recovered for ' + v.addr);
  // tampered message must not recover to the signer
  for (const rec of ['1b', '1c']) assert.notStrictEqual(await recoverTronSigner(v.msg + 'x', v.r_s + rec), v.addr);
}
assert.strictEqual(await recoverTronSigner('x', 'zz'), null);
console.log('tron-verify tests OK');
