/**
 * registry.ts - Coverage registry mapping every leaf of BasisIntent to its control specification.
 *
 * Enforces:
 * 1. Derived from generated intent.json (KDoc-derived). No invented vocabulary.
 * 2. Every leaf has a control definition, title, summary, precondition, and mutations for testing.
 * 3. Walks intent.json to guarantee 100% leaf coverage.
 */

import type { BasisIntentState } from '../state/serialize';

export type ControlKind =
  | 'color'
  | 'color-list'
  | 'choice'
  | 'multi-choice'
  | 'toggle'
  | 'knob'
  | 'typography'
  | 'mode'
  | 'fonts'
  | 'constraints'
  | 'path-map'
  | 'components'
  | 'raw-json';

export interface ControlChoice {
  id: string;
  label: string;
  summary: string;
}

export interface ControlMutation {
  label: string;
  value: any;
}

export interface ControlDefinition {
  id: string;
  path: string; // JSON-pointer path, e.g. /identity/brandColor
  group: 'identity' | 'design' | 'control';
  label: string;
  summary: string;
  controlKind: ControlKind;
  choices?: ControlChoice[];
  negativeLabel?: string;
  positiveLabel?: string;
  min?: number;
  max?: number;
  step?: number;
  preconditions?: BasisIntentState;
  mutations: ControlMutation[];
  intentionallyInert?: string;
}

/**
 * Builds the canonical control registry derived from intent.json.
 */
