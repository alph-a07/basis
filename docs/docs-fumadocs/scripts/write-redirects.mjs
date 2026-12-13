/**
 * Writes static redirect pages into the exported site (`out/`) for URLs that existed on the
 * Astro site but moved during cut-over. `next.config` redirects do not run under
 * `output: 'export'`, so each mapping becomes a tiny HTML page with a meta refresh.
 *
 * Tab-variant mappings are derived from `docs/docs-data/*.json` ids (no hand-kept list):
 * - /docs/components/<id>/{api,overrides,accessibility} -> /docs/components/<id>
 * - /docs/modifiers/<id>/api -> /docs/modifiers/<id>
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const dataDir = path.resolve(__dirname, '../../docs-data');
const outDir = path.resolve(__dirname, '../out');

function readDoc(name) {
  return JSON.parse(fs.readFileSync(path.join(dataDir, name), 'utf-8'));
}

const mappings = [
  ['/docs/getting-started/overview', '/docs/getting-started'],
  ['/docs/theming/intent-reference', '/docs/intent'],
];

for (const component of readDoc('components.json').components) {
  for (const tab of ['api', 'overrides', 'accessibility']) {
    mappings.push([`/docs/components/${component.id}/${tab}`, `/docs/components/${component.id}`]);
  }
}
for (const modifier of readDoc('modifiers.json').modifiers) {
  mappings.push([`/docs/modifiers/${modifier.id}/api`, `/docs/modifiers/${modifier.id}`]);
}

function redirectHtml(target) {
  return [
    '<!doctype html>',
    '<html lang="en">',
    '<head>',
    '<meta charset="utf-8">',
    '<title>Redirecting…</title>',
    `<meta http-equiv="refresh" content="0; url=${target}">`,
    `<link rel="canonical" href="${target}">`,
    '</head>',
    `<body><p>This page has moved to <a href="${target}">${target}</a>.</p></body>`,
    '</html>',
    '',
  ].join('\n');
}

let written = 0;
for (const [from, to] of mappings) {
  const filePath = path.join(outDir, from.replace(/^\//, ''), 'index.html');
  fs.mkdirSync(path.dirname(filePath), { recursive: true });
  fs.writeFileSync(filePath, redirectHtml(to), 'utf-8');
  written++;
}

console.log(`Wrote ${written} redirect page(s) into ${path.relative(process.cwd(), outDir)}`);
