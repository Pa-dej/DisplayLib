<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import type { Widget } from '../../model/screen';
import { glintOverride, parseItemMeta, withGlint } from '../../jmc/itemMeta';
import { writeMeta } from '../../jmc/writer';
import { snapshot, touch } from '../../store';

const props = defineProps<{ widget: Widget }>();
const draft = ref('');
const error = ref('');
const modes = [
  { label: 'Авто', value: null, hint: 'Использовать обычный блеск предмета' },
  { label: 'Включён', value: true, hint: 'Показывать блеск даже без зачарований' },
  { label: 'Выключен', value: false, hint: 'Скрыть блеск, сохранив зачарования' },
];
const glint = computed(() => {
  try { return glintOverride(props.widget.meta); }
  catch { return undefined; }
});
function setGlint(value: boolean | null) {
  if (glint.value === value || glint.value === undefined || error.value) return;
  const meta = withGlint(props.widget.meta, value);
  snapshot();
  props.widget.meta = meta;
  touch();
}
const examples = [
  ['Зачарование', '{ enchantments: { lure: 3 } }'],
  ['Модель 1001', '{ custom_model_data: { floats: [1001] } }'],
  ['Nexo', '{\n  item_model: "nexo:northern_axe",\n  custom_data: { PublicBukkitValues: { "nexo:id": "northern_axe" } }\n}'],
  ['SNBT', '[unbreakable={},custom_data={level:1b,scale:5.0f}]'],
];

function reset() {
  const meta = props.widget.meta;
  draft.value = meta == null ? '' : typeof meta === 'string' ? meta : writeMeta(meta);
  error.value = '';
}
let editing = false;
watch(() => props.widget.meta, () => { if (!editing) reset(); }, { immediate: true, flush: 'sync' });
function update(text: string) {
  draft.value = text;
  try {
    const value = parseItemMeta(text);
    error.value = '';
    editing = true;
    props.widget.meta = value;
    touch();
  } catch (e) {
    error.value = e instanceof Error ? e.message : String(e);
  } finally { editing = false; }
}
</script>

<template>
  <div class="field stack glint" role="group" aria-label="Блеск зачарований">
    <span>Блеск зачарований</span>
    <div class="modes">
      <button v-for="mode in modes" :key="mode.label" class="btn sm" type="button"
        :aria-pressed="glint === mode.value" :title="mode.hint"
        :disabled="!!error || glint === undefined" @click="setGlint(mode.value)">{{ mode.label }}</button>
    </div>
    <div v-if="glint === undefined" class="hint">Проверьте синтаксис SNBT в поле метаданных.</div>
  </div>
  <div class="field stack meta">
    <div class="row">
      <label for="item-meta" class="grow">Метаданные <code>meta</code></label>
      <button v-if="error" class="btn sm" @click="reset">Вернуть</button>
      <button v-else-if="draft" class="btn sm" @click="snapshot(); update('')">Очистить</button>
    </div>
    <textarea id="item-meta" :value="draft" :rows="Math.min(14, Math.max(3, draft.split('\n').length + 1))"
      spellcheck="false" :aria-invalid="!!error" placeholder="{ enchantments: { lure: 3 } }"
      @focus="snapshot()" @input="update(($event.target as HTMLTextAreaElement).value)" />
    <div v-if="error" role="alert">{{ error }}. Для экспорта сохранено последнее корректное значение.</div>
    <div v-else class="hint">Таблица JMC или компоненты [ключ=значение] без внешних кавычек.</div>
    <div v-if="!draft" class="btn-group">
      <button v-for="[name, example] in examples" :key="name" class="btn sm" :title="example"
        @click="snapshot(); update(example)">{{ name }}</button>
    </div>
  </div>
</template>

<style scoped>
.glint { margin-top: 10px; font-size: 12.5px; color: var(--vp-c-text-2); }
.modes { display: grid; grid-template-columns: repeat(3, 1fr); gap: 3px; padding: 3px; background: var(--vp-c-bg-alt); border-radius: 8px; }
.modes .btn { padding: 0 4px; justify-content: center; background: transparent; border-color: transparent; }
.modes .btn[aria-pressed=true] { color: var(--vp-c-brand-1); background: var(--vp-c-brand-soft); border-color: var(--vp-c-brand-1); }
.meta { margin: 10px 0; gap: 6px; min-width: 0; }
.meta label { font-size: 12.5px; }
.meta code { color: var(--vp-c-text-3); }
textarea[aria-invalid=true] { border-color: var(--vp-c-danger-1); }
[role=alert] { color: var(--vp-c-danger-1); font-size: 12px; overflow-wrap: anywhere; }
</style>
