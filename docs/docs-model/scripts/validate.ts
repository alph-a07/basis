import fs from 'node:fs';
import path from 'node:path';
import { SemanticValidator } from './semantic-validator';

async function main() {
  const rootDir = path.resolve(__dirname, '..');
  const schemasDir = path.join(rootDir, 'schemas');
  const sidecarsDir = path.join(rootDir, 'sidecars');
  const generatedDir = path.resolve(rootDir, '..', 'docs-data');

  const validator = new SemanticValidator(schemasDir);
  let totalErrors = 0;

  console.log('Running validation on generated docs models and sidecars...');

  // 1. Intent document
  const intentPath = path.join(generatedDir, 'intent.json');
  let intentDoc: any;
  if (fs.existsSync(intentPath)) {
    intentDoc = JSON.parse(fs.readFileSync(intentPath, 'utf-8'));
    const result = validator.validateIntent(intentDoc);
    if (!result.ok) {
      console.error(`❌ Validation failed for ${intentPath}:`);
      result.errors.forEach((e) => console.error(`   ${e}`));
      totalErrors += result.errors.length;
    } else {
      console.log(`✅ intent.json passed`);
    }
  } else {
    console.error(
      `❌ intent.json not found in ${generatedDir}. Run './gradlew :docs:docs-extract:generateDocsJson' first.`
    );
    totalErrors++;
  }

  // 2. Patch vocabulary document
  const patchVocabPath = path.join(generatedDir, 'patch-vocabulary.json');
  let patchVocabDoc: any;
  if (fs.existsSync(patchVocabPath)) {
    patchVocabDoc = JSON.parse(fs.readFileSync(patchVocabPath, 'utf-8'));
    const result = validator.validatePatchVocabulary(patchVocabDoc);
    if (!result.ok) {
      console.error(`❌ Validation failed for ${patchVocabPath}:`);
      result.errors.forEach((e) => console.error(`   ${e}`));
      totalErrors += result.errors.length;
    } else {
      console.log(`✅ patch-vocabulary.json passed`);
    }
  } else {
    console.error(
      `❌ patch-vocabulary.json not found in ${generatedDir}. Run './gradlew :docs:docs-extract:generateDocsJson' first.`
    );
    totalErrors++;
  }

  // 3. Components document
  const componentsPath = path.join(generatedDir, 'components.json');
  let componentsDoc: any;
  if (fs.existsSync(componentsPath)) {
    componentsDoc = JSON.parse(fs.readFileSync(componentsPath, 'utf-8'));
    const result = validator.validateComponents(componentsDoc, patchVocabDoc, intentDoc);
    if (!result.ok) {
      console.error(`❌ Validation failed for ${componentsPath}:`);
      result.errors.forEach((e) => console.error(`   ${e}`));
      totalErrors += result.errors.length;
    } else {
      console.log(`✅ components.json passed`);
    }
  } else {
    console.error(
      `❌ components.json not found in ${generatedDir}. Run './gradlew :docs:docs-extract:generateDocsJson' first.`
    );
    totalErrors++;
  }

  // 4. Modifiers document
  const modifiersPath = path.join(generatedDir, 'modifiers.json');
  let modifiersDoc: any;
  if (fs.existsSync(modifiersPath)) {
    modifiersDoc = JSON.parse(fs.readFileSync(modifiersPath, 'utf-8'));
    const result = validator.validateModifiers(modifiersDoc, patchVocabDoc);
    if (!result.ok) {
      console.error(`❌ Validation failed for ${modifiersPath}:`);
      result.errors.forEach((e) => console.error(`   ${e}`));
      totalErrors += result.errors.length;
    } else {
      console.log(`✅ modifiers.json passed`);
    }
  } else {
    console.error(
      `❌ modifiers.json not found in ${generatedDir}. Run './gradlew :docs:docs-extract:generateDocsJson' first.`
    );
    totalErrors++;
  }

  // 5. Tokens document
  const tokensPath = path.join(generatedDir, 'tokens.json');
  let tokensDoc: any;
  if (fs.existsSync(tokensPath)) {
    tokensDoc = JSON.parse(fs.readFileSync(tokensPath, 'utf-8'));
    const result = validator.validateTokens(tokensDoc);
    if (!result.ok) {
      console.error(`❌ Validation failed for ${tokensPath}:`);
      result.errors.forEach((e) => console.error(`   ${e}`));
      totalErrors += result.errors.length;
    } else {
      console.log(`✅ tokens.json passed`);
    }
  } else {
    console.error(
      `❌ tokens.json not found in ${generatedDir}. Run './gradlew :docs:docs-extract:generateDocsJson' first.`
    );
    totalErrors++;
  }

  // 6. Samples document
  const samplesPath = path.join(generatedDir, 'samples.json');
  let samplesDoc: any;
  if (fs.existsSync(samplesPath)) {
    samplesDoc = JSON.parse(fs.readFileSync(samplesPath, 'utf-8'));
    const result = validator.validateSamples(samplesDoc);
    if (!result.ok) {
      console.error(`❌ Validation failed for ${samplesPath}:`);
      result.errors.forEach((e) => console.error(`   ${e}`));
      totalErrors += result.errors.length;
    } else {
      console.log(`✅ samples.json passed`);
    }
  } else {
    console.error(
      `❌ samples.json not found in ${generatedDir}. Run './gradlew :docs:docs-extract:generateDocsJson' first.`
    );
    totalErrors++;
  }

  // 7. References document
  const referencesPath = path.join(generatedDir, 'references.json');
  if (fs.existsSync(referencesPath)) {
    const referencesDoc = JSON.parse(fs.readFileSync(referencesPath, 'utf-8'));
    const result = validator.validateReferences(referencesDoc, {
      components: componentsDoc,
      modifiers: modifiersDoc,
      intent: intentDoc,
      patchVocabulary: patchVocabDoc,
      tokens: tokensDoc,
      samples: samplesDoc,
    });
    if (!result.ok) {
      console.error(`❌ Validation failed for ${referencesPath}:`);
      result.errors.forEach((e) => console.error(`   ${e}`));
      totalErrors += result.errors.length;
    } else {
      console.log(`✅ references.json passed`);
    }
  } else {
    console.error(
      `❌ references.json not found in ${generatedDir}. Run './gradlew :docs:docs-extract:generateDocsJson' first.`
    );
    totalErrors++;
  }

  // 8. Sidecar MDX documents
  const sidecarFiles = fs.readdirSync(sidecarsDir).filter((f) => f.endsWith('.sidecar.mdx'));
  for (const file of sidecarFiles) {
    const sidecarPath = path.join(sidecarsDir, file);
    const sidecarContent = fs.readFileSync(sidecarPath, 'utf-8');
    const result = validator.validateSidecarMdx(sidecarContent, file);
    if (!result.ok) {
      console.error(`❌ Validation failed for ${sidecarPath}:`);
      result.errors.forEach((e) => console.error(`   ${e}`));
      totalErrors += result.errors.length;
    } else {
      console.log(`✅ ${file} passed`);
    }
  }

  if (totalErrors > 0) {
    console.error(`\n❌ Validation completed with ${totalErrors} error(s).`);
    process.exit(1);
  } else {
    console.log('\n🎉 All documents and sidecars passed validation successfully!');
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
