import { createWorker, PSM, type Worker } from "tesseract.js";
import type { OcrLine } from "./bubbles";
import { regionInBox, segmentText, type Segmentation } from "./segment";
import { LANGUAGES, type Language } from "./voices";

const MIN_WORD_CONFIDENCE = 55;
// Lettering on a typical web-resolution page is too small for Tesseract; upscale to this long edge.
const OCR_LONG_EDGE = 2400;
const SEGMENT_LONG_EDGE = 1200;

// One-letter words always score poorly on their own; they are trusted when the rest of the line is solid.
const ONE_LETTER_WORDS: Record<Language, RegExp> = {
  en: /^[IA]$/,
  ru: /^[ЯАИОУВКСяаиоувкс]$/,
};

const workers = new Map<Language, Promise<Worker>>();

function getWorker(language: Language): Promise<Worker> {
  let worker = workers.get(language);
  if (!worker) {
    worker = (async () => {
      const created = await createWorker(LANGUAGES[language].ocr);
      // Sparse mode finds text scattered over the page instead of assuming a document layout.
      await created.setParameters({ tessedit_pageseg_mode: PSM.SPARSE_TEXT });
      return created;
    })();
    worker.catch(() => workers.delete(language));
    workers.set(language, worker);
  }
  return worker;
}

function resize(source: HTMLCanvasElement, scale: number): HTMLCanvasElement {
  const canvas = document.createElement("canvas");
  canvas.width = Math.max(1, Math.round(source.width * scale));
  canvas.height = Math.max(1, Math.round(source.height * scale));
  const ctx = canvas.getContext("2d", { willReadFrequently: true })!;
  ctx.imageSmoothingQuality = "high";
  ctx.drawImage(source, 0, 0, canvas.width, canvas.height);
  return canvas;
}

function segment(source: HTMLCanvasElement): Segmentation {
  const small = resize(source, Math.min(1, SEGMENT_LONG_EDGE / Math.max(source.width, source.height)));
  const { data } = small.getContext("2d")!.getImageData(0, 0, small.width, small.height);
  const gray = new Uint8Array(small.width * small.height);
  for (let i = 0; i < gray.length; i++) {
    gray[i] = (data[i * 4] * 299 + data[i * 4 + 1] * 587 + data[i * 4 + 2] * 114) / 1000;
  }
  return segmentText(gray, small.width, small.height);
}

/** A white sheet with holes over the lettering, so OCR sees clean text and no artwork. */
function coverSheet(seg: Segmentation): HTMLCanvasElement {
  const { width, height, ink } = seg;
  const margin = 2; // keeps the anti-aliased edge of each stroke
  const sheet = new ImageData(width, height);
  sheet.data.fill(255);
  for (let y = 0; y < height; y++) {
    for (let x = 0; x < width; x++) {
      if (!ink[y * width + x]) continue;
      for (let dy = -margin; dy <= margin; dy++) {
        for (let dx = -margin; dx <= margin; dx++) {
          const nx = x + dx;
          const ny = y + dy;
          if (nx >= 0 && ny >= 0 && nx < width && ny < height) sheet.data[(ny * width + nx) * 4 + 3] = 0;
        }
      }
    }
  }
  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;
  canvas.getContext("2d")!.putImageData(sheet, 0, 0);
  return canvas;
}

/** Finds text lines on a page. Boxes are returned in the source image's pixel space. */
export async function recognizeLines(source: HTMLCanvasElement, language: Language): Promise<OcrLine[]> {
  const seg = segment(source);
  const scale = Math.min(3, Math.max(1, OCR_LONG_EDGE / Math.max(source.width, source.height)));
  const page = resize(source, scale);
  // With no lettering found (dark pages, coloured bubbles) fall back to reading the raw page.
  if (seg.letters > 0) {
    page.getContext("2d")!.drawImage(coverSheet(seg), 0, 0, page.width, page.height);
  }

  const worker = await getWorker(language);
  const { data } = await worker.recognize(page, {}, { blocks: true });
  const toSegment = seg.width / source.width;

  const lines: OcrLine[] = [];
  for (const block of data.blocks ?? []) {
    for (const paragraph of block.paragraphs) {
      for (const l of paragraph.lines) {
        const confident = l.words.filter((w) => w.confidence >= MIN_WORD_CONFIDENCE);
        const words = l.words.filter(
          (w) => confident.includes(w) || (confident.length > 0 && ONE_LETTER_WORDS[language].test(w.text)),
        );
        if (words.length === 0) continue;
        const box = {
          x0: Math.min(...words.map((w) => w.bbox.x0)) / scale,
          y0: Math.min(...words.map((w) => w.bbox.y0)) / scale,
          x1: Math.max(...words.map((w) => w.bbox.x1)) / scale,
          y1: Math.max(...words.map((w) => w.bbox.y1)) / scale,
        };
        const region = regionInBox(seg, {
          x0: box.x0 * toSegment,
          y0: box.y0 * toSegment,
          x1: box.x1 * toSegment,
          y1: box.y1 * toSegment,
        });
        lines.push({ text: words.map((w) => w.text).join(" "), box, region });
      }
    }
  }
  return lines;
}
