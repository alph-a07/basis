/**
 * Generates Fumadocs reference MDX from `docs/docs-data/*.json` (single source of truth:
 * Kotlin -> docs-extract -> docs-data -> this generator -> gitignored MDX -> Fumadocs).
 *
 * Generates:
 * - one page per component (`content/docs/components/<id>.mdx`) and per modifier
 *   (`content/docs/modifiers/<id>.mdx`), each with a folder `meta.json`;
 * - the token catalogue (`content/docs/tokens.mdx`);
 * - the intent reference (`content/docs/intent.mdx`) from the documented intent groups;
 * - the patch vocabulary (`content/docs/patch-vocabulary.mdx`).
 *
 * Fails the build when an implemented component/modifier has no sidecar in
 * `docs/docs-model/sidecars/` (docs-in-lockstep / zero-phantom rule).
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

/** Strips KDoc bracket references for plain-text contexts (frontmatter, card descriptions). */
function cleanSummary(text) {
  return String(text ?? '').replace(/\[([^\]]+)\]/g, '$1');
}

export function buildFolderIndex({ title, description, entries, basePath }) {
  const lines = [];
  lines.push('---');
  lines.push(`title: ${JSON.stringify(title)}`);
  lines.push(`description: ${JSON.stringify(description)}`);
  lines.push('---');
  lines.push('');
  lines.push("import { Card, Cards } from 'fumadocs-ui/components/card';");
  lines.push('');
  lines.push('<Cards>');
  for (const entry of entries) {
    lines.push(
      `<Card title={${JSON.stringify(entry.name)}} href={${JSON.stringify(`${basePath}/${entry.id}`)}} description={${JSON.stringify(cleanSummary(entry.summary))}} />`,
    );
  }
  lines.push('</Cards>');
  lines.push('');
  return `${lines.join('\n')}\n`;
}

export function sidecarExists(entry, sidecarsDir) {
  const candidates =
    entry.kind === 'modifier' ? [`${entry.id}.sidecar.mdx`, `basis-${entry.id}.sidecar.mdx`] : [`${entry.id}.sidecar.mdx`];
  return candidates.some((name) => fs.existsSync(path.join(sidecarsDir, name)));
}

export function findMissingSidecars(entries, sidecarsDir) {
  return entries.filter((entry) => entry.kind === 'component' || entry.kind === 'modifier').filter((entry) => !sidecarExists(entry, sidecarsDir)).map((entry) => entry.id);
}

