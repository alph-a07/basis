/**
 * Renders an entry's variants. When the extracted `overrides.matrix` carries variant × state
 * cells, renders the full matrix grid; otherwise renders the variant catalogue
 * (name + description) from `overview.variants`.
 */
import { KdocText } from './KdocText';

export interface VariantEntry {
  id: string;
  name: string;
  description?: string;
}

export interface StateEntry {
  id: string;
  name: string;
  description?: string;
}

export function VariantsMatrix({
  variants,
  states,
  matrix,
}: {
  variants: VariantEntry[];
  states: StateEntry[];
  matrix?: unknown[];
}) {
  if (matrix && matrix.length > 0) {
    return (
      <div className="overflow-x-auto">
        <table className="w-full border-collapse rounded-lg border border-fd-border text-sm">
          <thead>
            <tr className="text-left text-fd-muted-foreground">
              <th className="px-3 py-2 font-medium">Variant</th>
              {states.map((state) => (
                <th key={state.id} className="px-3 py-2 font-medium">
                  {state.name}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {variants.map((variant) => {
              const row = (matrix as Record<string, unknown>[]).find(
                (cell) => cell.variant === variant.id || cell.variant === variant.name,
              );
              return (
                <tr key={variant.id} className="border-t border-fd-border align-top">
                  <td className="px-3 py-2 font-medium text-fd-foreground">{variant.name}</td>
                  {states.map((state) => {
                    const value = row?.[state.id] ?? row?.[state.name];
                    return (
                      <td key={state.id} className="px-3 py-2 text-fd-muted-foreground">
                        {value === undefined || value === null ? '—' : String(JSON.stringify(value))}
                      </td>
                    );
                  })}
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    );
  }

  return (
    <div className="overflow-x-auto">
      <table className="w-full border-collapse rounded-lg border border-fd-border text-sm">
        <thead>
          <tr className="text-left text-fd-muted-foreground">
            <th className="px-3 py-2 font-medium">Variant</th>
            <th className="px-3 py-2 font-medium">Description</th>
          </tr>
        </thead>
        <tbody>
          {variants.map((variant) => (
            <tr key={variant.id} className="border-t border-fd-border align-top">
              <td className="px-3 py-2 font-mono text-[0.85em] whitespace-nowrap text-fd-foreground">
                {variant.name}
              </td>
              <td className="px-3 py-2 text-fd-muted-foreground">
                {variant.description ? <KdocText text={variant.description} /> : ''}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
