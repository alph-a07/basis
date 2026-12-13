/**
 * Failing-fixture tests for the SSoT remark lint: valid MDX referencing real generated symbols
 * passes; MDX mentioning a phantom Basis symbol or a mistyped token path fails the build.
 */
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import remarkMdx from 'remark-mdx';
import remarkParse from 'remark-parse';
import { unified } from 'unified';

import { createSsotLintPlugin } from './ssot-lint.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const dataDir = path.resolve(__dirname, '../../docs-data');

function readDoc(name) {
  return JSON.parse(fs.readFileSync(path.join(dataDir, name), 'utf-8'));
}

const allowlists = {
  symbols: readDoc('references.json').references.map((entry) => entry.symbol),
  tokenPaths: readDoc('tokens.json').tokens.map((token) => token.path),
  componentIds: readDoc('components.json').components.map((component) => component.id),
  modifierIds: readDoc('modifiers.json').modifiers.map((modifier) => modifier.id),
  knobIds: [],
};

function process(source, filePath = 'fixture.mdx') {
  const processor = unified().use(remarkParse).use(remarkMdx).use(createSsotLintPlugin(allowlists));
  const tree = processor.parse(source);
  return processor.runSync(tree, { path: filePath });
}

// Valid: real Basis symbols, a real token path, and a real ComponentId entry.
process(
  [
    '# Surface',
    '',
    'Render with `BasisTheme` and `BasisSurfaceDefaults.shape`. The background is',
    '`color.surface.default`, overridable via `ComponentId.Surface`.',
    '',
    '```kotlin',
    'val color = BasisTheme.colors.surface.default',
    '```',
    '',
    'Add it to `build.gradle.kts` (see `settings.gradle.kts`).',
    '',
    'OKLCH components `L`, `C`, and `H` plus treatment `Fill` are fine here.',
  ].join('\n'),
);

// Invalid: phantom component + mistyped token path must both be reported.
assert.throws(
  () =>
    process(
      ['# Button', '', 'Use `BasisButon` with `color.surface.defualt` for the fill.'].join('\n'),
      'fixture-invalid.mdx',
    ),
  (error) => {
    assert.match(error.message, /SSoT lint failed in fixture-invalid\.mdx/);
    assert.match(error.message, /unknown symbol "BasisButon"/);
    assert.match(error.message, /unknown token path "color\.surface\.defualt"/);
    return true;
  },
);

// Invalid: unknown ComponentId entry.
assert.throws(
  () => process('Rules for `ComponentId.Button` apply here.'),
  /unknown ComponentId entry "ComponentId\.Button"/,
);

console.log('ssot-lint tests passed');
