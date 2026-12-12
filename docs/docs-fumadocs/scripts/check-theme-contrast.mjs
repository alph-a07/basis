/**
 * Verifies WCAG contrast over the `--color-fd-*` -> `--d-*` theme-bridge pairs declared in
 * `src/app/global.css`, for both light and dark generated token blocks.
 *
 * Fails (exit 1) if any foreground/background pair falls below 4.5:1.
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

const MIN_CONTRAST = 4.5;

// foreground var -> background var, mirroring the bridge mapping in global.css.
const PAIRS = [
  ['--d-color-content-default', '--d-color-surface-default'],
  ['--d-color-content-default', '--d-color-surface-elevated'],
  ['--d-color-content-default', '--d-color-surface-recessed'],
  ['--d-color-content-muted', '--d-color-surface-default'],
  ['--d-color-content-muted', '--d-color-surface-recessed'],
  ['--d-color-content-inverse', '--d-color-surface-inverse'],
];

function parseBlocks(css) {
  const blocks = {};
  const blockRe = /(:root|\.dark)\s*\{([^}]*)\}/g;
  let match;
  while ((match = blockRe.exec(css)) !== null) {
    const vars = {};
    const varRe = /(--[\w-]+):\s*([^;]+);/g;
    let varMatch;
    while ((varMatch = varRe.exec(match[2])) !== null) {
      vars[varMatch[1]] = varMatch[2].trim();
    }
    blocks[match[1]] = vars;
  }
  return blocks;
}

/** Parses `oklch(L C H)` (achromatic docs palette: C = 0, hue may be present) to linear sRGB. */
function oklchToLinearRgb(value) {
  const match = /^oklch\(\s*([-\d.]+)(?:\s+([-\d.]+))?(?:\s+([-\d.]+))?\s*\)$/.exec(value);
  if (!match) {
    throw new Error(`Unsupported color value (expected oklch): ${value}`);
  }
  const L = Number(match[1]);
  const C = match[2] === undefined ? 0 : Number(match[2]);
  const H = ((match[3] === undefined ? 0 : Number(match[3])) * Math.PI) / 180;
  const a = C * Math.cos(H);
  const b = C * Math.sin(H);

  const l = L + 0.3963377774 * a + 0.2158037573 * b;
  const m = L - 0.1055613458 * a - 0.0638541728 * b;
  const s = L - 0.0894841775 * a - 1.291485548 * b;

  const l3 = l * l * l;
  const m3 = m * m * m;
  const s3 = s * s * s;

  return [
    4.0767416621 * l3 - 3.3077115913 * m3 + 0.2309699292 * s3,
    -1.2684380046 * l3 + 2.6097574011 * m3 - 0.3413193965 * s3,
    -0.0041960863 * l3 - 0.7034186147 * m3 + 1.707614701 * s3,
  ];
}

function luminance(rgb) {
  return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2];
}

function contrastRatio(fgValue, bgValue) {
  const l1 = luminance(oklchToLinearRgb(fgValue));
  const l2 = luminance(oklchToLinearRgb(bgValue));
  const [hi, lo] = l1 >= l2 ? [l1, l2] : [l2, l1];
  return (hi + 0.05) / (lo + 0.05);
}

const cssPath = path.resolve(__dirname, '../src/styles/basis-theme.css');
if (!fs.existsSync(cssPath)) {
  console.error(`Missing ${cssPath}. Run \`node scripts/generate-theme.mjs\` first.`);
  process.exit(1);
}

const blocks = parseBlocks(fs.readFileSync(cssPath, 'utf-8'));
let failures = 0;

for (const [selector, vars] of Object.entries(blocks)) {
  for (const [fg, bg] of PAIRS) {
    if (!vars[fg] || !vars[bg]) {
      console.error(`[${selector}] missing token: ${vars[fg] ? bg : fg}`);
      failures++;
      continue;
    }
    const ratio = contrastRatio(vars[fg], vars[bg]);
    const status = ratio >= MIN_CONTRAST ? 'ok' : 'FAIL';
    console.log(`${status} [${selector}] ${fg} on ${bg}: ${ratio.toFixed(2)}:1`);
    if (ratio < MIN_CONTRAST) {
      failures++;
    }
  }
}

if (failures > 0) {
  console.error(`Theme contrast check failed with ${failures} violation(s) below ${MIN_CONTRAST}:1.`);
  process.exit(1);
}

console.log('Theme contrast check passed for all bridge pairs (light + dark).');
