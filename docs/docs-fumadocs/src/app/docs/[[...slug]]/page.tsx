import fs from 'node:fs';
import path from 'node:path';

import { DocsBody, DocsDescription, DocsPage, DocsTitle } from 'fumadocs-ui/page';
import type { TOCItemType } from 'fumadocs-core/toc';
import { notFound } from 'next/navigation';

import { DeprecatedBadge, SinceBadge } from '@/components/reference/Badges';
import { getMDXComponents } from '@/mdx-components';
import { source } from '@/lib/source';

/**
 * Derives the table of contents from the page's MDX source headings. The loader's built-in
 * `toc`/`structuredData` come back empty in this setup, so headings are scanned directly and
 * slugified the way rehype-slug does (github-slugger rules, `-1`/`-2` suffixes on duplicates).
 */
function deriveTocFromSource(pagePath: string): TOCItemType[] {
  const filePath = path.join(process.cwd(), 'content/docs', pagePath);
  if (!fs.existsSync(filePath)) {
    return [];
  }

  const sourceText = fs.readFileSync(filePath, 'utf-8');
  const toc: TOCItemType[] = [];
  const seen = new Map<string, number>();
  let inFence = false;

  for (const line of sourceText.split('\n')) {
    if (/^\s*(```|~~~)/.test(line)) {
      inFence = !inFence;
      continue;
    }
    if (inFence) {
      continue;
    }
    const match = /^(#{2,3})\s+(.+?)\s*#*\s*$/.exec(line);
    if (!match) {
      continue;
    }
    const depth = match[1].length;
    const title = match[2].replace(/\[([^\]]+)\]\([^)]*\)/g, '$1').replace(/[`*_~]/g, '').trim();
    const base = title
      .toLowerCase()
      .replace(/[^\w\s-]/g, '')
      .trim()
      .replace(/\s+/g, '-');
    const count = seen.get(base) ?? 0;
    seen.set(base, count + 1);
    const id = count > 0 ? `${base}-${count}` : base;
    toc.push({ title, url: `#${id}`, depth });
  }

  return toc;
}

export default async function Page(props: {
  params: Promise<{ slug?: string[] }>;
}) {
  const params = await props.params;
  const page = source.getPage(params.slug);
  if (!page) {
    notFound();
  }

  const MDX = page.data.body;
  const loaded = await page.data.load();
  const toc = loaded.toc && loaded.toc.length > 0 ? loaded.toc : deriveTocFromSource(page.path);
  const frontmatter = (
    (loaded._exports as { frontmatter?: { addedIn?: string; deprecated?: string | null } } | undefined)
      ?.frontmatter ??
    (page.data as unknown as { addedIn?: string; deprecated?: string | null })
  );

  return (
    <DocsPage toc={toc}>
      <DocsTitle>{page.data.title}</DocsTitle>
      <DocsDescription>{page.data.description}</DocsDescription>
      {frontmatter?.addedIn || frontmatter?.deprecated ? (
        <div className="-mt-6 mb-6 flex flex-wrap gap-2">
          {frontmatter.addedIn ? <SinceBadge version={frontmatter.addedIn} /> : null}
          {frontmatter.deprecated ? <DeprecatedBadge reason={frontmatter.deprecated} /> : null}
        </div>
      ) : null}
      <DocsBody>
        <MDX components={getMDXComponents()} />
      </DocsBody>
    </DocsPage>
  );
}

export async function generateStaticParams() {
  return source.generateParams();
}