export function buildControlRegistry(intentDoc: any = {}): Map<string, ControlDefinition> {
  const registry = new Map<string, ControlDefinition>();

  // 1. Identity Fields
  const identityFields = intentDoc.identity?.fields || [];
  for (const field of identityFields) {
    const pointer = `/identity/${field.id}`;
    if (field.id === 'brandColor') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'identity',
        label: field.label,
        summary: field.summary,
        controlKind: 'color',
        mutations: [
          {
            label: 'Sapphire Blue',
            value: {
              type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
              value: '#0F52BA',
            },
          },
          {
            label: 'Crimson Rose',
            value: {
              type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
              value: '#E0245E',
            },
          },
        ],
      });
    } else if (field.id === 'supportingColors') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'identity',
        label: field.label,
        summary: field.summary,
        controlKind: 'color-list',
        preconditions: {
          identity: {
            brandColor: {
              type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
              value: '#0F52BA',
            },
          },
        },
        mutations: [
          {
            label: 'Single Amber',
            value: {
              secondary: {
                type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
                value: '#F57C00',
              },
            },
          },
          {
            label: 'Duo Emerald & Violet',
            value: {
              secondary: {
                type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
                value: '#388E3C',
              },
              tertiary: {
                type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
                value: '#7B1FA2',
              },
            },
          },
        ],
      });
    } else if (field.id === 'presence') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'identity',
        label: field.label,
        summary: field.summary,
        controlKind: 'choice',
        choices: intentDoc.identity?.presence || [],
        preconditions: {
          identity: {
            brandColor: {
              type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
              value: '#0F52BA',
            },
          },
        },
        mutations: [
          { label: 'Subtle', value: 'Subtle' },
          { label: 'Dominant', value: 'Dominant' },
        ],
      });
    } else if (field.id === 'typography') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'identity',
        label: field.label,
        summary: field.summary,
        controlKind: 'typography',
        mutations: [
          {
            label: 'Structure Merriweather',
            value: {
              structure: {
                type: 'io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef.Catalog',
                id: 'merriweather',
              },
            },
          },
          {
            label: 'Structure Space Grotesk',
            value: {
              structure: {
                type: 'io.github.alph_a07.basis.theme.tokens.typography.FontFamilyRef.Catalog',
                id: 'space-grotesk',
              },
            },
          },
        ],
      });
    } else if (field.id === 'neutralTone') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'identity',
        label: field.label,
        summary: field.summary,
        controlKind: 'choice',
        choices: intentDoc.identity?.neutralTone || [],
        intentionallyInert:
          'neutralTone is carried on IdentityIntent and round-trips through serialization, but neutral synthesis wiring lands with the Stage 2B color-model calibration; against the default intent it changes no resolved tokens yet.',
        mutations: [
          { label: 'Cool', value: 'Cool' },
          { label: 'Warm', value: 'Warm' },
        ],
      });
    } else if (field.id === 'deriveColors') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'identity',
        label: field.label,
        summary: field.summary,
        controlKind: 'toggle',
        mutations: [
          { label: 'Derived (true)', value: true },
          { label: 'Achromatic (false)', value: false },
        ],
      });
    }
  }

  // 2. Design feels
  const designChoices: Record<string, any[]> = {
    density: intentDoc.design?.density || [],
    radius: intentDoc.design?.radius || [],
    typography: intentDoc.design?.typography || [],
    motion: intentDoc.design?.motion || [],
    tactile: intentDoc.design?.tactile || [],
    language: intentDoc.design?.language || [],
  };
  const designMutations: Record<string, ControlMutation[]> = {
    density: [
      { label: 'Compact', value: 'Compact' },
      { label: 'Spacious', value: 'Spacious' },
    ],
    radius: [
      { label: 'Sharp', value: 'Sharp' },
      { label: 'Rounded', value: 'Rounded' },
    ],
    typography: [
      { label: 'Restrained', value: 'Restrained' },
      { label: 'Editorial', value: 'Editorial' },
    ],
    motion: [
      { label: 'Calm', value: 'Calm' },
      { label: 'Spring', value: 'Spring' },
    ],
    tactile: [
      { label: 'Subtle', value: 'Subtle' },
      { label: 'Plush', value: 'Plush' },
    ],
    language: [
      {
        label: 'Tonal',
        value: { type: 'io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage.Tonal' },
      },
      {
        label: 'Flat',
        value: { type: 'io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage.Flat' },
      },
      {
        label: 'Neo',
        value: { type: 'io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage.Neo' },
      },
      {
        label: 'Glass',
        value: {
          type: 'io.github.alph_a07.basis.theme.tokens.scalars.DesignLanguage.Glass',
          alpha: 0.4,
          blurRadius: 12.0,
          fallbackSurface: { l: 0.98, c: 0.01, h: 255.0, a: 1.0 },
        },
      },
    ],
  };
  const designFields = intentDoc.design?.fields || [];
  for (const field of designFields) {
    const pointer = `/design/${field.id}`;
    registry.set(pointer, {
      id: field.id,
      path: pointer,
      group: 'design',
      label: field.label,
      summary: field.summary,
      controlKind: 'choice',
      choices: designChoices[field.id] || [],
      mutations: designMutations[field.id] || [],
      ...(field.id === 'language'
        ? {
            intentionallyInert:
              'Design language changes Android surface rendering (skew geometry, glass compositing, hard shadows); resolved tokens and the web preview are unchanged by language alone.',
          }
        : {}),
    });
  }

  // 5. Control Subtree
  const controlFields = intentDoc.control?.fields || [];
  for (const field of controlFields) {
    const pointer = `/control/${field.id}`;
    if (field.id === 'mode') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'control',
        label: field.label,
        summary: field.summary,
        controlKind: 'mode',
        mutations: [
          {
            label: 'Light Target Only',
            value: { targets: ['Light'] },
          },
          {
            label: 'Dark Target Only',
            value: { targets: ['Dark'] },
          },
        ],
      });
    } else if (field.id === 'fonts') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'control',
        label: field.label,
        summary: field.summary,
        controlKind: 'fonts',
        mutations: [
          {
            label: 'Content Level 1 Weight Floor 600',
            value: {
              weightClamps: {
                ContentLevel1: { min: 600 },
              },
            },
          },
          {
            label: 'Content Level 1 Weight Cap 300',
            value: {
              weightClamps: {
                ContentLevel1: { max: 300 },
              },
            },
          },
        ],
      });
    } else if (field.id === 'constraints') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'control',
        label: field.label,
        summary: field.summary,
        controlKind: 'constraints',
        intentionallyInert:
          'Constraint floors are enforced at Compose runtime (touch hit bounds) and only bite on inputs that violate them; against the default intent these mutations change no resolved tokens and produce no report delta.',
        mutations: [
          {
            label: 'Min Touch Target 56dp',
            value: {
              minTouchTarget: { minSize: 56.0 },
            },
          },
          {
            label: 'Min Touch Target 64dp',
            value: {
              minTouchTarget: { minSize: 64.0 },
            },
          },
        ],
      });
    } else if (field.id === 'tokens') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'control',
        label: field.label,
        summary: field.summary,
        controlKind: 'path-map',
        mutations: [
          {
            label: 'Spacing Level 4 to 36dp',
            value: {
              paths: {
                'spacing.level4': {
                  type: 'io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue.Dp',
                  value: 36.0,
                },
              },
            },
          },
          {
            label: 'Spacing Level 4 to 48dp',
            value: {
              paths: {
                'spacing.level4': {
                  type: 'io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue.Dp',
                  value: 48.0,
                },
              },
            },
          },
        ],
      });
    } else if (field.id === 'components') {
      registry.set(pointer, {
        id: field.id,
        path: pointer,
        group: 'control',
        label: field.label,
        summary: field.summary,
        controlKind: 'components',
        intentionallyInert:
          'Component rules resolve into the component table, which docs-runtime does not yet emit as CSS variables, so token previews cannot show their effect yet. Rules are accepted and round-trip cleanly.',
        mutations: [
          {
            label: 'Surface radius Level2 everywhere',
            value: {
              rules: [
                {
                  component: 'Surface',
                  patch: { radius: 'Level2' },
                },
              ],
            },
          },
          {
            label: 'Elevated surfaces wider padding',
            value: {
              rules: [
                {
                  component: 'Surface',
                  variant: { name: 'elevated' },
                  patch: { padding: 'Level2' },
                },
              ],
            },
          },
          {
            label: 'Pressed surface tint',
            value: {
              rules: [
                {
                  component: 'Surface',
                  state: 'Pressed',
                  patch: { surface: 'SurfaceElevated' },
                },
              ],
            },
          },
        ],
      });
    }
  }

  return registry;
}
