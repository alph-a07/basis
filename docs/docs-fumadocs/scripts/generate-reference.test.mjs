/**
 * Generator test: builds the reference pages into a temp directory from the real
 * `docs/docs-data/*.json` files, asserts generated page facts, and verifies the
 * missing-sidecar failure mode.
 */
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import { buildComponentPage, generateReference } from './generate-reference.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const dataDir = path.resolve(__dirname, '../../docs-data');
const sidecarsDir = path.resolve(__dirname, '../../docs-model/sidecars');

const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'basis-reference-'));
try {
  const generated = generateReference({ dataDir, outDir: tmpDir, sidecarsDir });
  const expectedModifiers = JSON.parse(fs.readFileSync(path.join(dataDir, 'modifiers.json'), 'utf-8')).modifiers.map(
    (entry) => entry.id,
  );
  assert.deepEqual(generated.components, ['surface']);
  assert.deepEqual(generated.modifiers, expectedModifiers);

  const page = fs.readFileSync(path.join(tmpDir, 'components', 'surface.mdx'), 'utf-8');
  assert.match(page, /title: "BasisSurface"/);
  assert.match(page, /import \{ ApiTable \} from '@\/components\/reference\/ApiTable';/);
  assert.match(page, /"name":"variant"/);
  assert.match(page, /"type":"SurfaceVariant"/);
  assert.match(page, /<Sample id=\{"annotation_surface"\} \/>/);
  assert.match(page, /addedIn: "0\.1\.0"/);
  assert.match(page, /\| Package \| `io\.github\.alph_a07\.basis\.components\.surface` \|/);
  assert.match(page, /## Variants/);
  assert.match(page, /<VariantsMatrix/);
  assert.match(page, /## States/);
  assert.match(page, /<StatesList/);
  assert.match(page, /## Overridable Tokens/);
  assert.match(page, /<OverridesTable/);
  assert.match(page, /## Accessibility/);

  const meta = JSON.parse(fs.readFileSync(path.join(tmpDir, 'components', 'meta.json'), 'utf-8'));
  assert.deepEqual(meta.pages, ['index', 'surface']);
  assert.match(page, /\| Field \| Value \|/);
  assert.match(page, /<KdocText text=/);

  const componentsIndex = fs.readFileSync(path.join(tmpDir, 'components', 'index.mdx'), 'utf-8');
  assert.match(componentsIndex, /<Card title=\{"BasisSurface"\} href=\{"\/docs\/components\/surface"\}/);

  const modifierPage = fs.readFileSync(path.join(tmpDir, 'modifiers', 'basis-border.mdx'), 'utf-8');
  assert.match(modifierPage, /title: "basisBorder"/);
  assert.match(
    modifierPage,
    /description: "Applies a border stroke with a specified color, width, and shape\."/,
  );
  assert.match(modifierPage, /<Sample id=\{"annotation_basis_border"\} \/>/);

  const tokensPage = fs.readFileSync(path.join(tmpDir, 'tokens.mdx'), 'utf-8');
  assert.match(tokensPage, /"path":"color\.surface\.default"/);

  const intentPage = fs.readFileSync(path.join(tmpDir, 'intent.mdx'), 'utf-8');
  assert.match(intentPage, /## design density/);
  assert.match(intentPage, /"name":"brandColor"/);

  const patchPage = fs.readFileSync(path.join(tmpDir, 'patch-vocabulary.mdx'), 'utf-8');
  assert.match(patchPage, /"name":"surface"/);

  // Missing-sidecar failure mode: every implemented entry needs a sidecar.
  const emptySidecars = fs.mkdtempSync(path.join(os.tmpdir(), 'basis-sidecars-'));
  assert.throws(
    () => generateReference({ dataDir, outDir: path.join(tmpDir, 'x'), sidecarsDir: emptySidecars }),
    /Missing sidecar\(s\) for implemented entries: surface, /,
  );

  // Overview descriptions render through KdocText (bracket refs stay inside the JSON string
  // prop, where the component resolves them to links) instead of raw MDX prose.
  const componentsDoc = JSON.parse(fs.readFileSync(path.join(dataDir, 'components.json'), 'utf-8'));
  const synthetic = {
    ...componentsDoc.components[0],
    description: 'Sets [LocalBasisContentColor] for {descendants}.',
  };
  const syntheticPage = buildComponentPage(synthetic);
  assert.match(syntheticPage, /<KdocText text=\{"Sets \[LocalBasisContentColor\] for \{descendants\}\."\} \/>/);

  console.log('generate-reference tests passed');
} finally {
  fs.rmSync(tmpDir, { recursive: true, force: true });
}
