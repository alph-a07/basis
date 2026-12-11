import fs from 'node:fs';
import path from 'node:path';
import Ajv from 'ajv';
import addFormats from 'ajv-formats';

export interface ValidationResult {
  ok: boolean;
  errors: string[];
}

export class SemanticValidator {
  private ajv: Ajv;
  private componentsSchema: any;
  private modifiersSchema: any;
  private intentSchema: any;
  private patchVocabularySchema: any;
  private tokensSchema: any;
  private samplesSchema: any;
  private referencesSchema: any;
  private sidecarSchema: any;

  constructor(schemasDir: string) {
    this.ajv = new Ajv({ allErrors: true, strict: false });
    addFormats(this.ajv);

    this.componentsSchema = JSON.parse(
      fs.readFileSync(path.join(schemasDir, 'components.schema.json'), 'utf-8')
    );
    this.modifiersSchema = JSON.parse(
      fs.readFileSync(path.join(schemasDir, 'modifiers.schema.json'), 'utf-8')
    );
    this.intentSchema = JSON.parse(
      fs.readFileSync(path.join(schemasDir, 'intent.schema.json'), 'utf-8')
    );
    this.patchVocabularySchema = JSON.parse(
      fs.readFileSync(path.join(schemasDir, 'patch-vocabulary.schema.json'), 'utf-8')
    );
    this.tokensSchema = JSON.parse(
      fs.readFileSync(path.join(schemasDir, 'tokens.schema.json'), 'utf-8')
    );
    this.samplesSchema = JSON.parse(
      fs.readFileSync(path.join(schemasDir, 'samples.schema.json'), 'utf-8')
    );
    this.referencesSchema = JSON.parse(
      fs.readFileSync(path.join(schemasDir, 'references.schema.json'), 'utf-8')
    );
    this.sidecarSchema = JSON.parse(
      fs.readFileSync(path.join(schemasDir, 'sidecar.schema.json'), 'utf-8')
    );

    this.ajv.addSchema(this.componentsSchema, 'components');
    this.ajv.addSchema(this.modifiersSchema, 'modifiers');
    this.ajv.addSchema(this.intentSchema, 'intent');
    this.ajv.addSchema(this.patchVocabularySchema, 'patch-vocabulary');
    this.ajv.addSchema(this.tokensSchema, 'tokens');
    this.ajv.addSchema(this.samplesSchema, 'samples');
    this.ajv.addSchema(this.referencesSchema, 'references');
    this.ajv.addSchema(this.sidecarSchema, 'sidecar');
  }

  validateIntent(doc: any): ValidationResult {
    const errors: string[] = [];
    const valid = this.ajv.validate('intent', doc);
    if (!valid && this.ajv.errors) {
      for (const err of this.ajv.errors) {
        errors.push(`[schema] intent${err.instancePath}: ${err.message}`);
      }
    }

    this.checkMajorVersion(doc.schemaVersion, 'intent', errors);
    return { ok: errors.length === 0, errors };
  }

  validatePatchVocabulary(doc: any): ValidationResult {
    const errors: string[] = [];
    const valid = this.ajv.validate('patch-vocabulary', doc);
    if (!valid && this.ajv.errors) {
      for (const err of this.ajv.errors) {
        errors.push(`[schema] patch-vocabulary${err.instancePath}: ${err.message}`);
      }
    }

    this.checkMajorVersion(doc.schemaVersion, 'patch-vocabulary', errors);
    return { ok: errors.length === 0, errors };
  }

  validateTokens(doc: any): ValidationResult {
    const errors: string[] = [];
    const valid = this.ajv.validate('tokens', doc);
    if (!valid && this.ajv.errors) {
      for (const err of this.ajv.errors) {
        errors.push(`[schema] tokens${err.instancePath}: ${err.message}`);
      }
    }

    this.checkMajorVersion(doc.schemaVersion, 'tokens', errors);
    if (!Array.isArray(doc.tokens) || doc.tokens.length === 0) {
      errors.push('[semantic] tokens: Must declare a non-empty tokens array');
    }
    return { ok: errors.length === 0, errors };
  }

