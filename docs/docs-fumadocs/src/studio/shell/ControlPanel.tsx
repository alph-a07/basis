import React, { useState, useMemo } from 'react';
import type { BasisIntentState } from '../state/serialize';
import { Color } from '../controls/Color';
import { ColorList } from '../controls/ColorList';
import { Choice } from '../controls/Choice';
import { MultiChoice } from '../controls/MultiChoice';
import { Toggle } from '../controls/Toggle';
import { Typography } from '../controls/Typography';
import { PathMap } from '../controls/PathMap';
import type { ControlDefinition } from '../controls/registry';
import { RAIL_CATEGORIES, DESIGN_FEEL_ORDER, type RailCategory } from '../config/studio-ui';
import type { ThemeViolation } from '../state/resolveClient';

interface ControlPanelProps {
  intent: BasisIntentState;
  registry: Map<string, ControlDefinition>;
  onSet: (pointer: string, value: any, immediate?: boolean) => void;
  onUnset: (pointer: string) => void;
  onResetAll: () => void;
  activeCategory?: RailCategory;
  onSelectCategory?: (cat: RailCategory) => void;
  violations?: ThemeViolation[];
}

export const ControlPanel: React.FC<ControlPanelProps> = ({
  intent,
  registry,
  onSet,
  onUnset,
  onResetAll,
  activeCategory: propActiveCategory,
  onSelectCategory,
  violations = [],
}) => {
  const [internalCategory, setInternalCategory] = useState<RailCategory>('design');

  const activeCategory = propActiveCategory || internalCategory;

  const handleCategoryChange = (cat: RailCategory) => {
    setInternalCategory(cat);
    onSelectCategory?.(cat);
  };

  // Map violations to categories
  const violationCountsByCategory = useMemo(() => {
    const counts: Record<string, number> = {};
    for (const v of violations) {
      const clean = v.path.replace(/^\//, '');
      const seg = clean.split('/')[0];
      if (seg === 'control') {
        const sub = clean.split('/')[1];
        counts[sub] = (counts[sub] || 0) + 1;
      } else {
        counts[seg] = (counts[seg] || 0) + 1;
      }
    }
    return counts;
  }, [violations]);

  // Compute "set" counts per category
  const setCountsByCategory = useMemo(() => {
    const counts: Record<RailCategory, number> = {
      design: 0,
      identity: 0,
      mode: 0,
      fonts: 0,
      constraints: 0,
      tokens: 0,
      components: 0,
    };

    // Design
    if (intent.design) {
      for (const val of Object.values(intent.design)) {
        if (val !== null && val !== undefined) counts.design++;
      }
    }

    // Identity
    if (intent.identity?.brandColor) counts.identity++;
    if (intent.identity?.supportingColors && Object.keys(intent.identity.supportingColors).length) counts.identity++;
    if (intent.identity?.presence) counts.identity++;
    if (intent.identity?.neutralTone) counts.identity++;
    if (intent.identity?.deriveColors === false) counts.identity++;

    // Mode
    if (intent.control?.mode?.targets?.length) counts.mode++;

    // Fonts
    if (intent.identity?.typography) counts.fonts++;
    if (intent.control?.fonts && Object.keys(intent.control.fonts).length) counts.fonts++;

    // Constraints
    if (intent.control?.constraints && Object.keys(intent.control.constraints).length) counts.constraints++;

    // Tokens
    if (intent.control?.tokens?.paths && Object.keys(intent.control.tokens.paths).length) counts.tokens++;

    // Components
    if (intent.control?.components?.rules?.length) counts.components++;

    return counts;
  }, [intent]);

  // Render controls for selected category
  const renderCategoryContent = () => {
    switch (activeCategory) {
      case 'design': {
        return (
          <div className="category-content-pane">
            {DESIGN_FEEL_ORDER.map((name) => {
              const pointer = `/design/${name}`;
              const ctrl = registry.get(pointer);
              if (!ctrl) return null;
              const currentVal = (intent.design as any)?.[name];
              return (
                <Choice
                  key={pointer}
                  label={ctrl.label}
                  summary={ctrl.summary}
                  choices={ctrl.choices || []}
                  value={currentVal || null}
                  onChange={(val) => {
                    if (val === null) onUnset(pointer);
                    else onSet(pointer, val);
                  }}
                />
              );
            })}

          </div>
        );
      }

      case 'identity': {
        const brandColorCtrl = registry.get('/identity/brandColor');
        const supportingColorsCtrl = registry.get('/identity/supportingColors');
        const presenceCtrl = registry.get('/identity/presence');
        const neutralToneCtrl = registry.get('/identity/neutralTone');
        const deriveColorsCtrl = registry.get('/identity/deriveColors');
        const supportingSlots = intent.identity?.supportingColors;
        const supportingList = [
          supportingSlots?.secondary,
          supportingSlots?.tertiary,
          supportingSlots?.quaternary,
        ].filter(Boolean) as any[];

        const hasBrandColor = Boolean(intent.identity?.brandColor?.value);

        return (
          <div className="category-content-pane">
            {brandColorCtrl && (
              <Color
                id="brandColor"
                label={brandColorCtrl.label}
                summary={brandColorCtrl.summary}
                value={intent.identity?.brandColor || null}
                onChange={(val) => {
                  if (val === null) onUnset('/identity/brandColor');
                  else onSet('/identity/brandColor', val);
                }}
              />
            )}

            {supportingColorsCtrl && (
              <ColorList
                label={supportingColorsCtrl.label}
                summary={supportingColorsCtrl.summary}
                value={supportingList}
                maxCount={3}
                onChange={(val) => {
                  if (!val || val.length === 0) onUnset('/identity/supportingColors');
                  else
                    onSet('/identity/supportingColors', {
                      ...(val[0] ? { secondary: val[0] } : {}),
                      ...(val[1] ? { tertiary: val[1] } : {}),
                      ...(val[2] ? { quaternary: val[2] } : {}),
                    });
                }}
              />
            )}

            {neutralToneCtrl && (
              <Choice
                label={neutralToneCtrl.label}
                summary={neutralToneCtrl.summary}
                choices={neutralToneCtrl.choices || []}
                value={intent.identity?.neutralTone || null}
                onChange={(val) => {
                  if (val === null) onUnset('/identity/neutralTone');
                  else onSet('/identity/neutralTone', val);
                }}
              />
            )}

            {presenceCtrl && (
              <div className="control-wrapper-with-explanation">
                <Choice
                  label={presenceCtrl.label}
                  summary={presenceCtrl.summary}
                  choices={presenceCtrl.choices || []}
                  value={intent.identity?.presence || null}
                  disabled={!hasBrandColor}
                  onChange={(val) => {
                    if (val === null) onUnset('/identity/presence');
                    else onSet('/identity/presence', val);
                  }}
                />
                {!hasBrandColor && (
                  <p className="control-disabled-explanation">
                    Brand presence requires a brand color to be set first.
                  </p>
                )}
              </div>
            )}

            {deriveColorsCtrl && (
              <Toggle
                id="derive-colors"
                label={deriveColorsCtrl.label}
                summary={deriveColorsCtrl.summary}
                checked={intent.identity?.deriveColors !== false}
                onChange={(val) => onSet('/identity/deriveColors', val)}
              />
            )}
          </div>
        );
      }

      case 'mode': {
        const modeTargets = intent.control?.mode?.targets || ['Light', 'Dark'];

        return (
          <div className="category-content-pane">
            <MultiChoice
              label="Target Generated Modes"
              summary="Modes generated into CSS and runtime artifacts"
              choices={[
                { id: 'Light', label: 'Light Mode', summary: 'Delivers light theme mode in the resolved pair.' },
                { id: 'Dark', label: 'Dark Mode', summary: 'Delivers dark theme mode in the resolved pair.' },
              ]}
              values={modeTargets}
              onChange={(val) => {
                onSet('/control/mode/targets', val);
              }}
            />
          </div>
        );
      }

      case 'fonts': {
        const typographyCtrl = registry.get('/identity/typography');

        return (
          <div className="category-content-pane">
            {typographyCtrl && (
              <Typography
                label={typographyCtrl.label}
                summary={typographyCtrl.summary}
                value={intent.identity?.typography || null}
                onChange={(val) => {
                  if (!val) onUnset('/identity/typography');
                  else onSet('/identity/typography', val);
                }}
              />
            )}
          </div>
        );
      }

      case 'constraints': {
        const minTouchTarget = intent.control?.constraints?.minTouchTarget;
        const targetValue = typeof minTouchTarget === 'number' ? minTouchTarget : 48;

        return (
          <div className="category-content-pane">
            <div className="studio-control-field">
              <label className="control-label" title="Minimum interactive touch target size in pixels (e.g. 48px)">
                Minimum Touch Target (px)
              </label>
              <input
                type="number"
                className="studio-input"
                min="24"
                max="64"
                step="4"
                value={targetValue}
                onChange={(e) => {
                  const val = Number(e.target.value);
                  onSet('/control/constraints/minTouchTarget', val);
                }}
              />
            </div>
          </div>
        );
      }

      case 'tokens': {
        const paths = intent.control?.tokens?.paths || {};

        return (
          <div className="category-content-pane">
            <PathMap
              label="Token Overrides"
              summary="Direct token path overrides (e.g. color.surface.default -> #123456)"
              paths={paths}
              onChange={(val) => {
                if (!val || Object.keys(val).length === 0) onUnset('/control/tokens/paths');
                else onSet('/control/tokens/paths', val);
              }}
            />
          </div>
        );
      }

      case 'components': {
        const components = intent.control?.components || { rules: [] };

        return (
          <div className="category-content-pane">
            <div className="studio-control-field">
              <label
                className="control-label"
                title="Ordered ComponentOverrides rules (component, optional variant/state, patch)"
              >
                Component Rules
              </label>
              <textarea
                className="studio-input"
                rows={8}
                value={JSON.stringify(components, null, 2)}
                onChange={(e) => {
                  try {
                    const parsed = JSON.parse(e.target.value);
                    if (!parsed?.rules?.length) onUnset('/control/components');
                    else onSet('/control/components', parsed);
                  } catch {
                    // Ignore syntax errors while typing
                  }
                }}
              />
            </div>
          </div>
        );
      }

      default:
        return null;
    }
  };

  return (
    <aside className="studio-left-pane" aria-label="Controls Panel" data-part="left-pane">
      {/* Pane Header Row */}
      <div className="left-pane-header">
        <div className="pane-title-group">
          <h2 className="pane-title">Controls</h2>
          <p className="pane-desc">Edit BasisIntent parameters in real-time</p>
        </div>
        <button
          type="button"
          className="studio-btn btn-secondary btn-sm"
          onClick={onResetAll}
          title="Reset the whole intent (undoable)"
        >
          Reset
        </button>
      </div>

      {/* Category Rail + Content Workspace */}
      <div className="left-pane-body">
        {/* Sub-sidebar Category Rail */}
        <nav className="category-rail" role="tablist" aria-label="Intent Categories">
          {RAIL_CATEGORIES.map((cat) => {
            const isSelected = activeCategory === cat.id;
            const setCount = setCountsByCategory[cat.id] || 0;
            const hasViolation = (violationCountsByCategory[cat.id] || 0) > 0;

            return (
              <button
                key={cat.id}
                type="button"
                role="tab"
                data-category={cat.id}
                aria-selected={isSelected}
                className={`rail-item ${isSelected ? 'is-selected' : ''}`}
                onClick={() => handleCategoryChange(cat.id)}
                title={cat.description}
              >
                <span className="rail-item-label">{cat.label}</span>
                <div className="rail-badges">
                  {setCount > 0 && <span className="rail-set-count">{setCount}</span>}
                  {hasViolation && <span className="rail-violation-dot" title="Violation in this category" />}
                </div>
              </button>
            );
          })}
        </nav>

        {/* Active Category Content Area */}
        <div className="category-content-container" role="tabpanel">
          {renderCategoryContent()}
        </div>
      </div>
    </aside>
  );
};
