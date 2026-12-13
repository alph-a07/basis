import { createFromSource } from 'fumadocs-core/search/server';

import { source } from './source';

/**
 * Static search index over every docs page. The exported database is served by
 * `app/api/search/route.ts` (`staticGET`) and consumed client-side by the search dialog,
 * which keeps search working under `output: 'export'` with no server at runtime.
 */
export const searchAPI = createFromSource(source);
