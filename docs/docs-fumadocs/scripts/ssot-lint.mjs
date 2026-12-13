/**
 * Remark plugin enforcing the docs single-source-of-truth rule: every `Basis*` identifier,
 * dotted token path, and `ComponentId.<Entry>` mentioned in MDX text/code must exist in the
 * generated `docs/docs-data/*.json` allowlists. Unknown or stale names fail the build.
 *
 * Scope (deliberately identifier-shaped to avoid prose false positives):
 * - `Basis[A-Z]...` dotted identifiers anywhere in text/inline-code/code nodes;
 * - dotted token paths (`color.…`, `spacing.…`, `radius.…`, `depth.…`, `size.…`, `motion.…`,
 *   `typography.…`, `borderWidth.…`) anywhere;
 * - `ComponentId.<Entry>` anywhere (entry matched case-insensitively against component ids);
 * - inline-code tokens containing a dot or starting uppercase must resolve against the combined
 *   symbol/token/component/modifier/knob allowlists.
 *
 * Resolution mirrors `format-kdoc.ts`: an exact symbol match wins, otherwise the longest
 * registered prefix of the candidate resolves it (e.g. `BasisTheme.colors.surface.default`
 * resolves via `BasisTheme.colors.surface`).
 */

const BASIS_IDENTIFIER_RE = /\bBasis[A-Z][A-Za-z0-9_]*(?:\.[A-Za-z0-9_]+)*/g;
const TOKEN_PATH_RE =
  /\b(?:color|spacing|radius|depth|size|motion|typography|borderWidth)(?:\.[a-z][a-zA-Z0-9]*)+\b/g;
const COMPONENT_ID_RE = /\bComponentId\.([A-Z][A-Za-z0-9_]*)/g;
const TOKEN_FAMILIES = new Set([
  'color',
  'spacing',
  'radius',
  'depth',
  'size',
  'motion',
  'typography',
  'borderWidth',
]);

function resolvesByPrefix(candidate, symbolSet) {
  let current = candidate;
  while (current) {
    if (symbolSet.has(current)) {
      return true;
    }
    const dot = current.lastIndexOf('.');
    if (dot < 0) {
      return false;
    }
    current = current.slice(0, dot);
  }
  return false;
}

function resolvesTokenPath(candidate, tokenPaths) {
  if (tokenPaths.has(candidate)) {
    return true;
  }
  for (const path of tokenPaths) {
    if (path.startsWith(`${candidate}.`) || candidate.startsWith(`${path}.`)) {
      return true;
    }
  }
  return false;
}

export function findSsotViolations(tree, allowlists) {
  const symbols = new Set(allowlists.symbols ?? []);
  const tokenPaths = new Set(allowlists.tokenPaths ?? []);
  const combined = new Set([
    ...symbols,
    ...tokenPaths,
    ...(allowlists.componentIds ?? []),
    ...(allowlists.modifierIds ?? []),
    ...(allowlists.knobIds ?? []),
  ]);
  const componentIds = new Set((allowlists.componentIds ?? []).map((id) => id.toLowerCase()));

  const violations = [];

  function checkValue(value, nodeType) {
    for (const match of value.matchAll(BASIS_IDENTIFIER_RE)) {
      if (!resolvesByPrefix(match[0], symbols)) {
        violations.push(`unknown Basis symbol "${match[0]}"`);
      }
    }
    for (const match of value.matchAll(TOKEN_PATH_RE)) {
      if (!resolvesTokenPath(match[0], tokenPaths)) {
        violations.push(`unknown token path "${match[0]}"`);
      }
    }
    for (const match of value.matchAll(COMPONENT_ID_RE)) {
      if (!componentIds.has(match[1].toLowerCase())) {
        violations.push(`unknown ComponentId entry "${match[0]}"`);
      }
    }
    if (nodeType === 'inlineCode') {
      const token = value.trim();
      const identifierShaped = /^[A-Za-z][A-Za-z0-9_.]*$/.test(token);
      // Dotted lowercase tokens are only symbol-like when they start with a known token
      // family; file names such as `build.gradle.kts` are not identifiers.
      const dottedTokenPath = token.includes('.') && TOKEN_FAMILIES.has(token.split('.')[0]);
      // Single-character tokens (e.g. OKLCH components `L`, `C`, `H`) are variables, not symbols.
      const looksLikeSymbol = token.length > 1 && (/^[A-Z]/.test(token) || dottedTokenPath);
      if (identifierShaped && looksLikeSymbol) {
        const firstSegment = token.split('.')[0];
        // Single-segment tokens also resolve via a qualified symbol's last segment
        // (e.g. `None` via Role.None), mirroring member-only references in prose.
        const resolvesLastSegment =
          !token.includes('.') && [...combined].some((symbol) => symbol.endsWith(`.${token}`));
        if (
          firstSegment !== 'Modifier' &&
          !resolvesLastSegment &&
          !resolvesByPrefix(token, combined) &&
          !resolvesTokenPath(token, tokenPaths)
        ) {
          violations.push(`unknown symbol "${token}"`);
        }
      }
    }
  }

  function walk(node) {
    if (!node || typeof node !== 'object') {
      return;
    }
    if ((node.type === 'text' || node.type === 'inlineCode' || node.type === 'code') && typeof node.value === 'string') {
      checkValue(node.value, node.type);
    }
    for (const child of node.children ?? []) {
      walk(child);
    }
  }

  walk(tree);
  return [...new Set(violations)].sort();
}

export function createSsotLintPlugin(allowlists) {
  return () => (tree, file) => {
    const violations = findSsotViolations(tree, allowlists);
    if (violations.length > 0) {
      const where = file?.path ? ` in ${file.path}` : '';
      throw new Error(`SSoT lint failed${where}:\n${violations.map((v) => `  - ${v}`).join('\n')}`);
    }
  };
}
