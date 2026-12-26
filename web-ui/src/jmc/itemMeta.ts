import type { Widget } from '../model/screen';
import { parseJmcValue, type JmcTable } from './parser';

// Разделяем только верхний уровень. Типизированные числа и содержимое SNBT остаются строкой.
function rawComponents(source: string) {
  const text = source.trim();
  const wrapped = text.startsWith('[');
  if (wrapped && !text.endsWith(']')) throw new Error('Не закрыта скобка ]');
  const body = wrapped ? text.slice(1, -1) : text;
  const fields: { name: string; value: string; raw: string }[] = [];
  const stack: string[] = [];
  let quote = '', start = 0;
  for (let i = 0; i <= body.length; i++) {
    const ch = body[i];
    if (quote) {
      if (ch === '\\') i++;
      else if (ch === quote) quote = '';
    } else if (ch === '"' || ch === "'") quote = ch;
    else if (ch === '[' || ch === '{' || ch === '(') stack.push(ch === '[' ? ']' : ch === '{' ? '}' : ')');
    else if (ch === ']' || ch === '}' || ch === ')') {
      if (stack.pop() !== ch) throw new Error('Лишняя скобка ' + ch);
    } else if (!stack.length && (ch === ',' || i === body.length)) {
      const raw = body.slice(start, i);
      const part = raw.trim();
      start = i + 1;
      if (!part && i === body.length) continue;
      const match = /^(!?)([\w./:-]+)\s*(?:=\s*([\s\S]+))?$/.exec(part);
      if (!match || Boolean(match[1]) === Boolean(match[3])) throw new Error('Ожидается компонент=значение или !компонент');
      fields.push({ name: match[2], value: match[3] ?? '', raw });
    }
  }
  if (quote || stack.length) throw new Error('Не закрыта кавычка или скобка ' + (quote || stack.at(-1)));
  return fields;
}

export function parseItemMeta(text: string): Widget['meta'] {
  const source = text.trim();
  if (!source) return null;
  if (source.startsWith('{')) {
    const value = parseJmcValue(source);
    if (!value || typeof value !== 'object' || Array.isArray(value)) throw new Error('Ожидается таблица { ключ: значение }');
    return value;
  }
  rawComponents(source);
  return source;
}

const GLINT = 'enchantment_glint_override';
const isGlint = (key: string) => key === GLINT || key === 'minecraft:' + GLINT;

function components(meta: Widget['meta']): JmcTable {
  if (typeof meta !== 'string') return meta ?? {};
  return Object.fromEntries(rawComponents(meta).map(({ name, value }) => [name, value]));
}

export function glintOverride(meta: Widget['meta']): boolean | null {
  const fields = components(meta);
  const value = fields['minecraft:' + GLINT] ?? fields[GLINT];
  return value == null || value === '' ? null : /^(true|1b?)$/i.test(String(value));
}

export function withGlint(meta: Widget['meta'], enabled: boolean | null): Widget['meta'] {
  if (typeof meta === 'string') {
    const fields = rawComponents(meta);
    const existing = fields.find(field => isGlint(field.name));
    const parts = fields.filter(field => !isGlint(field.name)).map(field => field.raw);
    if (enabled != null) parts.push((existing?.name ?? GLINT) + '=' + enabled);
    if (!parts.length) return null;
    const body = parts.join(',').trim();
    return meta.trim().startsWith('[') ? '[' + body + ']' : body;
  }
  const fields = { ...meta };
  const name = Object.keys(fields).find(isGlint) ?? GLINT;
  delete fields[GLINT];
  delete fields['minecraft:' + GLINT];
  if (enabled != null) fields[name] = enabled;
  return Object.keys(fields).length ? fields : null;
}

export function itemPreview(material: string, meta: Widget['meta']) {
  let fields: JmcTable = {};
  try { fields = components(meta); } catch { /* Не блокируем просмотр импортированного предмета. */ }
  const get = (key: string) => fields['minecraft:' + key] ?? fields[key];
  const model = String(get('item_model') ?? '').replace(/^['"]|['"]$/g, '');
  const cmd = get('custom_model_data');
  const floats = cmd && typeof cmd === 'object' && !Array.isArray(cmd) ? cmd.floats : null;
  const first = Array.isArray(floats) ? Number(floats[0])
    : Number(/['"]?floats['"]?\s*:\s*\[\s*([+-]?[\d.eE]+)/.exec(String(cmd))?.[1]);
  const base = material.toLowerCase().replace(/^minecraft:/, '');
  const item = model && model.startsWith('minecraft:') ? model.slice(10) : base;
  const texture = model === 'nexo:northern_axe' ? 'northern_axe'
    : (!model || model === 'minecraft:netherite_axe') && item === 'netherite_axe' && first >= 1001 && first < 1002
      ? 'ember_axe' : item;
  const levels = get('enchantments');
  const glint = glintOverride(fields) ?? (typeof levels === 'string' ? Boolean(levels && !/^\{\s*\}$/.test(levels))
    : Boolean(levels && typeof levels === 'object' && Object.keys(levels).length));
  return { texture, glint };
}
