import { Euler, Quaternion, MathUtils, Vector3 } from 'three';
import type { Vec3 } from '../model/screen';

/** Углы [x, y, z] в градусах. Вращения применяются к вектору в порядке X → Y → Z. */
export function rotationQuaternion(angles: Vec3): Quaternion {
  const rad = MathUtils.degToRad;
  return new Quaternion().setFromEuler(new Euler(rad(angles[0]), rad(angles[1]), rad(angles[2]), 'ZYX'));
}

export function rotationAngles(q: Quaternion): Vec3 {
  const { x, y, z } = new Euler().setFromQuaternion(q, 'ZYX');
  return [MathUtils.radToDeg(x), MathUtils.radToDeg(y), MathUtils.radToDeg(z)];
}

export function rotationAxis(axis: Vec3, fallback: Vec3): Vector3 {
  const length = Math.hypot(...axis);
  return length > 0 && Number.isFinite(length)
    ? new Vector3(axis[0] / length, axis[1] / length, axis[2] / length)
    : new Vector3(...fallback);
}
