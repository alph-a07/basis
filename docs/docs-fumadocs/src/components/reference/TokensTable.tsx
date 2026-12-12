/**
 * Renders the token catalogue from `docs/docs-data/tokens.json` (path, family, value type, and
 * light/dark defaults), fed verbatim by the reference generator. Structured defaults
 * (colors, type roles, motion specs) are shown as compact JSON.
 */

import { DeprecatedBadge, SinceBadge } from './Badges';

export interface TokenEntry {
  path: string;
  family?: string;
  valueType?: string;
  defaultLight?: unknown;
  defaultDark?: unknown;
  since?: string;
  deprecated?: string;
}

function formatValue(value: unknown): string {
  if (value === null || value === undefined) {
    return '—';
  }
  if (typeof value === 'string' || typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }
  return JSON.stringify(value);
}

export function TokensTable({ tokens }: { tokens: TokenEntry[] }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full border-collapse rounded-lg border border-fd-border text-sm">
        <thead>
          <tr className="text-left text-fd-muted-foreground">
            <th className="px-3 py-2 font-medium">Path</th>
            <th className="px-3 py-2 font-medium">Family</th>
            <th className="px-3 py-2 font-medium">Type</th>
            <th className="px-3 py-2 font-medium">Default (Light)</th>
            <th className="px-3 py-2 font-medium">Default (Dark)</th>
          </tr>
        </thead>
        <tbody>
          {tokens.map((token) => (
            <tr key={token.path} className="border-t border-fd-border align-top">
              <td className="px-3 py-2 font-mono text-[0.85em] whitespace-nowrap text-fd-foreground">
                {token.path}
                {token.since ? (
                  <span className="ml-2 align-middle">
                    <SinceBadge version={token.since} />
                  </span>
                ) : null}
                {token.deprecated ? (
                  <span className="ml-2 align-middle">
                    <DeprecatedBadge reason={token.deprecated} />
                  </span>
                ) : null}
              </td>
              <td className="px-3 py-2 font-mono text-[0.85em] whitespace-nowrap text-fd-muted-foreground">
                {token.family ?? '—'}
              </td>
              <td className="px-3 py-2 font-mono text-[0.85em] whitespace-nowrap text-fd-muted-foreground">
                {token.valueType ?? '—'}
              </td>
              <td className="px-3 py-2 font-mono text-[0.85em] text-fd-muted-foreground">
                {formatValue(token.defaultLight)}
              </td>
              <td className="px-3 py-2 font-mono text-[0.85em] text-fd-muted-foreground">
                {formatValue(token.defaultDark)}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
