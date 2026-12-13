import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

/**
 * Loads the generated intent document (`docs/docs-data/intent.json`) for Studio consumers
 * and tests. The Astro-era loader pointed at the since-deleted `docs-model/generated/` path.
 */
export function loadIntentDoc(): any {
  const dir = path.dirname(fileURLToPath(import.meta.url));
  const filePath = path.resolve(dir, '../../../docs-data/intent.json');
  if (!fs.existsSync(filePath)) {
    throw new Error(`Generated ${filePath} does not exist. Run './gradlew :docs:docs-extract:generateDocsJson' first.`);
  }
  return JSON.parse(fs.readFileSync(filePath, 'utf-8'));
}
