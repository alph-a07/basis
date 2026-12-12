import { DynamicCodeBlock } from 'fumadocs-ui/components/dynamic-codeblock';

import samplesData from '../../../../docs-data/samples.json';

/**
 * Renders a compiled Kotlin sample from `docs/docs-data/samples.json` by id, with Shiki
 * highlighting and a copy button. An unknown id throws during the static build, so a stale
 * sample reference can never silently ship.
 */

interface SampleEntry {
  id: string;
  source: string;
  imports?: string[];
  owningComponent?: string;
}

const samples = samplesData.samples as SampleEntry[];
const byId = new Map(samples.map((sample) => [sample.id, sample]));

/**
 * Keeps only imports the sample source actually references (plus wildcards), so the rendered
 * snippet is not buried under the source file's full import block. Copying still yields a
 * self-contained snippet.
 */
function referencedImports(imports: string[], source: string): string[] {
  return imports.filter((line) => {
    const match = /^\s*import\s+([\w.]+)(?:\s+as\s+\w+)?\s*$/.exec(line);
    if (!match) {
      return true;
    }
    const path = match[1];
    if (path.endsWith('.*')) {
      return true;
    }
    const simpleName = path.split('.').pop() ?? path;
    return source.includes(simpleName);
  });
}

export function Sample({ id }: { id: string }) {
  const sample = byId.get(id);
  if (!sample) {
    throw new Error(
      `Unknown sample id "${id}" in <Sample>. Known sample ids: ${samples.map((s) => s.id).join(', ')}`,
    );
  }

  const imports = referencedImports(sample.imports ?? [], sample.source);
  const code = [...imports, ...(imports.length ? ['', sample.source] : [sample.source])].join('\n');

  return (
    <figure className="my-4">
      <DynamicCodeBlock lang="kotlin" code={code} codeblock={{ title: sample.id }} />
      {sample.owningComponent ? (
        <figcaption className="mt-1 text-xs text-fd-muted-foreground">
          Owning component: {sample.owningComponent}
        </figcaption>
      ) : null}
    </figure>
  );
}
