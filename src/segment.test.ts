import { describe, expect, it } from "vitest";
import { regionInBox, segmentText } from "./segment";

const W = 400;
const H = 300;

function page(draw: (fill: (x: number, y: number, w: number, h: number, value: number) => void) => void) {
  const gray = new Uint8Array(W * H).fill(255);
  draw((x, y, w, h, value) => {
    for (let yy = y; yy < y + h; yy++) gray.fill(value, yy * W + x, yy * W + x + w);
  });
  return gray;
}

describe("segmentText", () => {
  const gray = page((fill) => {
    // Bubble: dark frame, light inside, three "letters".
    fill(40, 40, 140, 80, 0);
    fill(44, 44, 132, 72, 255);
    for (const x of [70, 100, 130]) fill(x, 70, 12, 18, 0);
    // Screentone: a grid of specks on the open background.
    for (let y = 180; y < 280; y += 4) for (let x = 20; x < 380; x += 4) fill(x, y, 1, 1, 0);
    // Line art running off the page edge.
    fill(300, 0, 6, 120, 0);
  });
  const seg = segmentText(gray, W, H);

  it("keeps lettering inside a bubble and nothing else", () => {
    expect(seg.letters).toBe(3);
    expect(seg.ink.reduce((sum, v) => sum + v, 0)).toBe(3 * 12 * 18);
  });

  it("reports which bubble a line of text sits in", () => {
    expect(regionInBox(seg, { x0: 60, y0: 60, x1: 150, y1: 100 })).toBe(seg.owner[70 * W + 70]);
    expect(regionInBox(seg, { x0: 20, y0: 180, x1: 380, y1: 280 })).toBeUndefined();
  });
});
