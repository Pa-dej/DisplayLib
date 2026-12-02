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
  <div v-for="(axis, i) in axes" :key="axis" class="field">
    <label>{{ label }} {{ axis }}<slot name="label" :index="i" /></label>
    <div class="row">
      <input type="range" class="grow" :min="-limit" :max="limit" step="1"
        :aria-label="label + ' ' + axis" :value="modelValue[i]"
        @pointerdown="snapshot()" @focus="snapshot()" @input="setAngle(i, $event)" />
      <output>{{ Math.round(modelValue[i] * 100) / 100 }}{{ unit }}</output>
    </div>
  </div>
</template>

<style scoped>
output { min-width: 62px; text-align: right; font-variant-numeric: tabular-nums; }
</style>
