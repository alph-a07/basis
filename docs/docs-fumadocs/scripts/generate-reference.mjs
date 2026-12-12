/**
 * Generates Fumadocs reference MDX pages from `docs/docs-data/*.json` (single source of truth:
 * Kotlin -> docs-extract -> docs-data -> this generator -> gitignored MDX -> Fumadocs).
 *
 * Currently generates one page per component (`content/docs/components/<id>.mdx`, gitignored)
 * plus a `meta.json` ordering the folder. Fails the build when an implemented component has no
 * sidecar in `docs/docs-model/sidecars/` (zero-phantom / docs-in-lockstep rule).
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

function escapeMdxProse(text) {
  return String(text)
    .replace(/\\/g, '\\\\')
    .replace(/([[\]`{}<>])/g, '\\$1');
}

export function findMissingSidecars(components, sidecarsDir) {
  return components
    .map((component) => component.id)
    .filter((id) => !fs.existsSync(path.join(sidecarsDir, `${id}.sidecar.mdx`)));
}

export function buildComponentPage(component, sample) {
  const lines = [];
  lines.push('---');
  lines.push(`title: ${JSON.stringify(component.name)}`);
  lines.push(`description: ${JSON.stringify(component.summary ?? '')}`);
  lines.push('---');
  lines.push('');
  lines.push("import { ApiTable } from '@/components/reference/ApiTable';");
  lines.push('');
  lines.push('## Overview');
  lines.push('');
  lines.push(escapeMdxProse(component.description ?? component.summary ?? ''));
  lines.push('');
  lines.push('## API');
  lines.push('');
  lines.push(`<ApiTable signatures={${JSON.stringify(component.api?.signatures ?? [])}} />`);
  lines.push('');

  if (sample) {
    lines.push('## Sample');
    lines.push('');
    lines.push(`<Sample id={${JSON.stringify(sample.id)}} />`);
    lines.push('');
  }

  const fields = component.overrides?.fields ?? [];
  if (fields.length > 0) {
    lines.push('## Overridable Tokens');
    lines.push('');
    lines.push('Token families this component consumes through `BasisTheme`, overridable via intent:');
    lines.push('');
    for (const field of fields) {
      lines.push(`- \`${field}\``);
    }
    lines.push('');
  }

  const accessibility = component.accessibility;
  if (accessibility) {
    lines.push('## Accessibility');
    lines.push('');
    if (accessibility.role) {
      lines.push(`- Semantic role: \`${accessibility.role}\``);
    }
    if (accessibility.touchTarget?.enforced) {
      lines.push(
        `- Minimum touch target: ${accessibility.touchTarget.minWidthDp}dp × ${accessibility.touchTarget.minHeightDp}dp (enforced)`,
      );
    }
    if (accessibility.reducedMotion?.fallbackDescription) {
      lines.push(`- Reduced motion: ${escapeMdxProse(accessibility.reducedMotion.fallbackDescription)}`);
    }
    lines.push('');
  }

  return `${lines.join('\n')}\n`;
}

export function generateReference({ dataDir, outDir, sidecarsDir }) {
  const componentsDoc = JSON.parse(fs.readFileSync(path.join(dataDir, 'components.json'), 'utf-8'));
  const samplesDoc = JSON.parse(fs.readFileSync(path.join(dataDir, 'samples.json'), 'utf-8'));

  const missingSidecars = findMissingSidecars(componentsDoc.components, sidecarsDir);
  if (missingSidecars.length > 0) {
    throw new Error(
      `Missing sidecar(s) for implemented component(s): ${missingSidecars.join(', ')} ` +
        `(expected docs/docs-model/sidecars/<id>.sidecar.mdx)`,
    );
  }

  fs.mkdirSync(outDir, { recursive: true });

  const pageIds = [];
  for (const component of componentsDoc.components) {
    if (component.kind !== 'component') {
      continue;
    }
    const sample = (samplesDoc.samples ?? []).find((entry) => entry.owningComponent === component.id);
    fs.writeFileSync(path.join(outDir, `${component.id}.mdx`), buildComponentPage(component, sample), 'utf-8');
    pageIds.push(component.id);
  }

  fs.writeFileSync(
    path.join(outDir, 'meta.json'),
    `${JSON.stringify({ title: 'Components', pages: pageIds }, null, 2)}\n`,
    'utf-8',
  );

  return pageIds;
}

const isMain = process.argv[1] && fileURLToPath(import.meta.url) === path.resolve(process.argv[1]);
if (isMain) {
  const dataDir = path.resolve(__dirname, '../../docs-data');
  const outDir = path.resolve(__dirname, '../content/docs/components');
  const sidecarsDir = path.resolve(__dirname, '../../docs-model/sidecars');

  try {
    const pageIds = generateReference({ dataDir, outDir, sidecarsDir });
    console.log(`Generated reference pages: ${pageIds.join(', ') || '(none)'}`);
  } catch (error) {
    console.error(`Reference generation failed: ${error.message}`);
    process.exit(1);
  }
}
