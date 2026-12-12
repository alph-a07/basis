/**
 * Renders extracted KDoc description text with `[Symbol]` references resolved to links via
 * `docs/docs-data/references.json` (the same resolution `format-kdoc` applies on the Astro site).
 * Unresolved bracketed names (e.g. KDoc parameter references like `[color]`) render as code;
 * backtick spans render as code.
 */
import type { ReactNode } from 'react';

import referencesData from '../../../../docs-data/references.json';

interface ReferenceEntry {
  symbol: string;
  kind: string;
  href: string;
}

const bySymbol = new Map<string, ReferenceEntry>(
  (referencesData.references as ReferenceEntry[]).map((entry) => [entry.symbol, entry]),
);

function resolveReference(symbol: string): ReferenceEntry | undefined {
  const clean = symbol.replace(/\(\)$/, '').trim();
  let current = clean;
  while (current) {
    const hit = bySymbol.get(current);
    if (hit) {
      return hit;
    }
    const dot = current.lastIndexOf('.');
    if (dot < 0) {
      break;
    }
    current = current.slice(0, dot);
  }
  const firstSegment = clean.split('.')[0];
  return firstSegment !== clean ? bySymbol.get(firstSegment) : undefined;
}

const TOKEN_RE = /(\[[^\]]+\]|`[^`]+`)/g;

export function KdocText({ text }: { text: string }) {
  const parts: ReactNode[] = [];
  let lastIndex = 0;
  let key = 0;

  for (const match of text.matchAll(TOKEN_RE)) {
    const index = match.index;
    if (index > lastIndex) {
      parts.push(text.slice(lastIndex, index));
    }
    const token = match[0];
    if (token.startsWith('`')) {
      parts.push(
        <code key={key++} className="font-mono text-[0.85em]">
          {token.slice(1, -1)}
        </code>,
      );
    } else {
      const symbol = token.slice(1, -1);
      const entry = resolveReference(symbol);
      if (entry) {
        const external = entry.kind === 'external' || /^https?:\/\//.test(entry.href);
        parts.push(
          <a
            key={key++}
            href={entry.href}
            {...(external ? { target: '_blank', rel: 'noopener noreferrer' } : {})}
            className="text-fd-primary underline decoration-dotted underline-offset-2"
          >
            {symbol}
          </a>,
        );
      } else {
        parts.push(
          <code key={key++} className="font-mono text-[0.85em]">
            {symbol}
          </code>,
        );
      }
    }
    lastIndex = index + token.length;
  }
  if (lastIndex < text.length) {
    parts.push(text.slice(lastIndex));
  }

  return <>{parts}</>;
}
