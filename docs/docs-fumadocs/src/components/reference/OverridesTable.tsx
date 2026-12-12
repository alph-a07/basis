/**
 * Lists the token families an entry consumes through `BasisTheme` (its `overrides.fields`),
 * enriched with the matching patch-vocabulary field type/summary when available. Rendering is
 * delegated to `ApiTable` so parameter-style tables stay visually consistent.
 */
import { ApiTable } from './ApiTable';

export interface OverrideField {
  name: string;
  type?: string;
  summary?: string | null;
}

export function OverridesTable({ fields }: { fields: OverrideField[] }) {
  return (
    <ApiTable
      signatures={[
        {
          parameters: fields.map((field) => ({
            name: field.name,
            type: field.type ?? 'tokenPath',
            defaultValue: null,
            description: field.summary ?? null,
          })),
        },
      ]}
    />
  );
}
