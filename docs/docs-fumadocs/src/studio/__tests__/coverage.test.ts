import assert from 'node:assert';
import { loadIntentDoc } from '../../lib/load-intent.js';
import { buildControlRegistry } from '../controls/registry.js';

console.log('Testing Coverage (Gate 3: walk intent.json leaves, fail if any leaf lacks control)...\n');

const intentDoc = loadIntentDoc();
assert(intentDoc, 'intent.json must exist');

const registry = buildControlRegistry(intentDoc);
assert(registry.size > 0, 'Registry must not be empty');

console.log(`Loaded ${registry.size} control definitions from intent.json.\n`);

// 1. Identity fields
console.log('1. Verifying Identity axis leaf coverage...');
const identityFields = intentDoc.identity?.fields || [];
assert(identityFields.length >= 5, 'Identity axis must declare at least 5 fields');

for (const f of identityFields) {
  const pointer = `/identity/${f.id}`;
  const ctrl = registry.get(pointer);
  assert(ctrl, `Missing control for identity leaf: ${pointer}`);
  assert.strictEqual(ctrl.path, pointer);
  assert(ctrl.label && ctrl.label.length > 0, `Control ${pointer} must have a label`);
  assert(ctrl.summary && ctrl.summary.length > 0, `Control ${pointer} must have a KDoc summary`);
  assert(ctrl.mutations && ctrl.mutations.length >= 2, `Control ${pointer} must define >= 2 mutations`);
  console.log(`   ✅ Leaf covered: ${pointer} (${ctrl.label})`);
}

// 2. Design feels
console.log('\n2. Verifying Design axis leaf coverage (6 feels)...');
const designFields = intentDoc.design?.fields || [];
assert.strictEqual(designFields.length, 6, 'Design axis must declare all 6 feels');
for (const f of designFields) {
  const pointer = `/design/${f.id}`;
  const ctrl = registry.get(pointer);
  assert(ctrl, `Missing control for design leaf: ${pointer}`);
  assert.strictEqual(ctrl.path, pointer);
  assert(ctrl.label && ctrl.label.length > 0, `Control ${pointer} must have a label`);
  assert(ctrl.summary && ctrl.summary.length > 0, `Control ${pointer} must have a KDoc summary`);
  assert.strictEqual(
    ctrl.choices?.length,
    f.id === 'language' ? 4 : 3,
    `Design feel ${pointer} must have the expected choice count`,
  );
  assert(ctrl.mutations && ctrl.mutations.length >= 2, `Control ${pointer} must define >= 2 mutations`);
  console.log(`   \u2705 Leaf covered: ${pointer} (${ctrl.label})`);
}

// 4. Control subtree
console.log('\n4. Verifying Control axis leaf coverage...');
const controlFields = intentDoc.control?.fields || [];
assert(controlFields.length >= 5, 'Control axis must declare tokens, components, mode, fonts, constraints');
for (const f of controlFields) {
  const pointer = `/control/${f.id}`;
  const ctrl = registry.get(pointer);
  assert(ctrl, `Missing control for control subtree leaf: ${pointer}`);
  assert(ctrl.mutations && ctrl.mutations.length >= 2, `Control ${pointer} must define >= 2 mutations`);
  console.log(`   ✅ Leaf covered: ${pointer} (${ctrl.label})`);
}

console.log('\n🎉 Gate 3 Coverage passed: 100% of BasisIntent leaves have registry controls!\n');
