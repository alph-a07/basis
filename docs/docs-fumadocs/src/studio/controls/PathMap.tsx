import React, { useState } from 'react';

import tokensData from '../../../../docs-data/tokens.json';

interface PathMapProps {
  label: string;
  summary: string;
  paths?: Record<string, any>;
  onChange: (paths: Record<string, any>) => void;
  disabled?: boolean;
}

const OVERRIDES_PACKAGE = 'io.github.alph_a07.basis.theme.intent.controls.overrides';

/**
 * Every generated token path, grouped for the suggestion list. Suggestions and value
 * typing are driven by `docs/docs-data/tokens.json` — never a hand-kept subset.
 */
const TOKEN_PATHS: string[] = tokensData.tokens.map((token) => token.path);
const VALUE_TYPE_BY_PATH = new Map<string, string>(tokensData.tokens.map((token) => [token.path, token.valueType]));

/** Converts an sRGB hex color to OKLCH components (the runtime gamut-maps on resolution). */
function hexToOklch(hex: string): { l: number; c: number; h: number } | null {
  const match = /^#?([0-9a-f]{6})$/i.exec(hex.trim());
  if (!match) {
    return null;
  }
  const int = parseInt(match[1], 16);
  const linearize = (channel: number) => {
    const c = channel / 255;
    return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
  };
  const r = linearize((int >> 16) & 255);
  const g = linearize((int >> 8) & 255);
  const b = linearize(int & 255);

  const lmsL = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
  const lmsM = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
  const lmsS = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);

  const L = 0.2104542553 * lmsL + 0.793617785 * lmsM - 0.0040720468 * lmsS;
  const A = 1.9779984951 * lmsL - 2.428592205 * lmsM + 0.4505937099 * lmsS;
  const B = 0.0259040371 * lmsL + 0.7827717662 * lmsM - 0.808675766 * lmsS;
  const round4 = (n: number) => Math.round(n * 10000) / 10000;

  return {
    l: round4(L),
    c: round4(Math.hypot(A, B)),
    h: round4(((Math.atan2(B, A) * 180) / Math.PI + 360) % 360),
  };
}

type ValueKind = 'dp' | 'color' | 'json';

function valueKindForPath(path: string): { kind: ValueKind; overrideType: string; placeholder: string } {
  const family = path.split('.')[0];
  const valueType = VALUE_TYPE_BY_PATH.get(path);
  switch (family) {
    case 'color':
      return valueType === 'Gradient'
        ? {
            kind: 'json',
            overrideType: `${OVERRIDES_PACKAGE}.OverrideValue.Gradient`,
            placeholder: '{"stops":[...],"direction":"Vertical"}',
          }
        : {
            kind: 'color',
            overrideType: `${OVERRIDES_PACKAGE}.OverrideValue.Color`,
            placeholder: '#0284C7',
          };
    case 'motion':
      return {
        kind: 'json',
        overrideType: `${OVERRIDES_PACKAGE}.OverrideValue.Motion`,
        placeholder: '{"duration":120,"easing":"Standard"}',
      };
    case 'typography':
      return {
        kind: 'json',
        overrideType: `${OVERRIDES_PACKAGE}.OverrideValue.TypographyPatch`,
        placeholder: '{"size":16}',
      };
    case 'depth':
      return {
        kind: 'json',
        overrideType: `${OVERRIDES_PACKAGE}.OverrideValue.Depth`,
        placeholder: '{"elevation":4}',
      };
    default:
      return {
        kind: 'dp',
        overrideType: `${OVERRIDES_PACKAGE}.OverrideValue.Dp`,
        placeholder: 'dp (e.g. 24)',
      };
  }
}

function buildOverrideValue(path: string, raw: string): Record<string, any> | null {
  const { kind, overrideType } = valueKindForPath(path);
  if (kind === 'dp') {
    const num = parseFloat(raw);
    return { type: overrideType, value: Number.isNaN(num) ? 16 : num };
  }
  if (kind === 'color') {
    const oklch = hexToOklch(raw);
    if (!oklch) {
      return null;
    }
    return {
      type: overrideType,
      value: { type: `${OVERRIDES_PACKAGE}.OverrideMode.Both`, value: oklch },
    };
  }
  try {
    const parsed = JSON.parse(raw);
    const isGradient = overrideType.endsWith('OverrideValue.Gradient');
    return {
      type: overrideType,
      value: isGradient ? { type: `${OVERRIDES_PACKAGE}.OverrideMode.Both`, value: parsed } : parsed,
    };
  } catch {
    return null;
  }
}

function formatOverrideValue(value: any): string {
  if (value?.value !== undefined) {
    const inner = value.value;
    if (inner && typeof inner === 'object' && 'value' in inner && inner.value && typeof inner.value === 'object') {
      const oklch = inner.value;
      if ('l' in oklch && 'c' in oklch && 'h' in oklch) {
        return `oklch(${oklch.l} ${oklch.c} ${oklch.h})`;
      }
    }
    return typeof inner === 'object' ? JSON.stringify(inner) : String(inner);
  }
  return JSON.stringify(value);
}

export const PathMap: React.FC<PathMapProps> = ({
  label,
  summary,
  paths = {},
  onChange,
  disabled = false,
}) => {
  const currentEntries = Object.entries(paths || {});
  const [newPath, setNewPath] = useState('');
  const [newValue, setNewValue] = useState('');

  const addOverride = () => {
    if (!newPath) return;
    const valueObj = buildOverrideValue(newPath, newValue);
    if (!valueObj) return;

    const next = { ...paths, [newPath]: valueObj };
    onChange(next);
    setNewPath('');
    setNewValue('');
  };

  const removeOverride = (key: string) => {
    const next = { ...paths };
    delete next[key];
    onChange(next);
  };

  const valuePlaceholder = newPath ? valueKindForPath(newPath).placeholder : 'dp (e.g. 24)';

  return (
    <div className={`studio-control-field path-map-control ${disabled ? 'is-disabled' : ''}`}>
      <div className="control-header">
        <label className="control-label" title={summary}>
          {label} ({currentEntries.length})
        </label>
        {currentEntries.length > 0 && (
          <button
            type="button"
            className="control-reset-btn"
            onClick={() => onChange({})}
            aria-label="Clear all token overrides"
            disabled={disabled}
          >
            Clear
          </button>
        )}
      </div>

      <div className="path-map-rows">
        {currentEntries.map(([k, val]) => {
          return (
            <div key={k} className="path-map-row">
              <span className="path-key-tag" title={k}>
                {k}
              </span>
              <span className="path-value-tag">{formatOverrideValue(val)}</span>
              <button
                type="button"
                className="path-delete-btn"
                onClick={() => removeOverride(k)}
                aria-label={`Remove override for ${k}`}
                disabled={disabled}
              >
                &times;
              </button>
            </div>
          );
        })}

        <div className="path-map-add-box">
          <input
            type="text"
            list="token-path-suggestions"
            placeholder="e.g. spacing.level4"
            className="path-input-key"
            value={newPath}
            disabled={disabled}
            onChange={(e) => setNewPath(e.target.value)}
          />
          <datalist id="token-path-suggestions">
            {TOKEN_PATHS.map((s) => (
              <option key={s} value={s} />
            ))}
          </datalist>

          <input
            type="text"
            placeholder={valuePlaceholder}
            className="path-input-val"
            value={newValue}
            disabled={disabled}
            onChange={(e) => setNewValue(e.target.value)}
          />

          <button
            type="button"
            className="path-add-btn"
            disabled={disabled || !newPath}
            onClick={addOverride}
          >
            Add
          </button>
        </div>
      </div>
    </div>
  );
};
