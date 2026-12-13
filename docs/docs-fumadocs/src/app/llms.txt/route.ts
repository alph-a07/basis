import { llmsInstance } from '@/lib/llms';

export const dynamic = 'force-static';

export async function GET() {
  const content = await llmsInstance.index();
  return new Response(content, {
    headers: { 'Content-Type': 'text/plain; charset=utf-8' },
  });
}
