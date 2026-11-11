// One request per process. Reuse the editor's parser and load model so MCP reports match the UI.
import { readFileSync } from 'node:fs';
import { parseJmc } from '../../web-ui/src/jmc/parser';
import { tableToScreen } from '../../web-ui/src/jmc/toModel';
import { screenToJmc } from '../../web-ui/src/jmc/writer';
import { tableToEffect, effectToJmc, validateEffect } from '../../web-ui/src/particles/io';
import { scanScript } from '../../web-ui/src/jmp/scan';
import { lintScreen } from '../../web-ui/src/lint';
import { screenLoad } from '../../web-ui/src/load/screens';
import { particleLoad } from '../../web-ui/src/load/particles';
import { CANDIDATES, impactOf } from '../../web-ui/src/load/impacts';

type Request = {
  kind: 'screen' | 'particle';
  id: string;
  content: string;
  scriptText?: string;
  screenIds?: string[];
  players?: number;
  launches?: number;
  includeImpacts?: boolean;
};

function analyze(req: Request) {
  const table = parseJmc(req.content);
  if (!table || typeof table !== 'object' || Array.isArray(table)) {
    throw new Error('Expected top-level variables or return { ... }');
  }
  const assumptions = {
    players: Math.max(1, Math.min(500, Math.floor(req.players ?? 10))),
    launches: Math.max(1, Math.min(100, Math.floor(req.launches ?? 1))),
  };
  if (req.kind === 'screen') {
    const { screen, warnings } = tableToScreen(table, `${req.id}.jmc`);
    const script = req.scriptText == null ? null : scanScript(req.scriptText);
    const ids = req.screenIds ?? [screen.id];
    return {
      kind: req.kind, id: screen.id, raw: table, model: screen,
      diagnostics: [
        ...warnings.map((text) => ({ level: 'warn', text })),
        ...lintScreen(screen, script, ids),
      ],
      load: screenLoad(screen, script, req.scriptText ?? '', ids, assumptions),
      canonicalPreview: screenToJmc(screen),
      canonicalWarning: 'Preview only: canonical rewrite drops comments, expressions and unknown fields. Keep the original text for edits.',
      assumptions,
    };
  }
  const { effect, errors } = tableToEffect(table, req.id);
  const diagnostics = [
    ...errors.map((text) => ({ level: 'error', text })),
    ...validateEffect(effect).map((text) => ({ level: 'error', text })),
  ];
  const load = diagnostics.length ? null : particleLoad(effect, assumptions);
  const impacts = req.includeImpacts && load
    ? CANDIDATES.filter((candidate) => candidate.when(effect))
      .map((candidate) => impactOf(candidate, effect, load, assumptions))
      .filter((impact) => impact != null)
      .sort((a, b) => b.drop - a.drop)
    : [];
  return {
    kind: req.kind, id: effect.id, raw: table, model: effect,
    diagnostics, load, impacts,
    canonicalPreview: effectToJmc(effect),
    canonicalWarning: 'Preview only: canonical rewrite drops comments, expressions and unknown fields. Keep the original text for edits.',
    assumptions,
  };
}

try {
  const req = JSON.parse(readFileSync(0, 'utf8')) as Request;
  process.stdout.write(JSON.stringify({ ok: true, result: analyze(req) }));
} catch (error) {
  process.stdout.write(JSON.stringify({ ok: false, error: String(error) }));
  process.exitCode = 1;
}
