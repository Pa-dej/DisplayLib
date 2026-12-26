// Спрайты предметов: web-ui/css-blocks-and-entities (icons-minecraft-268) -> src/items.json.
import itemsJson from '../items.json';
import * as THREE from 'three';
import ember from '../../../resourcepack/assets/displaylib/textures/item/ember_axe.png';
import northern from '../../../resourcepack/assets/displaylib/textures/item/northern_axe.png';

interface ItemsFile { cell: number; sheet: string; items: Record<string, { x: number; y: number; label: string }> }
const DATA = itemsJson as ItemsFile;

export const ITEM_NAMES: string[] = Object.keys(DATA.items).sort();
export function itemLabel(name: string): string { return DATA.items[name.toLowerCase()]?.label ?? name; }
export function hasItem(material: string): boolean { return !!DATA.items[material.toLowerCase()]; }

let sheet: HTMLImageElement | null = null;
let loading: Promise<HTMLImageElement | null> | null = null;

export function loadSheet(): Promise<HTMLImageElement | null> {
  if (sheet) return Promise.resolve(sheet);
  if (!loading) {
    loading = new Promise((resolve) => {
      const img = new Image();
      img.onload = () => { sheet = img; resolve(img); };
      img.onerror = () => resolve(null);
      img.src = DATA.sheet;
    });
  }
  return loading;
}

const texCache = new Map<string, THREE.CanvasTexture>();
const demo = new Map<string, HTMLImageElement>();

export async function loadDemoItems() {
  await Promise.all(Object.entries({ ember_axe: ember, northern_axe: northern }).map(async ([key, url]) => {
    const image = new Image();
    image.src = url;
    try { await image.decode(); demo.set(key, image); } catch { /* Оставляем доступным обычный атлас. */ }
  }));
}

/** Текстура 32x32 предмета по имени Material (регистр не важен); null - нет такого спрайта. */
export function itemTexture(material: string, glint = false): THREE.CanvasTexture | null {
  const name = material.toLowerCase();
  const key = name + (glint ? ':glint' : '');
  const e = DATA.items[name];
  const custom = demo.get(name);
  if (!custom && (!e || !sheet)) return null;
  let t = texCache.get(key);
  if (t) return t;
  const c = document.createElement('canvas');
  c.width = DATA.cell; c.height = DATA.cell;
  const ctx = c.getContext('2d')!;
  ctx.imageSmoothingEnabled = false;
  if (custom) ctx.drawImage(custom, 0, 0, DATA.cell, DATA.cell);
  else ctx.drawImage(sheet!, e.x, e.y, DATA.cell, DATA.cell, 0, 0, DATA.cell, DATA.cell);
  if (glint) {
    ctx.globalCompositeOperation = 'source-atop';
    const sheen = ctx.createLinearGradient(0, 0, DATA.cell, DATA.cell);
    for (let i = 0; i <= 8; i++) sheen.addColorStop(i / 8, i % 2 ? '#dcacff80' : '#8243df22');
    ctx.fillStyle = sheen;
    ctx.fillRect(0, 0, DATA.cell, DATA.cell);
  }
  t = new THREE.CanvasTexture(c);
  t.magFilter = THREE.NearestFilter;
  t.minFilter = THREE.NearestFilter;
  t.colorSpace = THREE.SRGBColorSpace;
  texCache.set(key, t);
  return t;
}
