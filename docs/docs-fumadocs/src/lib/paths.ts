/**
 * Resolves a root-relative path for links rendered by shared components.
 *
 * The Fumadocs app is served from the root (no Astro `BASE_URL` prefixing), so this only
 * normalizes: external/hash/contact URLs pass through unchanged, everything else is returned
 * root-relative.
 */
export function resolvePath(path: string | undefined | null): string {
  if (!path) return '';

  if (
    path.startsWith('http://') ||
    path.startsWith('https://') ||
    path.startsWith('//') ||
    path.startsWith('#') ||
    path.startsWith('mailto:') ||
    path.startsWith('tel:') ||
    path.startsWith('javascript:')
  ) {
    return path;
  }

  return path.startsWith('/') ? path : `/${path}`;
}
