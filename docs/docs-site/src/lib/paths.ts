/**
 * Resolves a root-relative path against the application's base URL (e.g., '/basis/' in production).
 *
 * External URLs (http/https), mailto, tel, javascript, hash anchors (#), and empty strings are preserved as-is.
 * If the path is already prefixed with the base URL, it is returned unchanged to prevent double-prefixing.
 *
 * @param path The path to resolve (e.g. '/docs/getting-started/overview' or '/')
 * @returns The resolved path including the base URL prefix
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

  // Astro guarantees import.meta.env.BASE_URL has a trailing slash, e.g. '/basis/' or '/'
  const rawBase =
    (typeof import.meta !== 'undefined' && import.meta.env?.BASE_URL) ||
    (typeof process !== 'undefined' && process.env.BASE_URL) ||
    '/';

  // Normalize base to have no trailing slash unless it's just '/'
  const base = rawBase === '/' ? '' : rawBase.replace(/\/+$/, '');
  const cleanPath = path.startsWith('/') ? path : `/${path}`;

  if (cleanPath === '/') {
    return base ? `${base}/` : '/';
  }

  // Check if path is already prefixed by base
  if (base && (cleanPath === base || cleanPath.startsWith(`${base}/`))) {
    return cleanPath;
  }

  return `${base}${cleanPath}`;
}

/**
 * Normalizes a path by removing the base URL prefix and trailing slashes.
 *
 * Useful for active route matching, comparison, and tests.
 *
 * @param path The path to normalize (e.g. '/basis/docs/components' or '/docs/components/')
 * @returns Normalized root-relative path (e.g. '/docs/components')
 */
export function normalizePath(path: string | undefined | null): string {
  if (!path) return '/';

  const rawBase =
    (typeof import.meta !== 'undefined' && import.meta.env?.BASE_URL) ||
    (typeof process !== 'undefined' && process.env.BASE_URL) ||
    '/basis'; // Default known subpath fallback

  const base = rawBase === '/' ? '' : rawBase.replace(/\/+$/, '');
  let p = path;

  // Strip origin if full URL is passed
  if (p.startsWith('http://') || p.startsWith('https://')) {
    try {
      p = new URL(p).pathname;
    } catch {
      // ignore
    }
  }

  // Strip base prefix
  if (base && (p === base || p.startsWith(`${base}/`))) {
    p = p.slice(base.length);
  } else if (p.startsWith('/basis/') || p === '/basis') {
    p = p.slice(6);
  }

  if (!p.startsWith('/')) {
    p = `/${p}`;
  }

  // Strip trailing slash except for root '/'
  if (p.length > 1 && p.endsWith('/')) {
    p = p.replace(/\/+$/, '');
  }

  return p;
}
