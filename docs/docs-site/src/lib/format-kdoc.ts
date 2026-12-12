import referencesDoc from '../../../docs-data/references.json';
import { resolvePath } from './paths';

/**
 * Maps Kotlin, Jetpack Compose, and Basis symbols to documentation URLs.
 *
 * Populated dynamically from the generated SSoT `docs/docs-data/references.json` index.
 */
interface SymbolInfo {
  url: string;
  external: boolean;
  title?: string;
}

const SYMBOL_MAP: Record<string, SymbolInfo> = Object.fromEntries(
  referencesDoc.references.map((entry) => [
    entry.symbol,
    {
      url: entry.href,
      external: entry.kind === 'external',
      title: entry.title,
    },
  ]),
);

/**
 * Pre-sorted symbol keys in descending length order so compound/dotted symbols
 * (e.g. `Color.Unspecified`, `Role.Button`) are matched before their parent prefixes (`Color`, `Role`).
 */
const SORTED_SYMBOLS: string[] = Object.keys(SYMBOL_MAP).sort((a, b) => b.length - a.length);

function resolveSymbolInfo(symbol: string): SymbolInfo | undefined {
  const clean = symbol.replace(/\(\)$/, '').replace(/\?$/, '');
  if (SYMBOL_MAP[symbol]) return SYMBOL_MAP[symbol];
  if (SYMBOL_MAP[clean]) return SYMBOL_MAP[clean];

  const dotIndex = clean.indexOf('.');
  if (dotIndex > 0) {
    const prefix = clean.slice(0, dotIndex);
    if (prefix !== 'Modifier' && SYMBOL_MAP[prefix]) {
      return SYMBOL_MAP[prefix];
    }
  }
  return undefined;
}

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function getExternalIconSvg(): string {
  return '<svg class="kdoc-external-icon" width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"></path><polyline points="15 3 21 3 21 9"></polyline><line x1="10" y1="14" x2="21" y2="3"></line></svg>';
}

function renderAnchor(displayText: string, info: SymbolInfo): string {
  const isExternal = info.external || info.url.startsWith('http://') || info.url.startsWith('https://');
  const externalAttrs = isExternal ? ' target="_blank" rel="noopener noreferrer"' : '';
  const titleAttr = info.title ? ` title="${escapeHtml(info.title)}"` : '';
  const icon = isExternal ? getExternalIconSvg() : '';
  const targetUrl = resolvePath(info.url);
  return `<a href="${targetUrl}" class="kdoc-symbol-link${isExternal ? ' external' : ''}"${externalAttrs}${titleAttr}><code>${escapeHtml(displayText)}</code>${icon}</a>`;
}

/**
 * Formats a single symbol into an interactive link or pill.
 */
function renderSymbolTag(symbol: string): string {
  const info = resolveSymbolInfo(symbol);
  if (info && info.url) {
    return renderAnchor(symbol, info);
  }
  return `<code class="kdoc-symbol-ref">${escapeHtml(symbol)}</code>`;
}

/**
 * Formats KDoc references, markdown links, and inline code into enhanced HTML.
 *
 * Replaces:
 * - `[Symbol]` references with interactive links (when mapped) or styled symbol pills.
 * - `[Label][Target]` references with labeled links or styled code.
 * - `[Label](url)` standard markdown links.
 * - `` `code` `` inline backticks with interactive symbol links (if recognized) or styled code badges.
 * - `**bold**` and `*italic*` inline markdown emphasis.
 *
 * @param text Raw documentation string from KDoc or sidecars.
 * @return Formatted HTML string ready for injection.
 */