  validateSamples(doc: any): ValidationResult {
    const errors: string[] = [];
    const valid = this.ajv.validate('samples', doc);
    if (!valid && this.ajv.errors) {
      for (const err of this.ajv.errors) {
        errors.push(`[schema] samples${err.instancePath}: ${err.message}`);
      }
    }

    this.checkMajorVersion(doc.schemaVersion, 'samples', errors);
    if (!Array.isArray(doc.samples) || doc.samples.length === 0) {
      errors.push('[semantic] samples: Must declare a non-empty samples array');
    } else {
      const seen = new Set<string>();
      for (const sample of doc.samples) {
        if (seen.has(sample.id)) {
          errors.push(`[semantic] samples: Duplicate sample id '${sample.id}'`);
        }
        seen.add(sample.id);
      }
    }
    return { ok: errors.length === 0, errors };
  }

  validateReferences(
    doc: any,
    docs: Record<string, any> = {},
  ): ValidationResult {
    const errors: string[] = [];
    const valid = this.ajv.validate('references', doc);
    if (!valid && this.ajv.errors) {
      for (const err of this.ajv.errors) {
        errors.push(`[schema] references${err.instancePath}: ${err.message}`);
      }
    }

    this.checkMajorVersion(doc.schemaVersion, 'references', errors);

    const bySymbol = new Map<string, any>();
    const componentIds = new Set<string>(
      (docs.components?.components ?? []).map((c: any) => c.id)
    );
    const modifierIds = new Set<string>(
      (docs.modifiers?.modifiers ?? []).map((m: any) => m.id)
    );

    if (!Array.isArray(doc.references) || doc.references.length === 0) {
      errors.push('[semantic] references: Must declare a non-empty references array');
    } else {
      for (const entry of doc.references) {
        if (bySymbol.has(entry.symbol)) {
          errors.push(`[semantic] references: Duplicate symbol '${entry.symbol}'`);
        }
        bySymbol.set(entry.symbol, entry);

        if (entry.kind === 'internal') {
          if (!String(entry.href ?? '').startsWith('/docs/')) {
            errors.push(
              `[semantic] references: Internal symbol '${entry.symbol}' must start with '/docs/', got '${entry.href}'`
            );
          }
          const compMatch = String(entry.href ?? '').match(/^\/docs\/components\/([^/#]+)/);
          if (compMatch && componentIds.size > 0 && !componentIds.has(compMatch[1])) {
            errors.push(
              `[semantic] references: Symbol '${entry.symbol}' points to unknown component route '${entry.href}'`
            );
          }
          const modMatch = String(entry.href ?? '').match(/^\/docs\/modifiers\/([^/#]+)/);
          if (modMatch && modifierIds.size > 0 && !modifierIds.has(modMatch[1])) {
            errors.push(
              `[semantic] references: Symbol '${entry.symbol}' points to unknown modifier route '${entry.href}'`
            );
          }
        } else if (entry.kind === 'external') {
          if (!String(entry.href ?? '').startsWith('https://')) {
            errors.push(
              `[semantic] references: External symbol '${entry.symbol}' must start with 'https://', got '${entry.href}'`
            );
          }
        }
      }
    }

    const resolves = (rawSymbol: string): boolean => {
      const clean = rawSymbol.replace(/\?$/, '').replace(/\(\)$/, '');
      if (bySymbol.has(rawSymbol) || bySymbol.has(clean)) return true;
      const dotIndex = clean.indexOf('.');
      if (dotIndex > 0) {
        const prefix = clean.slice(0, dotIndex);
        if (prefix !== 'Modifier' && bySymbol.has(prefix)) return true;
      }
      return false;
    };

    const proseKeys = new Set(['description', 'summary', 'rationale', 'note', 'deprecationMessage']);
    const typeTokenRegex = /\b[A-Z][A-Za-z0-9_]*(?:\.[A-Za-z0-9_]+)*\b/g;

    const scan = (loc: string, node: any): void => {
      if (!node || typeof node !== 'object') return;
      if (Array.isArray(node)) {
        node.forEach((item, idx) => scan(`${loc}[${idx}]`, item));
        return;
      }
      for (const [key, value] of Object.entries(node)) {
        if (key === 'diagram') continue;
        if (proseKeys.has(key) && typeof value === 'string') {
          const withoutMd = value.replace(/\[[^\[\]]+\]\([^)]+\)/g, ' ');
          for (const m of withoutMd.matchAll(/\[([A-Za-z0-9_.]+\??)\](?:\[([A-Za-z0-9_.]+\??)\])?/g)) {
            const target = (m[2] || m[1]).trim();
            const norm = target.replace(/\?$/, '').replace(/\(\)$/, '');
            const isCross =
              norm.length > 0 && (/^[A-Z]/.test(norm) || norm.includes('.') || norm.startsWith('basis'));
            if (isCross && !resolves(target)) {
              errors.push(`[semantic] references: Unmapped KDoc ref [${target}] at ${loc}.${key}`);
            }
          }
        } else if ((key === 'parameters' || key === 'fields') && Array.isArray(value)) {
          for (const member of value) {
            if (!member || typeof member !== 'object') continue;
            const memberLoc = `${loc}.${key}.${(member as any).name ?? '?'}`;
            for (const fieldKey of ['type', 'defaultValue'] as const) {
              const raw = (member as any)[fieldKey];
              if (typeof raw === 'string') {
                for (const m of raw.matchAll(typeTokenRegex)) {
                  if (!resolves(m[0])) {
                    errors.push(
                      `[semantic] references: Unmapped ${fieldKey} symbol '${m[0]}' in '${raw}' at ${memberLoc}.${fieldKey}`
                    );
                  }
                }
              }
            }
            const rest: Record<string, any> = { ...member };
            delete rest.type;
            delete rest.defaultValue;
            scan(memberLoc, rest);
          }
        } else {
          scan(`${loc}.${key}`, value);
        }
      }
    };

    for (const [docName, docObj] of Object.entries(docs)) {
      if (docObj) scan(docName, docObj);
    }

    return { ok: errors.length === 0, errors };
  }

  validateSidecarMdx(content: string, filePath: string): ValidationResult {
    const errors: string[] = [];
    // Extract frontmatter between --- and ---
    const match = content.match(/^---\r?\n([\s\S]*?)\r?\n---\r?\n?([\s\S]*)$/);
    if (!match) {
      errors.push(`[sidecar] ${filePath}: Missing frontmatter fences (---)`);
      return { ok: false, errors };
    }

    const frontmatterRaw = match[1];
    const body = match[2];

    // Simple YAML parser for the sidecar schema structure
    let frontmatter: any;
    try {
      frontmatter = this.parseSimpleYaml(frontmatterRaw);
    } catch (e: any) {
      errors.push(`[sidecar] ${filePath}: Failed to parse YAML frontmatter: ${e.message}`);
      return { ok: false, errors };
    }

    const valid = this.ajv.validate('sidecar', frontmatter);
    if (!valid && this.ajv.errors) {
      for (const err of this.ajv.errors) {
        errors.push(`[sidecar schema] ${filePath}${err.instancePath}: ${err.message}`);
      }
    }

    // Required ## Accessibility section in body
    if (!/^##\s+Accessibility\b/m.test(body)) {
      errors.push(`[sidecar] ${filePath}: Missing required '## Accessibility' heading in markdown body`);
    }

    return { ok: errors.length === 0, errors };
  }

  validateComponents(doc: any, patchVocabDoc?: any, intentDoc?: any): ValidationResult {
    const result = this.validateEntryCatalog(doc, 'components', 'components', patchVocabDoc);
    this.checkComponentIdParity(doc, intentDoc, result.errors);
    result.ok = result.errors.length === 0;
    return result;
  }

  // Strict 1:1 parity between ComponentId entries (intent.json) and published components.
  private checkComponentIdParity(doc: any, intentDoc: any, errors: string[]): void {
    const componentIds: any[] | undefined = intentDoc?.control?.components?.components;
    if (!Array.isArray(componentIds) || !Array.isArray(doc?.components)) return;
    const declared = componentIds.map((c: any) => String(c.id).toLowerCase());
    const published = doc.components.map((c: any) => String(c.id).toLowerCase());
    const missing = declared.filter((id: string) => !published.includes(id));
    const phantom = published.filter((id: string) => !declared.includes(id));
    if (missing.length > 0 || phantom.length > 0) {
      errors.push(
        `[semantic] ComponentId <-> components.json parity violated: missing=[${missing.join(', ')}] phantom=[${phantom.join(', ')}]`
      );
    }
  }

  validateModifiers(doc: any, patchVocabDoc?: any): ValidationResult {
    return this.validateEntryCatalog(doc, 'modifiers', 'modifiers', patchVocabDoc);
  }

  private validateEntryCatalog(
    doc: any,
    schemaName: string,
    arrayKey: 'components' | 'modifiers',
    patchVocabDoc?: any
  ): ValidationResult {
    const errors: string[] = [];

    const valid = this.ajv.validate(schemaName, doc);
    if (!valid && this.ajv.errors) {
      for (const err of this.ajv.errors) {
        errors.push(`[schema] ${schemaName}${err.instancePath}: ${err.message}`);
      }
    }

    this.checkMajorVersion(doc.schemaVersion, schemaName, errors);

    const validPatchFields = patchVocabDoc
      ? new Set(patchVocabDoc.fields.map((f: any) => f.name))
      : new Set([
          'surface', 'content', 'border', 'radius', 'typography',
          'padding', 'gap', 'depth'
        ]);

    const validExtraFamilies = patchVocabDoc
      ? new Map(patchVocabDoc.extraFamilies.map((ef: any) => [ef.family, new Set(ef.fields.map((f: any) => f.name))]))
      : new Map([]);

    const validTokenPaths: Set<string> | null = patchVocabDoc
      ? new Set((patchVocabDoc.pathTypes || []).flatMap((pt: any) => pt.ladder || []))
      : null;

    const entries = doc[arrayKey];
    if (Array.isArray(entries)) {
      for (const comp of entries) {
        this.validateComponentSemantic(comp, validPatchFields, validExtraFamilies as any, validTokenPaths, errors);
      }
    }

    return { ok: errors.length === 0, errors };
  }

  private validateComponentSemantic(
    comp: any,
    validPatchFields: Set<string>,
    extraFamilyFields: Map<string, Set<string>>,
    validTokenPaths: Set<string> | null,
    errors: string[]
  ) {
    const id = comp.id || 'unknown';

    // 1. Summary
    if (!comp.summary || typeof comp.summary !== 'string' || comp.summary.trim() === '') {
      errors.push(`[semantic] ${id}: Component must have a non-empty KDoc summary`);
    }

    // 2. Lifecycle
    if (comp.lifecycle) {
      if (comp.lifecycle.status === 'deprecated' && !comp.lifecycle.deprecatedIn) {
        errors.push(`[semantic] ${id}: Lifecycle 'deprecated' status requires 'deprecatedIn' version`);
      }
      if (comp.lifecycle.status === 'discontinued' && !comp.lifecycle.discontinuedIn) {
        errors.push(`[semantic] ${id}: Lifecycle 'discontinued' status requires 'discontinuedIn' version`);
      }
      if (comp.lifecycle.status === 'stable') {
        if (!comp.accessibility?.report) {
          errors.push(`[semantic] ${id}: Lifecycle 'stable' status requires accessibility.report`);
        }
      }
    }

    // 3. Anatomy bounds keys must be part ids
    if (comp.overview?.anatomy) {
      const partIds = new Set((comp.overview.anatomy.parts || []).map((p: any) => p.id));
      if (comp.overview.anatomy.bounds) {
        for (const boundKey of Object.keys(comp.overview.anatomy.bounds)) {
          if (!partIds.has(boundKey)) {
            errors.push(
              `[semantic] ${id}: Anatomy bounds key '${boundKey}' does not match any declared part id (${Array.from(partIds).join(', ')})`
            );
          }
        }
      }
    }

    // 4. Matrix variant and state ids
    const variantIds = new Set((comp.overview?.variants || []).map((v: any) => v.id));
    const stateIds = new Set((comp.overview?.states || []).map((s: any) => s.id));

    if (comp.overrides?.matrix) {
      for (const entry of comp.overrides.matrix) {
        if (entry.variant !== '*' && !variantIds.has(entry.variant)) {
          errors.push(
            `[semantic] ${id}: Matrix variant '${entry.variant}' does not exist in component variants (${Array.from(variantIds).join(', ')})`
          );
        }
        if (entry.state !== '*' && !stateIds.has(entry.state)) {
          errors.push(
            `[semantic] ${id}: Matrix state '${entry.state}' does not exist in component states (${Array.from(stateIds).join(', ')})`
          );
        }
      }
    }

    // 5. Gallery references
    if (comp.overview?.gallery) {
      for (const item of comp.overview.gallery) {
        if (!variantIds.has(item.variant)) {
          errors.push(
            `[semantic] ${id}: Gallery entry references non-existent variant '${item.variant}'`
          );
        }
        if (!stateIds.has(item.state)) {
          errors.push(
            `[semantic] ${id}: Gallery entry references non-existent state '${item.state}'`
          );
        }
      }
    }

    // 6. Overrides fields existence in vocabulary
    if (comp.overrides?.fields) {
      for (const field of comp.overrides.fields) {
        if (!validPatchFields.has(field)) {
          errors.push(
            `[semantic] ${id}: Override field '${field}' does not exist in patch-vocabulary.json`
          );
        }
      }
    }

    if (comp.overrides?.extraFamily) {
      if (!extraFamilyFields.has(comp.overrides.extraFamily)) {
        errors.push(
          `[semantic] ${id}: Override extraFamily '${comp.overrides.extraFamily}' is not recognized`
        );
      }
    }

    // 7. Design-token usage must reference generated token paths
    if (validTokenPaths && comp.overview?.tokens) {
      for (const token of comp.overview.tokens) {
        if (!validTokenPaths.has(token.path)) {
          errors.push(
            `[semantic] ${id}: Token usage path '${token.path}' does not exist in patch-vocabulary.json token paths`
          );
        }
      }
    }
  }

  private checkMajorVersion(version: string | undefined, docName: string, errors: string[]) {
    if (!version || typeof version !== 'string') {
      errors.push(`[version] ${docName}: Missing schemaVersion`);
      return;
    }
    const major = version.split('.')[0];
    if (major !== '0') {
      errors.push(
        `[version] ${docName}: Unsupported major schemaVersion '${version}' (expected 0.x.x)`
      );
    }
  }

  private parseSimpleYaml(yamlStr: string): any {
    const result: any = {};
    const lines = yamlStr.split(/\r?\n/);
    let currentKey = '';
    let currentArray: string[] | null = null;
    let currentObject: any = null;
    let inSubKey = '';

    for (let line of lines) {
      const trimmed = line.trim();
      if (!trimmed || trimmed.startsWith('#')) continue;

      if (line.startsWith('  ') && currentObject) {
        const subTrimmed = line.trim();
        if (subTrimmed.endsWith(':')) {
          inSubKey = subTrimmed.slice(0, -1).trim();
          currentObject[inSubKey] = [];
        } else if (subTrimmed.startsWith('- ') && inSubKey) {
          const val = subTrimmed.slice(2).replace(/^["']|["']$/g, '');
          currentObject[inSubKey].push(val);
        }
        continue;
      }

      if (trimmed.endsWith(':')) {
        currentKey = trimmed.slice(0, -1).trim();
        currentArray = null;
        currentObject = {};
        result[currentKey] = currentObject;
      } else if (trimmed.includes(':')) {
        const colonIdx = trimmed.indexOf(':');
        const key = trimmed.slice(0, colonIdx).trim();
        const value = trimmed.slice(colonIdx + 1).trim().replace(/^["']|["']$/g, '');
        result[key] = value;
        currentKey = '';
      }
    }
    return result;
  }
}
