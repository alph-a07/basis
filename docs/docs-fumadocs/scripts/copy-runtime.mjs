/**
 * Copies the docs-runtime UMD artifacts into `public/docs-runtime/` so the browser can load
 * them at `/docs-runtime/*.js` for live client-side theme resolution in Studio.
 *
 * The artifacts are produced by `./gradlew :docs-runtime:compileKotlinJs` (KMP JS(IR) browser
 * library, UMD globals). This step is a thin static copy — the runtime is the single source of
 * truth; we only relocate its outputs. Mirrors the Astro site's copy-runtime step.
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

function findRepoRoot() {
  let dir = __dirname;
  while (dir !== path.dirname(dir)) {
    if (fs.existsSync(path.join(dir, 'settings.gradle.kts'))) return dir;
    dir = path.dirname(dir);
  }
  return __dirname;
}

const RUNTIME_JS_FILES = [
  'kotlin-kotlin-stdlib.js',
  'kotlin_org_jetbrains_kotlin_kotlin_dom_api_compat.js',
  'kotlinx-serialization-kotlinx-serialization-core.js',
  'kotlinx-serialization-kotlinx-serialization-json.js',
  'Basis-basis-theme.js',
  'Basis-docs-runtime.js',
];

const RUNTIME_LIB_DIR = path.join(
  findRepoRoot(),
  'docs',
  'docs-runtime',
  'build',
  'dist',
  'js',
  'productionLibrary',
);

function findRuntimeDir() {
  if (RUNTIME_JS_FILES.every((file) => fs.existsSync(path.join(RUNTIME_LIB_DIR, file)))) {
    return RUNTIME_LIB_DIR;
  }
  return null;
}

export function copyRuntimeArtifacts() {
  const srcDir = findRuntimeDir();
  if (!srcDir) {
    console.error(
      'Could not locate docs-runtime productionLibrary artifacts. ' +
        'Run `./gradlew :docs-runtime:compileKotlinJs` first.',
    );
    process.exit(1);
  }

  const destDir = path.resolve(__dirname, '../public/docs-runtime');
  fs.mkdirSync(destDir, { recursive: true });

  const copied = [];
  for (const file of RUNTIME_JS_FILES) {
    fs.copyFileSync(path.join(srcDir, file), path.join(destDir, file));
    copied.push(file);
  }

  return { destDir, files: copied };
}

const isMain = process.argv[1] && fileURLToPath(import.meta.url) === path.resolve(process.argv[1]);
if (isMain) {
  const result = copyRuntimeArtifacts();
  console.log(`Copied ${result.files.length} docs-runtime artifacts to ${path.relative(process.cwd(), result.destDir)}`);
}
