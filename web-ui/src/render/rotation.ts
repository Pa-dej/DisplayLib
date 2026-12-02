import { Euler, Quaternion, MathUtils } from 'three';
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
