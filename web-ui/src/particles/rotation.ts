import { MathUtils, Quaternion } from 'three';
import type { Vec3 } from '../model/screen';
import { rotationAngles, rotationAxis, rotationQuaternion } from '../render/rotation';
import type { Animation, AxisRanges, Range } from './model';

const Z: Vec3 = [0, 0, 1];
export const meanRange = ([min, max]: Range) => (min + max) / 2;

/** Углы для слайдеров, включая ориентацию из старого формата axis + rotation. */
export function rotationRanges(animation: Animation, key: 'rotation' | 'spin'): AxisRanges {
  const value = animation[key];
  if (value.length === 3) return value;
  const axis = rotationAxis(animation.axis, Z);
  const components = axis.toArray();
  if (key === 'rotation' && components.filter((v) => v !== 0).length > 1) {
    const angles = rotationAngles(new Quaternion().setFromAxisAngle(axis, MathUtils.degToRad(meanRange(value))));
    return angles.map((angle) => [angle, angle]) as AxisRanges;
  }
  return components.map((v) => v >= 0 ? [value[0] * v, value[1] * v] : [value[1] * v, value[0] * v]) as AxisRanges;
}

export function sampleRotation(animation: Animation, sample: (range: Range) => number) {
  const { rotation, spin } = animation;
  const axis = rotationAxis(animation.axis, Z);
  const initial = rotation.length === 3
    ? rotationQuaternion([sample(rotation[0]), sample(rotation[1]), sample(rotation[2])])
    : new Quaternion().setFromAxisAngle(axis, MathUtils.degToRad(sample(rotation)));
  if (spin.length === 2) {
    const speed = sample(spin);
    return {
      initial, speedBound: Math.abs(speed),
      at: (age: number) => speed ? new Quaternion().setFromAxisAngle(axis, MathUtils.degToRad(speed * age)).multiply(initial) : initial,
    };
  }
  const rates = [sample(spin[0]), sample(spin[1]), sample(spin[2])] as const;
  const speedBound = Math.abs(rates[0]) + Math.abs(rates[1]) + Math.abs(rates[2]);
  return {
    initial, speedBound,
    at: (age: number) => speedBound ? rotationQuaternion([rates[0] * age, rates[1] * age, rates[2] * age]).multiply(initial) : initial,
  };
}
