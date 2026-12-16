// Builds ./www — everything is local (no CDN) so the strict CSP (script-src 'self') holds.
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const root = path.resolve(path.dirname(new URL(import.meta.url).pathname), '..');
const www = path.join(root, 'www');
const nm = (p) => path.join(root, 'node_modules', p);
const must = (p) => { if (!fs.existsSync(p)) throw new Error('Missing build input: ' + p + ' (run npm ci first)'); return p; };

fs.rmSync(www, { recursive: true, force: true });
fs.mkdirSync(path.join(www, 'vendor'), { recursive: true });
fs.mkdirSync(path.join(www, 'fonts', 'files'), { recursive: true });

// app files
fs.copyFileSync(must(path.join(root, 'index.html')), path.join(www, 'index.html'));
fs.copyFileSync(must(path.join(root, 'privacy.html')), path.join(www, 'privacy.html'));
for (const f of ['app.js', 'vault.js', 'extras.js', 'features.js', 'bio.js', 'wcore.js', 'p2p.js']) fs.copyFileSync(must(path.join(root, 'src', f)), path.join(www, f));

// vendored libraries (pinned by package.json / lockfile)
const vend = {
  'tronweb.js': 'tronweb/dist/TronWeb.js',
  'ethers.js': 'ethers/dist/ethers.umd.min.js',
  'qrcode.js': 'qrcode-generator/qrcode.js',
  'jsqr.js': 'jsqr/dist/jsQR.js'
};
for (const [out, src] of Object.entries(vend)) fs.copyFileSync(must(nm(src)), path.join(www, 'vendor', out));

// fonts (Cairo, Arabic + Latin subsets)
const weights = [400, 600, 700, 800];
let css = '';
for (const w of weights) for (const sub of ['arabic', 'latin']) {
  const f = nm(`@fontsource/cairo/${sub}-${w}.css`);
  css += fs.readFileSync(must(f), 'utf8').replace(/url\(\.\/files\/([^)]+)\)/g, 'url(./files/$1)') + '\n';
}
fs.writeFileSync(path.join(www, 'fonts', 'fonts.css'), css);
for (const file of fs.readdirSync(must(nm('@fontsource/cairo/files')))) {
  if (/^cairo-(arabic|latin)-(400|600|700|800)-normal\.woff2?$/.test(file))
    fs.copyFileSync(nm('@fontsource/cairo/files/' + file), path.join(www, 'fonts', 'files', file));
}

// Tailwind v3 CLI → app.css
execFileSync(process.execPath, [must(nm('tailwindcss/lib/cli.js')), '-c', path.join(root, 'tailwind.config.js'),
  '-i', path.join(root, 'src', 'input.css'), '-o', path.join(www, 'app.css'), '--minify'], { stdio: 'inherit', cwd: root });

// sanity: no remote URLs may remain in the shipped html
const html = fs.readFileSync(path.join(www, 'index.html'), 'utf8');
const remote = (html.match(/(?:src|href)="https?:\/\/[^"]+"/g) || []).filter(u => !u.includes('privacy'));
if (remote.length) throw new Error('Remote resource in index.html: ' + remote.join(', '));
console.log('www built OK');
