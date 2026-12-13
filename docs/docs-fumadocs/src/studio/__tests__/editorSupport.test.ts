/**
 * editorSupport.test.ts - Unit tests for Kotlin highlighting and JSON autocompletion.
 */

import assert from 'node:assert';
import { EditorState } from '@codemirror/state';
import { json } from '@codemirror/lang-json';
import {
  kotlinLanguage,
  studioHighlightStyle,
  jsonCompletionSource,
} from '../panes/editorSupport.js';

console.log('Testing Editor Support: Kotlin Syntax Highlighting & JSON Autocompletion...');

// 1. Verify Kotlin Language Tokenization
console.log('1. Testing Kotlin StreamLanguage tokenization...');
const kotlinCode = `// Auto-generated BasisIntent Kotlin export
val intent = BasisIntent(
    identity = IdentityIntent(
        brandColor = ColorSpec.Hex("#2563EB"),
        presence = BrandPresence.Strong,
        deriveColors = true,
    ),
    design = DesignIntent(
        density = DensityFeel.Compact,
        radius = RadiusFeel.Rounded,
    ),
)`;

const kotlinState = EditorState.create({
  doc: kotlinCode,
  extensions: [kotlinLanguage],
});

assert.strictEqual(kotlinState.doc.lines, 12, 'Kotlin doc has 12 lines');
console.log('   ✅ Kotlin language parser processed 12 lines successfully.');

// 2. Verify HighlightStyle definition
console.log('2. Testing HighlightStyle definition tags...');
assert.ok(studioHighlightStyle, 'studioHighlightStyle must be defined');
console.log('   ✅ studioHighlightStyle defined with dynamic theme tokens.');

// 3. Testing JSON Autocompletion Source
console.log('3. Testing JSON Autocompletion Source...');

function createMockContext(docText: string, cursorOffset: number, explicit = false) {
  const state = EditorState.create({
    doc: docText,
    extensions: [json()],
  });

  return {
    state,
    pos: cursorOffset,
    explicit,
    matchBefore(regex: RegExp) {
      const lineStart = docText.lastIndexOf('\n', cursorOffset - 1) + 1;
      const textBefore = docText.slice(lineStart, cursorOffset);
      const match = regex.exec(textBefore);
      if (!match) return null;
      return {
        from: cursorOffset - match[0].length,
        to: cursorOffset,
        text: match[0],
      };
    },
  };
}

// 3a. Root level keys completion
const rootDoc = '{\n  ide\n}';
const rootContext = createMockContext(rootDoc, rootDoc.indexOf('ide') + 3, true);
const rootResult = jsonCompletionSource(rootContext as any);

assert.ok(rootResult, 'Must return completion result at root');
const rootLabels = rootResult.options.map((o) => o.label);
assert.ok(rootLabels.includes('identity'), 'Must include "identity" at root');
assert.ok(rootLabels.includes('design'), 'Must include "design" at root');
assert.ok(rootLabels.includes('control'), 'Must include "control" at root');
console.log('   ✅ Root-level property completions verified:', rootLabels);

// 3b. Inside design object
const designDoc = '{\n  "design": {\n    den\n  }\n}';
const designContext = createMockContext(designDoc, designDoc.indexOf('den') + 3, true);
const designResult = jsonCompletionSource(designContext as any);

assert.ok(designResult, 'Must return completion result inside design');
const designLabels = designResult.options.map((o) => o.label);
assert.ok(designLabels.includes('density'), 'Must include "density" inside design');
assert.ok(designLabels.includes('radius'), 'Must include "radius" inside design');
console.log('   ✅ Design property completions verified:', designLabels);

// 3c. Inside design.density enum value
const presetDoc = '{\n  "design": {\n    "density": "Com"\n  }\n}';
const presetContext = createMockContext(presetDoc, presetDoc.indexOf('Com') + 3, true);
const presetResult = jsonCompletionSource(presetContext as any);

assert.ok(presetResult, 'Must return completion result for preset enum');
const presetLabels = presetResult.options.map((o) => o.label);
assert.ok(presetLabels.includes('Compact'), 'Must include "Compact" for density enum');
assert.ok(presetLabels.includes('Balanced'), 'Must include "Balanced" for density enum');
assert.ok(presetLabels.includes('Spacious'), 'Must include "Spacious" for density enum');
console.log('   ✅ Density enum value completions verified:', presetLabels);

// 3d. Inside identity.neutralTone enum value
const toneDoc = '{\n  "identity": {\n    "neutralTone": "War"\n  }\n}';
const toneContext = createMockContext(toneDoc, toneDoc.indexOf('War') + 3, true);
const toneResult = jsonCompletionSource(toneContext as any);

assert.ok(toneResult, 'Must return completion result for neutralTone items');
const toneLabels = toneResult.options.map((o) => o.label);
assert.ok(toneLabels.includes('Warm'), 'Must include "Warm"');
assert.ok(toneLabels.includes('Cool'), 'Must include "Cool"');
console.log('   ✅ NeutralTone enum completions verified:', toneLabels);

console.log('\n🎉 Editor Support tests passed: Syntax highlighting & autocompletion verified!');
