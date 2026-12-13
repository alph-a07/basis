import { llms } from 'fumadocs-core/source/llms';

import { source } from './source';

/**
 * Agent-facing markdown surfaces generated from the same source as the site:
 * `/llms.txt` (index), `/llms-full.txt` (every page), and per-page `.md` files.
 * Page bodies come from the processed-markdown export (`getText('processed')`).
 */
export const llmsInstance = llms(source, {
  renderPage: async (page) => page.data.getText('processed'),
});
