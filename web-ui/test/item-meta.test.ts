import { describe, expect, it } from 'vitest';
import { glintOverride, itemPreview, parseItemMeta, withGlint } from '../src/jmc/itemMeta';
import { parseJmc, type JmcTable } from '../src/jmc/parser';
import { tableToScreen } from '../src/jmc/toModel';
import { screenToJmc } from '../src/jmc/writer';

function read(source: string) {
  return tableToScreen(parseJmc(source) as JmcTable, 'shop.jmc').screen;
}

describe('метаданные ITEM_BUTTON', () => {
  it('убирает meta после возврата обычного предмета в Авто', () => {
    const on = withGlint(null, true);
    expect(on).toEqual({ enchantment_glint_override: true });
    expect(itemPreview('DIAMOND', on).glint).toBe(true);
    expect(withGlint(on, null)).toBeNull();
  });

  it('сохраняет зачарования и ключ с пространством имён', () => {
    const original = { enchantments: { lure: 3 }, 'minecraft:enchantment_glint_override': true };
    const off = withGlint(original, false);
    expect(off).toEqual({ ...original, 'minecraft:enchantment_glint_override': false });
    expect(itemPreview('DIAMOND', off).glint).toBe(false);
    const auto = withGlint(off, null);
    expect(auto).toEqual({ enchantments: { lure: 3 } });
    expect(itemPreview('DIAMOND', auto).glint).toBe(true);
    expect(glintOverride(original)).toBe(true);
  });

  it('меняет только верхний уровень в SNBT и сохраняет типы после экспорта', () => {
    const data = "custom_data={enchantment_glint_override:1b,Name:'a,b]',scale:5.0f},!damage";
    const raw = '[' + data + ',minecraft:enchantment_glint_override=0b]';
    expect(glintOverride(raw)).toBe(false);
    const screen = read('dyn widgets = [{material:"DIAMOND"}];');
    screen.widgets[0].meta = withGlint(raw, true);
    const meta = read(screenToJmc(screen)).widgets[0].meta;
    expect(meta).toBe('[' + data + ',minecraft:enchantment_glint_override=true]');
    expect(withGlint(meta, null)).toBe('[' + data + ']');
    expect(withGlint('!enchantment_glint_override', false)).toBe('enchantment_glint_override=false');
  });

  it('сохраняет регистр ключей, точность, пустые таблицы и списки', () => {
    const screen = read('dyn widgets = [{ material: "DIAMOND" }, { material: "STRING" }];');
    const meta = parseItemMeta(`{
      "minecraft:item_model": "nexo:northern_axe", enchantments: { lure: 3 },
      custom_data: { PublicBukkitValues: { "nexo:id": "Axe_01" }, value: 0.12345678 },
      unbreakable: {}, lore: [{ text: "Топор", bold: true }], tags: []
    }`);
    screen.widgets[0].meta = meta;
    const result = read(screenToJmc(screen));
    expect(result.widgets[0].meta).toEqual(meta);
    expect(result.widgets[1].meta).toBeNull();
    expect(itemPreview('DIAMOND', meta)).toEqual({ texture: 'northern_axe', glint: true });
    screen.widgets[0].meta = parseItemMeta(' ');
    expect(screenToJmc(screen)).not.toContain('meta:');
  });

  it('переносит встроенные компоненты из material в meta без изменения SNBT', () => {
    const patch = `[!damage,custom_data={Name:'a,b]',b:1b,ids:[I;1,2]},minecraft:custom_model_data={floats:[1001.0f]}]`;
    const screen = read(`dyn widgets = [{material: "minecraft:netherite_axe${patch}"}];`);
    const item = read(screenToJmc(screen)).widgets[0];
    expect(item.material).toBe('NETHERITE_AXE');
    expect(item.meta).toBe(patch);
    expect(parseItemMeta(patch)).toBe(patch);
    expect(itemPreview(item.material, patch).texture).toBe('ember_axe');
    expect(itemPreview(item.material, { custom_model_data: { floats: [1001] } }).texture).toBe('ember_axe');
    expect(itemPreview(item.material, { enchantments: { lure: 3 }, enchantment_glint_override: false }).glint).toBe(false);
  });

  it.each(['{ a: }', '{a:1} text', '[item_model=]', '[custom_data={a:1]', '[custom_data={a:"abc}]'])(
    'отклоняет незавершённый ввод %s', text => expect(() => parseItemMeta(text)).toThrow(),
  );
});
