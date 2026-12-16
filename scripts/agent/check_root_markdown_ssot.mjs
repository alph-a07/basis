#!/usr/bin/env node
/**
 * Validates root README.md and CONTRIBUTING.md against generated docs/docs-data/*.json
 * allowlists using the exact symbol/token resolution rules from ssot-lint.mjs.
 */

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { findSsotViolations } from '../../docs/docs-fumadocs/scripts/ssot-lint.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(__dirname, '../..');
const dataDir = path.join(repoRoot, 'docs/docs-data');

function readJson(name) {
  const filePath = path.join(dataDir, name);
  if (!fs.existsSync(filePath)) {
    throw new Error(`Missing generated docs data file: ${filePath}. Run './gradlew :docs:docs-extract:generateDocsJson'.`);
  }
  return JSON.parse(fs.readFileSync(filePath, 'utf8'));
}

function collectIntentIds(intent) {
  const ids = new Set();
  const visit = (node) => {
    if (Array.isArray(node)) {
      node.forEach(visit);
      return;
    }
    if (node && typeof node === 'object') {
      for (const [key, value] of Object.entries(node)) {
        if ((key === 'name' || key === 'id') && typeof value === 'string') {
          ids.add(value);
        }
        visit(value);
      }
    }
  };
  visit(intent);
  return [...ids];
}

function buildAllowlists() {
  const references = readJson('references.json');
  const tokens = readJson('tokens.json');
  const components = readJson('components.json');
  const modifiers = readJson('modifiers.json');
  const intent = readJson('intent.json');

  // Mirror docs/docs-fumadocs/src/lib/source.ts exactly (single construction site).
  const symbols = new Set((references.references ?? []).map((entry) => entry.symbol).filter(Boolean));
  const tokenPaths = new Set((tokens.tokens ?? []).map((t) => t.path).filter(Boolean));
  const componentIds = (components.components ?? []).map((c) => c.id).filter(Boolean);
  const modifierIds = (modifiers.modifiers ?? []).map((m) => m.id).filter(Boolean);
  const knobIds = collectIntentIds(intent);

  return {
    symbols: [...symbols],
    tokenPaths: [...tokenPaths],
    componentIds,
    modifierIds,
    knobIds,
  };
}

/** Minimal Markdown -> AST node extractor covering text, fenced code, and inline `code` spans. */
function markdownToMinimalAst(markdown) {
  const children = [];
  const fencedRe = /```[a-zA-Z0-9_-]*\n([\s\S]*?)```/g;
  let lastIndex = 0;

  function pushProseAndInlineCode(segment) {
    const inlineRe = /`([^`\n]+)`/g;
    let idx = 0;
    for (const match of segment.matchAll(inlineRe)) {
      if (match.index > idx) {
        children.push({ type: 'text', value: segment.slice(idx, match.index) });
      }
      children.push({ type: 'inlineCode', value: match[1] });
      idx = match.index + match[0].length;
    }
    if (idx < segment.length) {
      children.push({ type: 'text', value: segment.slice(idx) });
    }
  }

  for (const match of markdown.matchAll(fencedRe)) {
    if (match.index > lastIndex) {
      pushProseAndInlineCode(markdown.slice(lastIndex, match.index));
    }
    children.push({ type: 'code', value: match[1] });
    lastIndex = match.index + match[0].length;
  }
  if (lastIndex < markdown.length) {
    pushProseAndInlineCode(markdown.slice(lastIndex));
  }

  return { type: 'root', children };
}

function main() {
  const allowlists = buildAllowlists();
  const targets = ['README.md', 'CONTRIBUTING.md'];
  let totalErrors = 0;

  for (const rel of targets) {
    const fullPath = path.join(repoRoot, rel);
    if (!fs.existsSync(fullPath)) continue;
    const content = fs.readFileSync(fullPath, 'utf8');
    const tree = markdownToMinimalAst(content);
    const violations = [...new Set(findSsotViolations(tree, allowlists))];
    if (violations.length > 0) {
      console.error(`SSoT check FAILED in ${rel}:`);
      for (const v of violations) {
        console.error(`  - ${v}`);
      }
      totalErrors += violations.length;
    }
  }

  if (totalErrors > 0) {
    process.exit(1);
  }
  console.log('Root markdown SSoT check PASS (README.md, CONTRIBUTING.md)');
}

main();
