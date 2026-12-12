/**
 * Renders the parameter tables for every extracted signature of a component.
 *
 * Data is fed from the generated reference page (see scripts/generate-reference.mjs), which
 * embeds the `signatures` array from `docs/docs-data/components.json` verbatim — this component
 * never hardcodes parameter facts.
 */

export interface ApiParameter {
  name: string;
  type: string;
  defaultValue?: string | null;
  description?: string | null;
  optional?: boolean;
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
          <td className="px-3 py-2 text-fd-muted-foreground">{param.description ?? ''}</td>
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
            <pre className="mb-3 overflow-x-auto rounded-lg border border-fd-border bg-fd-card p-3 font-mono text-[0.8em] text-fd-foreground">
              {signature.declaration}
            </pre>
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
