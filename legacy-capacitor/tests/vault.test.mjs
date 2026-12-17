import { createRequire } from 'module';
const require = createRequire(import.meta.url);
const Vault = require('../src/vault.js');
import assert from 'assert';
const data = { wallets: [{ id: 'w1', pk: 'a'.repeat(64), mnemonic: 'x y z' }], active: 'w1' };
let t0 = Date.now();
const s = await Vault.create(data, '482915');
console.log('create ms', Date.now() - t0);
assert(!s.blob.includes('aaaaaaaa'), 'plaintext leaked');
const o = await Vault.open(s.blob, '482915');
assert.deepStrictEqual(o.data, data);
await assert.rejects(Vault.open(s.blob, '482916'), /BAD_PIN/);
// tamper
const p = JSON.parse(s.blob); p.c = p.c.slice(0, -4) + 'AAAA';
await assert.rejects(Vault.open(JSON.stringify(p), '482915'), /BAD_PIN/);
// downgrade iteration attack
const p2 = JSON.parse(s.blob); p2.it = 1;
await assert.rejects(Vault.open(JSON.stringify(p2), '482915'), /BAD_VAULT/);
// save with derived key gives fresh IV and opens
const b2 = await Vault.save({ ...data, active: 'w2' }, o);
assert.notStrictEqual(JSON.parse(b2).i, JSON.parse(s.blob).i);
assert.strictEqual((await Vault.open(b2, '482915')).data.active, 'w2');
// pin policy
for (const w of ['123456','111111','654321','000000','121212','123123','12345','abcdef']) assert(Vault.isWeakPin(w), w);
for (const g of ['482915','730184','905261']) assert(!Vault.isWeakPin(g), g);
assert.strictEqual(Vault.lockSeconds(4), 0); assert.strictEqual(Vault.lockSeconds(5), 30); assert.strictEqual(Vault.lockSeconds(20), 3600);
console.log('vault tests OK');
