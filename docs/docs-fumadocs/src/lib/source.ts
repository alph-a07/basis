import { loader } from 'fumadocs-core/source';
import { applyMdxPreset } from 'fumadocs-mdx/config';
import { defineDocs } from 'fumadocs-mdx/macro';
import rehypeSlug from 'rehype-slug';

import { createSsotLintPlugin } from '../../scripts/ssot-lint.mjs';
import componentsData from '../../../docs-data/components.json';
import intentData from '../../../docs-data/intent.json';
import modifiersData from '../../../docs-data/modifiers.json';
import referencesData from '../../../docs-data/references.json';
import tokensData from '../../../docs-data/tokens.json';

function collectKnobIds(intent: unknown): string[] {
  const ids = new Set<string>();
  const visit = (node: unknown): void => {
    if (Array.isArray(node)) {
      node.forEach(visit);
      return;
    }
    if (node && typeof node === 'object') {
      for (const [key, value] of Object.entries(node)) {
        if ((key === 'name' || key === 'id') && typeof value === 'string') {
          ids.add(value);
        }
        visit(value);
      }
    }
  };
  visit(intent);
  const knobs = (intent as { mood?: { knobs?: Record<string, unknown> } })?.mood?.knobs;
  if (knobs) {
    Object.keys(knobs).forEach((key) => ids.add(key));
  }
  return [...ids];
}

const ssotLint = createSsotLintPlugin({
  symbols: referencesData.references.map((entry) => entry.symbol),
  tokenPaths: tokensData.tokens.map((token) => token.path),
  componentIds: componentsData.components.map((component) => component.id),
  modifierIds: modifiersData.modifiers.map((modifier) => modifier.id),
  knobIds: collectKnobIds(intentData),
});

const docs = defineDocs({
  dir: 'content/docs',
  docs: {
    // applyMdxPreset keeps the default preset (incl. GFM tables); collection-level
    // mdxOptions without it would drop every default plugin.
    mdxOptions: applyMdxPreset({
      remarkPlugins: [ssotLint],
      rehypePlugins: [rehypeSlug],
    }),
  },
});

export const source = loader({
  baseUrl: '/docs',
  source: docs.toFumadocsSource(),
});
