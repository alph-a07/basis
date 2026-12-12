/**
 * Lists the interaction states an entry participates in, from `overview.states`.
 */
import { KdocText } from './KdocText';
import type { StateEntry } from './VariantsMatrix';

export function StatesList({ states }: { states: StateEntry[] }) {
  return (
    <ul className="flex flex-col gap-1.5">
      {states.map((state) => (
        <li key={state.id} className="text-fd-foreground">
          <span className="font-mono text-[0.9em] font-medium">{state.name}</span>
          {state.description ? (
            <span className="text-fd-muted-foreground">
              {' — '}
              <KdocText text={state.description} />
            </span>
          ) : null}
        </li>
      ))}
    </ul>
  );
}
