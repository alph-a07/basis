/**
 * Renders a single generated fact — a token's default value from `docs/docs-data/tokens.json` —
 * so narrative pages never hand-type token values. An unknown path (or field) throws during the
 * static build.
 *
 * Usage: `<Fact path="color.surface.default" />`, `<Fact path="color.surface.default" mode="dark" />`,
 * or `<Fact path="color.surface.default" field="l" />` for one component of a structured value.
 */
import tokensData from '../../../../docs-data/tokens.json';

interface TokenEntry {
  path: string;
  defaultLight?: unknown;
  defaultDark?: unknown;
}

const byPath = new Map<string, TokenEntry>(
  (tokensData.tokens as TokenEntry[]).map((token) => [token.path, token]),
);

function formatValue(value: unknown): string {
  if (value === null || value === undefined) {
    return '—';
  }
  if (typeof value === 'object') {
    const record = value as Record<string, unknown>;
    if ('l' in record && 'c' in record && 'h' in record) {
      return `oklch(${String(record.l)} ${String(record.c)} ${String(record.h)})`;
    }
    return JSON.stringify(value);
  }
  return String(value);
}

export function Fact({
  path,
  mode = 'light',
  field,
}: {
  path: string;
  mode?: 'light' | 'dark';
  field?: string;
}) {
  const token = byPath.get(path);
  if (!token) {
    throw new Error(
      `Unknown token path "${path}" in <Fact>. Known paths include: ${[...byPath.keys()].slice(0, 8).join(', ')}, …`,
    );
  }

  const raw = mode === 'dark' ? token.defaultDark : token.defaultLight;
  const value =
    field !== undefined && raw !== null && typeof raw === 'object'
      ? (raw as Record<string, unknown>)[field]
      : raw;
  if (field !== undefined && value === undefined) {
    throw new Error(`Token "${path}" has no field "${field}" for <Fact>.`);
  }

  return <>{formatValue(value)}</>;
}
