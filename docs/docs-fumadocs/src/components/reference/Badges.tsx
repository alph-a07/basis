/**
 * Lifecycle badges fed from the `lifecycle` / `since` / `deprecated` fields in
 * `docs/docs-data/*.json`. Rendered only when the data carries the respective value.
 */

const badgeClass = 'inline-flex items-center rounded-full border border-fd-border bg-fd-card px-2 py-0.5 text-xs';

export function SinceBadge({ version }: { version: string }) {
  return <span className={badgeClass}>Since {version}</span>;
}

export function DeprecatedBadge({ reason }: { reason?: string | null }) {
  return (
    <span className={`${badgeClass} text-fd-muted-foreground`}>
      Deprecated{reason ? `: ${reason}` : ''}
    </span>
  );
}