export function buildEntryPage(entry, sample, patchDoc) {
  const lifecycle = entry.lifecycle ?? {};
  const deprecatedReason =
    typeof lifecycle.deprecated === 'string' && lifecycle.deprecated ? lifecycle.deprecated : null;
  const isDeprecated = deprecatedReason !== null || lifecycle.status === 'deprecated';

  const lines = [];
  lines.push('---');
  lines.push(`title: ${JSON.stringify(entry.name)}`);
  lines.push(`description: ${JSON.stringify(cleanSummary(entry.summary))}`);
  if (lifecycle.addedIn) {
    lines.push(`addedIn: ${JSON.stringify(lifecycle.addedIn)}`);
  }
  if (isDeprecated) {
    lines.push(`deprecated: ${JSON.stringify(deprecatedReason)}`);
  }
  lines.push('---');
  lines.push('');
  lines.push("import { ApiTable } from '@/components/reference/ApiTable';");
  lines.push("import { KdocText } from '@/components/reference/KdocText';");
  const variants = entry.overview?.variants ?? [];
  const states = entry.overview?.states ?? [];
  if (variants.length > 0) {
    lines.push("import { VariantsMatrix } from '@/components/reference/VariantsMatrix';");
  }
  if (states.length > 0) {
    lines.push("import { StatesList } from '@/components/reference/StatesList';");
  }
  const overrideFields = entry.overrides?.fields ?? [];
  if (overrideFields.length > 0) {
    lines.push("import { OverridesTable } from '@/components/reference/OverridesTable';");
  }
  lines.push('');
  lines.push('## Overview');
  lines.push('');
  const metadataRows = [];
  if (entry.package) {
    metadataRows.push(`| Package | \`${entry.package}\` |`);
  }
  if (entry.family) {
    metadataRows.push(`| Family | ${escapeMdxProse(entry.family)} |`);
  }
  if (entry.kind) {
    metadataRows.push(`| Kind | ${escapeMdxProse(entry.kind)} |`);
  }
  if (entry.sourceUrl) {
    const sourceFile = entry.sourceUrl.split('/').pop() ?? entry.sourceUrl;
    metadataRows.push(`| Source | [${escapeMdxProse(sourceFile)}](${entry.sourceUrl}) |`);
  }
  if (metadataRows.length > 0) {
    lines.push('| Field | Value |');
    lines.push('| --- | --- |');
    lines.push(...metadataRows);
    lines.push('');
  }
  lines.push(`<KdocText text={${JSON.stringify(entry.description ?? entry.summary ?? '')}} />`);
  lines.push('');
  lines.push('## API');
  lines.push('');
  lines.push(`<ApiTable signatures={${JSON.stringify(entry.api?.signatures ?? [])}} />`);
  lines.push('');

  if (sample) {
    lines.push('## Sample');
    lines.push('');
    lines.push(`<Sample id={${JSON.stringify(sample.id)}} />`);
    lines.push('');
  }

  if (variants.length > 0) {
    lines.push('## Variants');
    lines.push('');
    lines.push(
      `<VariantsMatrix variants={${JSON.stringify(variants)}} states={${JSON.stringify(states)}} matrix={${JSON.stringify(entry.overrides?.matrix ?? [])}} />`,
    );
    lines.push('');
  }

  if (states.length > 0) {
    lines.push('## States');
    lines.push('');
    lines.push(`<StatesList states={${JSON.stringify(states)}} />`);
    lines.push('');
  }

  if (overrideFields.length > 0) {
    const patchFieldsByName = new Map((patchDoc?.fields ?? []).map((field) => [field.name, field]));
    const enrichedFields = overrideFields.map((name) => {
      const patchField = patchFieldsByName.get(name);
      return {
        name,
        type: patchField?.pathType ? `${patchField.type} (${patchField.pathType})` : (patchField?.type ?? 'tokenPath'),
        summary: patchField?.summary ?? null,
      };
    });
    lines.push('## Overridable Tokens');
    lines.push('');
    lines.push(`<OverridesTable fields={${JSON.stringify(enrichedFields)}} />`);
    lines.push('');
  }

  const accessibility = entry.accessibility;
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

// Backwards-compatible alias (component pages were generated by this name first).
export const buildComponentPage = buildEntryPage;

function fieldsToParameters(fields) {
  return fields.map((field) => ({
    name: field.name ?? field.id ?? '',
    type: field.type ?? '',
    defaultValue:
      field.defaultValue ??
      (field.min !== undefined && field.max !== undefined ? `${field.min}..${field.max}` : null),
    description: field.summary ?? null,
  }));
}

function collectIntentSections(node, segments, sections) {
  if (Array.isArray(node)) {
    const entries = node.filter((item) => item && typeof item === 'object');
    if (entries.length > 0 && entries.every((item) => 'id' in item || 'name' in item)) {
      sections.push({ heading: segments.join(' '), entries });
    } else {
      for (const item of node) {
        collectIntentSections(item, segments, sections);
      }
    }
    return;
  }
  if (node && typeof node === 'object') {
    if (Array.isArray(node.fields)) {
      sections.push({ heading: segments.join(' '), fields: node.fields });
    }
    for (const [key, value] of Object.entries(node)) {
      if (key === 'fields') {
        continue;
      }
      collectIntentSections(value, [...segments, key], sections);
    }
  }
}

export function buildIntentPage(intentDoc) {
  const sections = [];
  for (const group of ['identity', 'mood', 'domain', 'control']) {
    collectIntentSections(intentDoc[group], [group], sections);
  }

  const lines = [];
  lines.push('---');
  lines.push('title: "Intent Reference"');
  lines.push('description: "Every documented BasisIntent input group, field, knob, and enum entry."');
  lines.push('---');
  lines.push('');
  lines.push("import { ApiTable } from '@/components/reference/ApiTable';");
  lines.push('');

  for (const section of sections) {
    lines.push(`## ${section.heading}`);
    lines.push('');
    if (section.fields) {
      lines.push(
        `<ApiTable signatures={${JSON.stringify([{ parameters: fieldsToParameters(section.fields) }])}} />`,
      );
    } else {
      for (const entry of section.entries) {
        const label = entry.label ?? entry.id ?? entry.name;
        const range =
          entry.min !== undefined && entry.max !== undefined
            ? ` (range ${entry.min}..${entry.max}${entry.negativeLabel && entry.positiveLabel ? `, ${entry.negativeLabel} to ${entry.positiveLabel}` : ''})`
            : '';
        lines.push(`- **${escapeMdxProse(label)}** (${escapeMdxProse(entry.id ?? entry.name ?? '')})${range} — ${escapeMdxProse(entry.summary ?? '')}`);
      }
    }
    lines.push('');
  }

  return `${lines.join('\n')}\n`;
}

export function buildPatchVocabularyPage(patchDoc) {
  const lines = [];
  lines.push('---');
  lines.push('title: "Patch Vocabulary"');
  lines.push('description: "The flat component style patch fields and token-path families."');
  lines.push('---');
  lines.push('');
  lines.push("import { ApiTable } from '@/components/reference/ApiTable';");
  lines.push('');
  lines.push('## Fields');
  lines.push('');
  const parameters = (patchDoc.fields ?? []).map((field) => ({
    name: field.name,
    type: field.pathType ? `${field.type} (${field.pathType})` : field.type,
    defaultValue: null,
    description: field.summary ?? null,
  }));
  lines.push(`<ApiTable signatures={${JSON.stringify([{ parameters }])}} />`);
  lines.push('');

  if ((patchDoc.pathTypes ?? []).length > 0) {
    lines.push('## Token Path Families');
    lines.push('');
    for (const family of patchDoc.pathTypes) {
      const ladder = (family.ladder ?? []).join(', ');
      lines.push(
        `- **${escapeMdxProse(family.pathType)}** (${escapeMdxProse(family.prefix ?? '')})${ladder ? `: ${escapeMdxProse(ladder)}` : ''}`,
      );
    }
    lines.push('');
  }

  if ((patchDoc.extraFamilies ?? []).length > 0) {
    lines.push('## Extra Families');
    lines.push('');
    for (const family of patchDoc.extraFamilies) {
      lines.push(`- ${escapeMdxProse(typeof family === 'string' ? family : JSON.stringify(family))}`);
    }
    lines.push('');
  }

  return `${lines.join('\n')}\n`;
}

export function buildTokensPage(tokens) {
  const lines = [];
  lines.push('---');
  lines.push('title: "Token Catalogue"');
  lines.push('description: "Every resolved token path with its light and dark defaults."');
  lines.push('---');
  lines.push('');
  lines.push("import { TokensTable } from '@/components/reference/TokensTable';");
  lines.push('');
  lines.push('## Tokens');
  lines.push('');
  lines.push(`<TokensTable tokens={${JSON.stringify(tokens)}} />`);
  lines.push('');
  return `${lines.join('\n')}\n`;
}

function readJson(dataDir, name) {
  return JSON.parse(fs.readFileSync(path.join(dataDir, name), 'utf-8'));
}

export function generateReference({ dataDir, outDir, sidecarsDir }) {
  const componentsDoc = readJson(dataDir, 'components.json');
  const modifiersDoc = readJson(dataDir, 'modifiers.json');
  const tokensDoc = readJson(dataDir, 'tokens.json');
  const intentDoc = readJson(dataDir, 'intent.json');
  const patchDoc = readJson(dataDir, 'patch-vocabulary.json');
  const samplesDoc = readJson(dataDir, 'samples.json');
  const samples = samplesDoc.samples ?? [];

  const entries = [...componentsDoc.components, ...modifiersDoc.modifiers];
  const missingSidecars = findMissingSidecars(entries, sidecarsDir);
  if (missingSidecars.length > 0) {
    throw new Error(
      `Missing sidecar(s) for implemented entries: ${missingSidecars.join(', ')} ` +
        `(expected docs/docs-model/sidecars/<id>.sidecar.mdx)`,
    );
  }

  fs.mkdirSync(outDir, { recursive: true });

  const generated = { components: [], modifiers: [] };
  for (const entry of entries) {
    if (entry.kind !== 'component' && entry.kind !== 'modifier') {
      continue;
    }
    const folder = entry.kind === 'modifier' ? 'modifiers' : 'components';
    const entryDir = path.join(outDir, folder);
    fs.mkdirSync(entryDir, { recursive: true });
    const sample = samples.find((candidate) => candidate.owningComponent === entry.id);
    fs.writeFileSync(path.join(entryDir, `${entry.id}.mdx`), buildEntryPage(entry, sample, patchDoc), 'utf-8');
    generated[folder].push(entry.id);
  }

  const componentEntries = componentsDoc.components.filter((entry) => entry.kind === 'component');
  const modifierEntries = modifiersDoc.modifiers.filter((entry) => entry.kind === 'modifier');
  fs.writeFileSync(
    path.join(outDir, 'components', 'index.mdx'),
    buildFolderIndex({
      title: 'Components',
      description: 'Implemented Basis components and their generated API reference.',
      entries: componentEntries,
      basePath: '/docs/components',
    }),
    'utf-8',
  );
  fs.writeFileSync(
    path.join(outDir, 'modifiers', 'index.mdx'),
    buildFolderIndex({
      title: 'Modifiers',
      description: 'Foundation modifiers and their generated API reference.',
      entries: modifierEntries,
      basePath: '/docs/modifiers',
    }),
    'utf-8',
  );
  fs.writeFileSync(
    path.join(outDir, 'components', 'meta.json'),
    `${JSON.stringify({ title: 'Components', pages: ['index', ...generated.components] }, null, 2)}\n`,
    'utf-8',
  );
  fs.writeFileSync(
    path.join(outDir, 'modifiers', 'meta.json'),
    `${JSON.stringify({ title: 'Modifiers', pages: ['index', ...generated.modifiers] }, null, 2)}\n`,
    'utf-8',
  );
  fs.writeFileSync(path.join(outDir, 'tokens.mdx'), buildTokensPage(tokensDoc.tokens ?? []), 'utf-8');
  fs.writeFileSync(path.join(outDir, 'intent.mdx'), buildIntentPage(intentDoc), 'utf-8');
  fs.writeFileSync(
    path.join(outDir, 'patch-vocabulary.mdx'),
    buildPatchVocabularyPage(patchDoc),
    'utf-8',
  );

  return generated;
}

const isMain = process.argv[1] && fileURLToPath(import.meta.url) === path.resolve(process.argv[1]);
if (isMain) {
  const dataDir = path.resolve(__dirname, '../../docs-data');
  const outDir = path.resolve(__dirname, '../content/docs');
  const sidecarsDir = path.resolve(__dirname, '../../docs-model/sidecars');

  try {
    const generated = generateReference({ dataDir, outDir, sidecarsDir });
    console.log(
      `Generated reference: ${generated.components.length} component(s), ${generated.modifiers.length} modifier(s), tokens, intent, patch-vocabulary`,
    );
  } catch (error) {
    console.error(`Reference generation failed: ${error.message}`);
    process.exit(1);
  }
}