export function formatKdoc(text: string | null | undefined): string {
  if (!text) {
    return '';
  }

  const tokens: string[] = [];
  let tokenCounter = 0;

  function pushToken(html: string): string {
    const placeholder = `__KDOC_TOKEN_${tokenCounter}__`;
    tokens[tokenCounter] = html;
    tokenCounter++;
    return placeholder;
  }

  let processed = text;

  // 1. Markdown links: [Label](url)
  processed = processed.replace(/\[([^\]]+)\]\(([^)]+)\)/g, (_, label, url) => {
    const isExternal = url.startsWith('http://') || url.startsWith('https://');
    const externalAttrs = isExternal ? ' target="_blank" rel="noopener noreferrer"' : '';
    const safeUrl = escapeHtml(resolvePath(url));
    const safeLabel = escapeHtml(label);
    const icon = isExternal ? getExternalIconSvg() : '';
    return pushToken(`<a href="${safeUrl}" class="kdoc-link${isExternal ? ' external' : ''}"${externalAttrs}>${safeLabel}${icon}</a>`);
  });

  // 2. KDoc two-part links: [Label][Target]
  processed = processed.replace(/\[([^\]]+)\]\[([^\]]+)\]/g, (_, label, target) => {
    const cleanTarget = target.trim();
    const info = resolveSymbolInfo(cleanTarget);
    if (info && info.url) {
      return pushToken(renderAnchor(label, info));
    }
    return pushToken(`<code class="kdoc-symbol-ref">${escapeHtml(label)}</code>`);
  });

  // 3. KDoc single-part references: [Symbol] or [Symbol?]
  processed = processed.replace(/\[([A-Za-z0-9_.]+\??)\]/g, (_, rawSymbol) => {
    const symbol = rawSymbol.trim();
    return pushToken(renderSymbolTag(symbol));
  });

  // 4. Inline code: `code` — automatically elevates known symbols to interactive links
  processed = processed.replace(/`([^`]+)`/g, (_, code) => {
    const clean = code.trim();
    const info = resolveSymbolInfo(clean);
    if (info && info.url) {
      return pushToken(renderAnchor(clean, info));
    }
    return pushToken(`<code class="kdoc-inline-code">${escapeHtml(code)}</code>`);
  });

  // 5. Bold: **text**
  processed = processed.replace(/\*\*([^*]+)\*\*/g, (_, boldText) => {
    return pushToken(`<strong>${escapeHtml(boldText)}</strong>`);
  });

  // 6. Italic: *text*
  processed = processed.replace(/\*([^*]+)\*/g, (_, italicText) => {
    return pushToken(`<em>${escapeHtml(italicText)}</em>`);
  });

  // 7. Escape remaining plain text
  processed = escapeHtml(processed);

  // 8. Restore tokens
  for (let i = 0; i < tokens.length; i++) {
    processed = processed.replace(`__KDOC_TOKEN_${i}__`, tokens[i]);
  }

  return processed;
}

/**
 * Formats a Kotlin type expression or default value (e.g. `Shape`, `Role.None`, `(ContentDrawScope.() -> Unit)?`)
 * into interactive HTML, linking known symbols while preserving syntax punctuation.
 *
 * @param expression Raw Kotlin type or default value string.
 * @return Enhanced HTML string with interactive symbol links.
 */
export function formatTypeExpression(expression: string | null | undefined): string {
  if (!expression) {
    return '';
  }

  const tokens: string[] = [];
  let processed = expression;

  for (const symbol of SORTED_SYMBOLS) {
    const escaped = symbol.replace(/\./g, '\\.');
    // Match symbol as an independent token (optionally nullable with '?'), skipping already-tokenized segments.
    const regex = new RegExp(`(?<![A-Za-z0-9_.#])${escaped}(\\?)?(?!(?:\\.[A-Za-z0-9_]|[A-Za-z0-9_#]))`, 'g');
    processed = processed.replace(regex, (_, q) => {
      const idx = tokens.length;
      tokens.push(renderSymbolTag(`${symbol}${q || ''}`));
      return `__TYPE_TOKEN_${idx}__`;
    });
  }

  // Qualified members of known symbols (e.g. BasisSurfaceDefaults.shape(...)) resolve by
  // prefix when no exact entry exists, mirroring the extractor's prefix resolution.
  processed = processed.replace(/\b[A-Z][A-Za-z0-9_]*(?:\.[A-Za-z0-9_]+)+\b/g, (token) => {
    if (!resolveSymbolInfo(token)) {
      return token;
    }
    const idx = tokens.length;
    tokens.push(renderSymbolTag(token));
    return `__TYPE_TOKEN_${idx}__`;
  });

  processed = escapeHtml(processed);
  for (let i = 0; i < tokens.length; i++) {
    processed = processed.replace(`__TYPE_TOKEN_${i}__`, tokens[i]);
  }

  return processed;
}
