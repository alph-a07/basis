/**
 * Generator test: builds the reference pages into a temp directory from the real
 * `docs/docs-data/components.json`, asserts the surface page snapshot facts, and verifies the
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
  const pageIds = generateReference({ dataDir, outDir: tmpDir, sidecarsDir });
  assert.deepEqual(pageIds, ['surface']);

  const page = fs.readFileSync(path.join(tmpDir, 'surface.mdx'), 'utf-8');
  assert.match(page, /title: "BasisSurface"/);
  assert.match(page, /import \{ ApiTable \} from '@\/components\/reference\/ApiTable';/);
  assert.match(page, /"name":"variant"/);
  assert.match(page, /"type":"SurfaceVariant"/);
  assert.match(page, /<Sample id=\{"annotation_surface"\} \/>/);
  assert.match(page, /## Accessibility/);

  const meta = JSON.parse(fs.readFileSync(path.join(tmpDir, 'meta.json'), 'utf-8'));
  assert.deepEqual(meta.pages, ['surface']);

  // Missing-sidecar failure mode: every implemented component needs a sidecar.
  const emptySidecars = fs.mkdtempSync(path.join(os.tmpdir(), 'basis-sidecars-'));
  assert.throws(
    () => generateReference({ dataDir, outDir: path.join(tmpDir, 'x'), sidecarsDir: emptySidecars }),
    /Missing sidecar\(s\) for implemented component\(s\): surface/,
  );

  // Prose escaping: bracketed KDoc references must not become MDX links.
  const componentsDoc = JSON.parse(fs.readFileSync(path.join(dataDir, 'components.json'), 'utf-8'));
  const synthetic = {
    ...componentsDoc.components[0],
    description: 'Sets [LocalBasisContentColor] for {descendants}.',
  };
  const syntheticPage = buildComponentPage(synthetic);
  assert.match(syntheticPage, /\\\[LocalBasisContentColor\\\]/);

  console.log('generate-reference tests passed');
} finally {
  fs.rmSync(tmpDir, { recursive: true, force: true });
}
