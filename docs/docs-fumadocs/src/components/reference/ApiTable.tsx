/**
 * Renders the parameter tables for every extracted signature of a component.
 *
 * Data is fed from the generated reference page (see scripts/generate-reference.mjs), which
 * embeds the `signatures` array from `docs/docs-data/components.json` verbatim — this component
 * never hardcodes parameter facts.
 */
import { DynamicCodeBlock } from 'fumadocs-ui/components/dynamic-codeblock';

import { DeprecatedBadge, SinceBadge } from './Badges';
import { KdocText } from './KdocText';

export interface ApiParameter {
  name: string;
  type: string;
  defaultValue?: string | null;
  description?: string | null;
  optional?: boolean;
  since?: string | null;
  deprecated?: string | null;
}

export interface ApiSignature {
  name?: string;
  declaration?: string;
  parameters: ApiParameter[];
}

function ParameterRows({ parameters }: { parameters: ApiParameter[] }) {
  return (
    <>
      {parameters.map((param) => (
        <tr key={param.name} className="border-t border-fd-border align-top">
          <td className="px-3 py-2 font-mono text-[0.85em] whitespace-nowrap text-fd-foreground">
            {param.name}
          </td>
          <td className="px-3 py-2 font-mono text-[0.85em] whitespace-nowrap text-fd-muted-foreground">
            {param.type}
          </td>
          <td className="px-3 py-2 font-mono text-[0.85em] whitespace-nowrap text-fd-muted-foreground">
            {param.defaultValue ?? '—'}
          </td>
          <td className="px-3 py-2 text-fd-muted-foreground">
            {param.description ? <KdocText text={param.description} /> : ''}
            {param.since ? (
              <span className="ml-2 align-middle">
                <SinceBadge version={param.since} />
              </span>
            ) : null}
            {param.deprecated ? (
              <span className="ml-2 align-middle">
                <DeprecatedBadge reason={typeof param.deprecated === 'string' && param.deprecated !== 'true' ? param.deprecated : null} />
              </span>
            ) : null}
          </td>
        </tr>
      ))}
    </>
  );
}

export function ApiTable({ signatures }: { signatures: ApiSignature[] }) {
  return (
    <div className="flex flex-col gap-8">
      {signatures.map((signature, index) => (
        <div key={index} className="overflow-x-auto">
          {signature.declaration ? (
            <div className="mb-3">
              <DynamicCodeBlock
                lang="kotlin"
                code={signature.declaration}
                codeblock={{ title: signature.name ?? 'Declaration' }}
              />
            </div>
          ) : null}
          <table className="w-full border-collapse rounded-lg border border-fd-border text-sm">
            <thead>
              <tr className="text-left text-fd-muted-foreground">
                <th className="px-3 py-2 font-medium">Parameter</th>
                <th className="px-3 py-2 font-medium">Type</th>
                <th className="px-3 py-2 font-medium">Default</th>
                <th className="px-3 py-2 font-medium">Description</th>
              </tr>
            </thead>
            <tbody>
              <ParameterRows parameters={signature.parameters} />
            </tbody>
          </table>
        </div>
      ))}
    </div>
  );
}
