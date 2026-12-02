<script setup lang="ts">
import type { Vec3 } from '../../model/screen';
import { snapshot } from '../../store';

const props = withDefaults(defineProps<{ modelValue: Vec3; label: string; limit?: number; unit?: string }>(), {
  limit: 180, unit: '°',
});
const emit = defineEmits<{ 'update:modelValue': [Vec3, number] }>();
const axes = ['X', 'Y', 'Z'] as const;

function setAngle(index: number, event: Event) {
  const angle = (event.target as HTMLInputElement).valueAsNumber;
  if (!Number.isFinite(angle)) return;
  const angles: Vec3 = [...props.modelValue];
  angles[index] = angle;
  emit('update:modelValue', angles, index);
}
</script>

<template>
  <div v-for="(axis, i) in axes" :key="axis" class="field rotation-field">
    <label>{{ label }} {{ axis }}<slot name="label" :index="i" /></label>
    <div class="rotation-controls">
      <input type="range" :min="-limit" :max="limit" step="1"
        :aria-label="label + ' ' + axis" :value="modelValue[i]"
        @pointerdown="snapshot()" @focus="snapshot()" @input="setAngle(i, $event)" />
      <output>{{ Math.round(modelValue[i] * 100) / 100 }}{{ unit }}</output>
    </div>
  </div>
</template>

<style scoped>
.rotation-field { grid-template-columns: min(112px, 35%) minmax(0, 1fr); }
.rotation-controls {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 8ch;
  align-items: center;
  gap: 8px;
  padding-inline-end: 8px;
}
input[type=range] { width: 100%; min-width: 0; margin-inline: 0; }
output { text-align: end; font-variant-numeric: tabular-nums; white-space: nowrap; }
</style>
