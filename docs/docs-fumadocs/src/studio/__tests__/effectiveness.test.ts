import assert from 'node:assert';
import { loadIntentDoc } from '../../lib/load-intent.js';
import { buildControlRegistry } from '../controls/registry.js';
import {
  loadDocsRuntime,
  resolveSafe,
} from '../state/resolveClient';
import {
  setByPointer,
} from '../state/intentStore';
import {
  serializeIntent,
  deserializeIntent,
  type BasisIntentState,
} from '../state/serialize';
import { diffTokens } from '../state/tokenDiff';

console.log('Testing Control Effectiveness (Gate 3: provable token changes against real facade, no mocks)...\n');

async function runEffectivenessTests() {
  const runtime = await loadDocsRuntime();
  assert(runtime, 'docs-runtime must be loaded');

  const intentDoc = loadIntentDoc();
  const registry = buildControlRegistry(intentDoc);

  // -------------------------------------------------------------------------
  // 1. Per-control effectiveness from registry
  // -------------------------------------------------------------------------
  console.log('1. Verifying every control provably changes resolved output...');
  let totalControlsTested = 0;
  let inertControlsCount = 0;

  for (const [pointer, ctrl] of registry) {
    const baseIntent: BasisIntentState = JSON.parse(JSON.stringify(ctrl.preconditions ?? {}));
    const { result: baseResult } = await resolveSafe(baseIntent, 'b', runtime);
    assert.strictEqual(baseResult.ok, true, `Base precondition must resolve ok:true for ${pointer}`);

    if (ctrl.intentionallyInert) {
      inertControlsCount++;
      console.log(`   ℹ️ [Inert] ${pointer}: ${ctrl.intentionallyInert}`);
      // Still verify that mutations serialize and resolve cleanly
      for (const mut of ctrl.mutations) {
        const mutatedIntent = setByPointer(baseIntent, pointer, mut.value);
        const { result: mutResult } = await resolveSafe(mutatedIntent, 'b', runtime);
        assert.strictEqual(mutResult.ok, true, `Inert control ${pointer} mutation must resolve ok:true`);

        const rt = deserializeIntent(serializeIntent(mutatedIntent));
        assert.deepStrictEqual(rt, mutatedIntent, `Round trip mismatch for ${pointer}`);
      }
      continue;
    }

    for (const mut of ctrl.mutations) {
      // For toggles, if the mutation value matches base default, toggle base to verify both directions
      let effectiveBase = baseIntent;
      if (ctrl.controlKind === 'toggle' && mut.value === true) {
        effectiveBase = setByPointer(baseIntent, pointer, false);
      }
      const { result: currentBaseResult } = await resolveSafe(effectiveBase, 'b', runtime);
      const mutatedIntent = setByPointer(effectiveBase, pointer, mut.value);
      const { result: mutResult } = await resolveSafe(mutatedIntent, 'b', runtime);
      assert.strictEqual(mutResult.ok, true, `Mutation '${mut.label}' for ${pointer} must resolve ok:true`);

      if (currentBaseResult.ok && mutResult.ok) {
        const diffLight = diffTokens(currentBaseResult.tokens.light, mutResult.tokens.light);
        const diffDark = diffTokens(currentBaseResult.tokens.dark, mutResult.tokens.dark);
        const reportChanged = JSON.stringify(currentBaseResult.report) !== JSON.stringify(mutResult.report);
        const hasEffect = diffLight.totalChanged > 0 || diffDark.totalChanged > 0 || reportChanged;

        assert(
          hasEffect,
          `Control ${pointer} mutation '${mut.label}' produced no token diff and no report change.`,
        );
      }

      // Round trip verification
      const rt = deserializeIntent(serializeIntent(mutatedIntent));
      assert.deepStrictEqual(rt, mutatedIntent, `Round trip mismatch for ${pointer} mutation '${mut.label}'`);
    }

    totalControlsTested++;
    console.log(`   ✅ Proven effective: ${pointer} (${ctrl.mutations.length} mutations verified)`);
  }

  console.log(`\n   Summary: ${totalControlsTested} controls effective, ${inertControlsCount} documented as inert.\n`);

  // -------------------------------------------------------------------------
  // 2. Design feel extremes vs unset
  // -------------------------------------------------------------------------
  console.log('2. Verifying design feel extremes differ from unset...');
  const { result: emptyRes } = await resolveSafe({}, 'b', runtime);
  assert(emptyRes.ok);

  const feelCases: Array<[string, Record<string, string>]> = [
    ['density', { density: 'Compact' }],
    ['density', { density: 'Spacious' }],
    ['radius', { radius: 'Sharp' }],
    ['radius', { radius: 'Rounded' }],
    ['typography', { typography: 'Restrained' }],
    ['typography', { typography: 'Editorial' }],
    ['motion', { motion: 'Calm' }],
    ['motion', { motion: 'Spring' }],
    ['tactile', { tactile: 'Subtle' }],
    ['tactile', { tactile: 'Plush' }],
  ];

  for (const [field, design] of feelCases) {
    const { result: feelRes } = await resolveSafe({ design }, 'b', runtime);
    assert(feelRes.ok);
    const feelDiff = diffTokens(emptyRes.tokens.light, feelRes.tokens.light);
    const reportDiff = JSON.stringify(emptyRes.report) !== JSON.stringify(feelRes.report);
    assert(feelDiff.totalChanged > 0 || reportDiff, `Design feel ${field}=${Object.values(design)[0]} must differ from unset`);
    console.log(
      `   \u2705 Feel '${field}=${Object.values(design)[0]}': changes ${feelDiff.totalChanged} tokens, report modified: ${reportDiff}`,
    );
  }

  // -------------------------------------------------------------------------
  // 5. Semantic cases
  // -------------------------------------------------------------------------
  console.log('\n5. Verifying semantic cases mirrored from Kotlin resolver test suite...');

  // 5.1 Empty intent resolves
  const { result: emptyCheck } = await resolveSafe({}, 'b', runtime);
  assert.strictEqual(emptyCheck.ok, true, 'Empty intent must resolve ok: true');
  console.log('   ✅ Empty intent resolves cleanly.');

  // 5.2 Explicit overrides beat design-derived values
  const { result: boldRes } = await resolveSafe({ design: { density: 'Compact', typography: 'Editorial' } }, 'b', runtime);
  const { result: overrideRes } = await resolveSafe(
    {
      design: { density: 'Compact', typography: 'Editorial' },
      control: {
        tokens: {
          paths: {
            'spacing.level4': {
              type: 'io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue.Dp',
              value: 40.0,
            },
          },
        },
      },
    },
    'b',
    runtime,
  );
  assert(boldRes.ok && overrideRes.ok);
  assert.notStrictEqual(
    boldRes.tokens.light['--b-spacing-level4'],
    overrideRes.tokens.light['--b-spacing-level4'],
  );
  assert.strictEqual(overrideRes.tokens.light['--b-spacing-level4'], '40px');
  console.log('   ✅ Explicit token override beats design-derived values.');

  // 5.3 Visual control sizes stay as overridden; the touch-target floor is enforced as hit
  // bounds at Compose runtime, not by clamping tokens (tokens keep distinct visual heights).
  const { result: constraintRes } = await resolveSafe(
    {
      control: {
        tokens: {
          paths: {
            'size.control.level1': {
              type: 'io.github.alph_a07.basis.theme.intent.controls.overrides.OverrideValue.Dp',
              value: 24.0,
            },
          },
        },
        constraints: {
          minTouchTarget: { minSize: 48.0 },
        },
      },
    },
    'b',
    runtime,
  );
  assert(constraintRes.ok);
  assert.strictEqual(constraintRes.tokens.light['--b-size-control-level1'], '24px');
  console.log('   ✅ Visual control token stays 24px under a 48dp touch-target constraint (hit-bounds enforcement).');

  // 5.4 Malformed supporting color produces a violation
  const { result: excessSupportingRes } = await resolveSafe(
    {
      identity: {
        brandColor: {
          type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
          value: '#1976D2',
        },
        supportingColors: {
          secondary: {
            type: 'io.github.alph_a07.basis.theme.core.color.ColorSpec.Hex',
            value: 'not-a-color',
          },
        },
      },
    },
    'b',
    runtime,
  );
  assert(excessSupportingRes.ok);
  assert(
    excessSupportingRes.violations.some((v) => v.path.includes('supportingColors')),
    'Malformed supporting color must produce rejection violation in report',
  );
  console.log('   \u2705 Malformed supporting color produces violation rejection in report.');

  // 5.5 Unknown design feel value surfaces as a failure or violation
  const { result: nanKnobRes } = await resolveSafe(
    {
      design: {
        density: 'Huge' as any,
      },
    },
    'b',
    runtime,
  );
  assert(
    !nanKnobRes.ok || nanKnobRes.violations.length > 0,
    'Unknown design feel must fail resolution or produce a violation',
  );
  console.log('   \u2705 Unknown design feel surfaces as failure or violation.');

  // 5.6 deriveColors = false yields achromatic base
  const { result: achromaRes } = await resolveSafe(
    {
      identity: {
        deriveColors: false,
      },
    },
    'b',
    runtime,
  );
  assert(achromaRes.ok);
  const surface = achromaRes.tokens.light['--b-color-surface-default'];
  assert(surface.includes('oklch('), 'Must format as oklch');
  // Check chroma is 0
  const match = surface.match(/oklch\(([0-9.]+)\s+([0-9.]+)\s+([0-9.]+)/);
  assert(match && parseFloat(match[2]) === 0, 'Achromatic base must have 0 chroma');
  console.log(`   ✅ deriveColors = false yields achromatic base: ${surface}.`);

  console.log('\n🎉 Gate 3 Effectiveness passed: All controls proven effective against real facade!\n');
}

runEffectivenessTests().catch((err) => {
  console.error(err);
  process.exit(1);
});
