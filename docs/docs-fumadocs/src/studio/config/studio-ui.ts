/**
 * studio-ui.ts - Hand-written UI hints and starter intents for Basis Studio.
 *
 * Rules:
 * - Hand-written files are strictly limited to UI hints (control order, feel icons, starter
 *   intents, notVisual allowlist). Everything about the intent vocabulary is generated.
 */

export interface StarterIntent {
  id: string;
  name: string;
  description: string;
  intent: Record<string, any>;
}

export type RailCategory =
  | 'design'
  | 'identity'
  | 'mode'
  | 'fonts'
  | 'constraints'
  | 'tokens'
  | 'components';

export interface RailCategoryMeta {
  id: RailCategory;
  label: string;
  icon: string;
  description: string;
}

export const RAIL_CATEGORIES: RailCategoryMeta[] = [
  {
    id: 'identity',
    label: 'Identity',
    icon: 'palette',
    description: 'Brand colors, presence level, and brand typography.',
  },
  {
    id: 'design',
    label: 'Design',
    icon: 'sparkles',
    description: 'Discrete design feels: density, radius, typography, motion, tactile.',
  },
  {
    id: 'mode',
    label: 'Mode',
    icon: 'sun-moon',
    description: 'Preferred color mode and target generation controls.',
  },
  {
    id: 'fonts',
    label: 'Fonts',
    icon: 'type',
    description: 'Brand typography candidates and deep per-role font locks.',
  },
  {
    id: 'constraints',
    label: 'Constraints',
    icon: 'shield-check',
    description: 'Non-negotiable accessibility and sizing floors.',
  },
  {
    id: 'tokens',
    label: 'Tokens',
    icon: 'sliders',
    description: 'Direct token path override values.',
  },
  {
    id: 'components',
    label: 'Components',
    icon: 'component',
    description: 'Component style patches across variants and states.',
  },
];

export const DESIGN_FEEL_ORDER = ['density', 'radius', 'typography', 'motion', 'tactile', 'language'] as const;

export const FEEL_ICONS: Record<string, string> = {
  density: 'align-justify',
  radius: 'square',
  typography: 'type',
  motion: 'zap',
  tactile: 'pointer',
  language: 'sparkles',
};

export const NOT_VISUAL_ALLOWLIST: Record<string, string> = {
  // Modal scrim is consumed by Android component surfaces; the web scene has no modal layer yet.
  '--b-color-scrim':
    'Modal scrim overlay for Android component surfaces; the Studio scene renders no modal backdrop.',
};

export const STARTER_INTENTS: StarterIntent[] = [
  {
    id: 'empty',
    name: 'Default Neutral',
    description: 'Minimal unconfigured intent; resolves strictly to default system tokens.',
    intent: {},
  },
  {
    id: 'fintech',
    name: 'Fintech Analytics',
    description: 'Information-first banking experience with compact density and high-contrast tables.',
    intent: {
      identity: {
        brandColor: {
          type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
          value: '#0F52BA',
        },
        presence: 'Strong',
        deriveColors: true,
      },
      design: {
        density: 'Compact',
        typography: 'Restrained',
      },
    },
  },
  {
    id: 'healthcare',
    name: 'Calm Healthcare',
    description: 'Wellness and clinical portal with warm hues, softened corners, and restrained motion.',
    intent: {
      identity: {
        brandColor: {
          type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
          value: '#008080',
        },
        presence: 'Balanced',
        neutralTone: 'Warm',
        deriveColors: true,
      },
      design: {
        radius: 'Rounded',
        motion: 'Calm',
        tactile: 'Subtle',
      },
    },
  },
  {
    id: 'creator',
    name: 'Bold Social Creator',
    description: 'Vivid community feed with saturated accents, snappy transitions, and playful elements.',
    intent: {
      identity: {
        brandColor: {
          type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
          value: '#E0245E',
        },
        presence: 'Dominant',
        deriveColors: true,
      },
      design: {
        radius: 'Rounded',
        motion: 'Spring',
        tactile: 'Plush',
      },
    },
  },
  {
    id: 'commerce',
    name: 'Modern Commerce',
    description: 'Focused retail checkout with clear prominence tiers and accessible touch targets.',
    intent: {
      identity: {
        brandColor: {
          type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
          value: '#6C5CE7',
        },
        presence: 'Strong',
        deriveColors: true,
      },
      design: {
        radius: 'Rounded',
        typography: 'Editorial',
      },
      control: {
        mode: {
          targets: ['Light', 'Dark'],
        },
      },
    },
  },
];
