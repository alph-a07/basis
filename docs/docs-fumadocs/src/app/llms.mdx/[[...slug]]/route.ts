import { llmsInstance } from '@/lib/llms';

export const dynamic = 'force-static';

/**
 * Per-page markdown for agents, served from the llms file map
 * (e.g. `/llms.mdx/docs/components/surface.md`).
 */
export async function GET(
  _request: Request,
  { params }: { params: Promise<{ slug?: string[] }> },
) {
  const { slug } = await params;
  const path = slug?.join('/') ?? '';
  const response = (await llmsInstance.serve(`/${path}`)) ?? (await llmsInstance.serve(path));
  return response ?? new Response('Not found', { status: 404 });
}

export async function generateStaticParams() {
  const files = await llmsInstance.files();
  // Index/full files are served by their dedicated /llms.txt routes; only per-page .md files
  // go through this route (a trailing .txt segment breaks Next's export path normalization).
  return files
    .filter((file) => file.endsWith('.md'))
    .map((file) => ({ slug: file.replace(/^\//, '').split('/') }));
}
