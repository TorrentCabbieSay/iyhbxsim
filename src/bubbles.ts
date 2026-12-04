// Pure layout + text logic: turns OCR lines into speech bubbles in reading order.

import type { Language } from "./voices";

export interface Box {
  x0: number;
  y0: number;
  x1: number;
  y1: number;
}

export interface OcrLine {
  text: string;
  box: Box;
  /** Id of the enclosed light area (usually a speech bubble) the line was found in, when known. */
  region?: number;
}

export interface Bubble {
  /** Text as it should be spoken. */
  text: string;
  box: Box;
}

export type ReadingDirection = "rtl" | "ltr";

const height = (b: Box) => b.y1 - b.y0;

function union(a: Box, b: Box): Box {
  return {
    x0: Math.min(a.x0, b.x0),
    y0: Math.min(a.y0, b.y0),
    x1: Math.max(a.x1, b.x1),
    y1: Math.max(a.y1, b.y1),
  };
}

/**
 * Two lines belong to one bubble when they are stacked or side by side with a small gap.
 * `maxLineGap` is the largest vertical gap between stacked lines, in line heights.
 */
function sameBubble(a: Box, b: Box, maxLineGap: number): boolean {
  const h = Math.min(height(a), height(b));
  // Wildly different text sizes are almost always different speakers (or a sound effect).
  if (Math.max(height(a), height(b)) > h * 2.2) return false;
  const gapX = Math.max(a.x0, b.x0) - Math.min(a.x1, b.x1);
  const gapY = Math.max(a.y0, b.y0) - Math.min(a.y1, b.y1);
  const stacked = gapX < 0 && gapY < h * maxLineGap;
  const sideBySide = gapY < -h * 0.5 && gapX < h * 1.2;
  return stacked || sideBySide;
}

export function groupLines(lines: OcrLine[]): OcrLine[][] {
  const parent = lines.map((_, i) => i);
  const find = (i: number): number => (parent[i] === i ? i : (parent[i] = find(parent[i])));
  for (let i = 0; i < lines.length; i++) {
    for (let j = i + 1; j < lines.length; j++) {
      const a = lines[i];
      const b = lines[j];
      const known = a.region !== undefined && b.region !== undefined;
      // Lines known to sit in different bubbles never merge, however close they are.
      if (known && a.region !== b.region) continue;
      // Inside one outline, loosely spaced lettering is still the same speech.
      if (sameBubble(a.box, b.box, known ? 1.5 : 0.9)) parent[find(i)] = find(j);
    }
  }
  const groups = new Map<number, OcrLine[]>();
  lines.forEach((line, i) => {
    const root = find(i);
    groups.set(root, [...(groups.get(root) ?? []), line]);
  });
  return [...groups.values()];
}

/**
 * Manga reading order: rows top to bottom, and within a row right to left
 * (left to right for western comics). A bubble joins the current row when
 * its vertical centre falls inside the row's first bubble.
 */
export function orderBubbles<T extends { box: Box }>(items: T[], direction: ReadingDirection): T[] {
  const byTop = [...items].sort((a, b) => a.box.y0 - b.box.y0);
  const rows: T[][] = [];
  for (const item of byTop) {
    const row = rows[rows.length - 1];
    const centre = (item.box.y0 + item.box.y1) / 2;
    if (row && centre < row[0].box.y1) row.push(item);
    else rows.push([item]);
  }
  const sign = direction === "rtl" ? -1 : 1;
  return rows.flatMap((row) => row.sort((a, b) => sign * (a.box.x0 + a.box.x1 - b.box.x0 - b.box.x1)));
}

/**
 * Manga lettering is ALL CAPS with hard line breaks, which makes a TTS voice
 * spell out short words and lose sentence intonation. Rebuild normal prose.
 */
export function toSpokenText(lines: string[], language: Language = "en"): string {
  let text = lines
    .map((l) => l.trim())
    .filter(Boolean)
    .join("\n")
    .replace(/(\p{L})-\n(\p{L})/gu, "$1$2") // re-join words hyphenated across lines
    .replace(/\s+/g, " ");
  // A capital I in comic lettering is a bare stroke.
  if (language === "en") text = text.replace(/(^|\s)[|l1](?=\s+\p{Lu}{2})/gu, "$1I");
  text = text
    .replace(/[|_~^*<>{}[\]\\]/g, "") // common OCR debris from bubble outlines
    .replace(/\s+([,.!?;:])/g, "$1")
    .replace(/\.{2,}|…/g, "… ")
    .replace(/^[.,;:'"\-\s]+(?=\p{L})/u, "")
    .replace(/\s+/g, " ")
    .trim();

  const letters = text.replace(/[^\p{L}]/gu, "");
  const mostlyCaps = letters.length > 0 && letters.replace(/[^\p{Lu}]/gu, "").length / letters.length > 0.7;
  if (mostlyCaps) {
    text = text
      .toLowerCase()
      .replace(/(^|[.!?…]\s+)(\p{L})/gu, (_, lead: string, ch: string) => lead + ch.toUpperCase());
    if (language === "en") text = text.replace(/\bi\b(?=$|[\s,.!?…']|'(m|ll|ve|d)\b)/g, "I");
  }
  return text;
}

export function buildBubbles(lines: OcrLine[], direction: ReadingDirection, language: Language = "en"): Bubble[] {
  const bubbles = groupLines(lines).map((group) => {
    const sorted = [...group].sort((a, b) => a.box.y0 - b.box.y0 || a.box.x0 - b.box.x0);
    return {
      text: toSpokenText(sorted.map((l) => l.text), language),
      box: sorted.map((l) => l.box).reduce(union),
    };
  });
  // Drop OCR noise picked up from artwork: nothing resembling a word.
  const readable = bubbles.filter((b) => /\p{L}{2,}/u.test(b.text));
  return orderBubbles(readable, direction);
}
