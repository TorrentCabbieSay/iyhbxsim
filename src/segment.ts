// Finds lettering on a page before OCR. Screentone and line art make whole-page OCR
// collapse, so we keep only "ink islands" that sit fully inside a light area (a speech
// bubble, caption box or blank background) and discard everything else.

import type { Box } from "./bubbles";

const LIGHT_THRESHOLD = 185;

export interface Segmentation {
  width: number;
  height: number;
  /** 1 where a pixel belongs to lettering. */
  ink: Uint8Array;
  /** Id of the surrounding light area for each lettering pixel, -1 elsewhere. */
  owner: Int32Array;
  /** Number of letter-sized islands found. */
  letters: number;
}

interface Component {
  light: boolean;
  area: number;
  x0: number;
  y0: number;
  x1: number;
  y1: number;
  /** For dark components: the light component enclosing it, -1 unknown, -2 not enclosed. */
  parent: number;
  keep: boolean;
}

export function segmentText(gray: ArrayLike<number>, width: number, height: number): Segmentation {
  const n = width * height;
  const labels = new Int32Array(n).fill(-1);
  const comps: Component[] = [];
  const stack = new Int32Array(n);

  // Label connected components: 4-connected light areas, 8-connected ink so strokes hold together.
  for (let start = 0; start < n; start++) {
    if (labels[start] !== -1) continue;
    const light = gray[start] >= LIGHT_THRESHOLD;
    const id = comps.length;
    const comp: Component = { light, area: 0, x0: width, y0: height, x1: 0, y1: 0, parent: -1, keep: false };
    let top = 0;
    stack[top++] = start;
    labels[start] = id;
    while (top > 0) {
      const p = stack[--top];
      const x = p % width;
      const y = (p - x) / width;
      comp.area++;
      if (x < comp.x0) comp.x0 = x;
      if (x > comp.x1) comp.x1 = x;
      if (y < comp.y0) comp.y0 = y;
      if (y > comp.y1) comp.y1 = y;
      if (!light && (x === 0 || y === 0 || x === width - 1 || y === height - 1)) comp.parent = -2;
      for (let dy = -1; dy <= 1; dy++) {
        for (let dx = -1; dx <= 1; dx++) {
          if ((dx === 0 && dy === 0) || (light && dx !== 0 && dy !== 0)) continue;
          const nx = x + dx;
          const ny = y + dy;
          if (nx < 0 || ny < 0 || nx >= width || ny >= height) continue;
          const q = ny * width + nx;
          if (labels[q] === -1 && gray[q] >= LIGHT_THRESHOLD === light) {
            labels[q] = id;
            stack[top++] = q;
          }
        }
      }
    }
    comps.push(comp);
  }

  // An ink island is enclosed when exactly one sizeable light area touches it. Small light
  // areas are ignored so the holes inside letters like O and A do not count.
  const minAreaAround = n * 0.0015;
  for (let p = 0; p < n; p++) {
    const comp = comps[labels[p]];
    if (comp.light || comp.parent === -2) continue;
    const x = p % width;
    for (const q of [p - width, p + width, x > 0 ? p - 1 : -1, x < width - 1 ? p + 1 : -1]) {
      if (q < 0 || q >= n) continue;
      const neighbour = labels[q];
      if (!comps[neighbour].light || comps[neighbour].area < minAreaAround) continue;
      if (comp.parent === -1) comp.parent = neighbour;
      else if (comp.parent !== neighbour) comp.parent = -2;
    }
  }

  // Letter-sized islands are kept. Specks (screentone, paper grain) are kept only right next
  // to a letter, where they are punctuation or the dot of an i.
  const longEdge = Math.max(width, height);
  const minLetterArea = Math.max(4, 12 * (longEdge / 1200) ** 2);
  const maxLetterSize = longEdge * 0.15;
  const nearLetter = new Uint8Array(n);
  const specks: Component[] = [];
  let letters = 0;
  for (const comp of comps) {
    if (comp.light || comp.parent < 0) continue;
    const w = comp.x1 - comp.x0 + 1;
    const h = comp.y1 - comp.y0 + 1;
    if (w > maxLetterSize || h > maxLetterSize) continue; // a drawing, not a letter
    if (comp.area < minLetterArea) {
      specks.push(comp);
      continue;
    }
    comp.keep = true;
    letters++;
    const reach = Math.round(Math.max(w, h) * 0.6);
    const yEnd = Math.min(height - 1, comp.y1 + reach);
    const xStart = Math.max(0, comp.x0 - reach);
    const xEnd = Math.min(width - 1, comp.x1 + reach);
    for (let y = Math.max(0, comp.y0 - reach); y <= yEnd; y++) {
      nearLetter.fill(1, y * width + xStart, y * width + xEnd + 1);
    }
  }
  for (const speck of specks) {
    const centre = ((speck.y0 + speck.y1) >> 1) * width + ((speck.x0 + speck.x1) >> 1);
    speck.keep = nearLetter[centre] === 1;
  }

  const ink = new Uint8Array(n);
  const owner = new Int32Array(n).fill(-1);
  for (let p = 0; p < n; p++) {
    const comp = comps[labels[p]];
    if (comp.keep) {
      ink[p] = 1;
      owner[p] = comp.parent;
    }
  }
  return { width, height, ink, owner, letters };
}

/** The light area holding most of the lettering inside a box, or undefined when there is none. */
export function regionInBox(seg: Segmentation, box: Box): number | undefined {
  const votes = new Map<number, number>();
  const x1 = Math.min(seg.width, Math.ceil(box.x1));
  const y1 = Math.min(seg.height, Math.ceil(box.y1));
  for (let y = Math.max(0, Math.floor(box.y0)); y < y1; y++) {
    for (let x = Math.max(0, Math.floor(box.x0)); x < x1; x++) {
      const id = seg.owner[y * seg.width + x];
      if (id !== -1) votes.set(id, (votes.get(id) ?? 0) + 1);
    }
  }
  let best: number | undefined;
  for (const [id, count] of votes) if (best === undefined || count > votes.get(best)!) best = id;
  return best;
}
