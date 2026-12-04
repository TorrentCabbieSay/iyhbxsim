import { buildBubbles, type Bubble, type OcrLine, type ReadingDirection } from "./bubbles";
import { Narrator } from "./narrator";
import { recognizeLines } from "./ocr";

interface Page {
  canvas: HTMLCanvasElement;
  /** Cached OCR result; bubbles are rebuilt from it when the reading order changes. */
  lines?: OcrLine[];
  bubbles?: Bubble[];
}

const VOICES: [id: string, label: string][] = [
  ["af_heart", "Heart — warm (US)"],
  ["af_bella", "Bella — lively (US)"],
  ["af_nicole", "Nicole — soft, hushed (US)"],
  ["am_michael", "Michael — calm (US)"],
  ["am_fenrir", "Fenrir — deep (US)"],
  ["bf_emma", "Emma — gentle (UK)"],
  ["bm_george", "George — storyteller (UK)"],
  ["bm_fable", "Fable — expressive (UK)"],
];
const PAUSE_BETWEEN_BUBBLES_MS = 280;

const $ = <T extends HTMLElement>(id: string) => document.getElementById(id) as T;
const stage = $("stage");
const pageEl = $("page");
const emptyEl = $("empty");
const statusEl = $("status");
const playBtn = $<HTMLButtonElement>("play");
const prevBtn = $<HTMLButtonElement>("prev");
const nextBtn = $<HTMLButtonElement>("next");
const voiceSelect = $<HTMLSelectElement>("voice");
const speedInput = $<HTMLInputElement>("speed");
const directionSelect = $<HTMLSelectElement>("direction");

const narrator = new Narrator();
let pages: Page[] = [];
let pageIndex = 0;
let bubbleIndex = 0;
let state: "idle" | "playing" | "paused" = "idle";
// Bumped whenever playback is restarted so a superseded run stops itself.
let run = 0;
let voiceReady = false;
let position = "";

for (const [id, label] of VOICES) voiceSelect.add(new Option(label, id));
voiceSelect.value = localStorage.getItem("voice") ?? VOICES[0][0];
speedInput.value = localStorage.getItem("speed") ?? "1";
directionSelect.value = localStorage.getItem("direction") ?? "rtl";

const settings = () => ({ voice: voiceSelect.value, speed: Number(speedInput.value) });
const sleep = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

narrator.onModelProgress = (fraction) => {
  if (!voiceReady && fraction < 1) setStatus(`Downloading the voice (first time only)… ${Math.round(fraction * 100)}%`);
};
narrator.onReady = () => {
  voiceReady = true;
  if (state !== "idle" && position) setStatus(position);
};

function setStatus(text: string): void {
  statusEl.textContent = text;
}

function setState(next: typeof state): void {
  state = next;
  playBtn.textContent = state === "playing" ? "⏸ Pause" : "▶ Play";
  const hasPages = pages.length > 0;
  playBtn.disabled = prevBtn.disabled = nextBtn.disabled = !hasPages;
}

function renderPage(): void {
  const page = pages[pageIndex];
  emptyEl.hidden = true;
  pageEl.hidden = false;
  pageEl.replaceChildren(page.canvas);
  page.bubbles?.forEach((bubble, i) => {
    const { x0, y0, x1, y1 } = bubble.box;
    const pad = 6;
    const el = document.createElement("button");
    el.className = "bubble";
    el.title = bubble.text;
    el.style.left = `${((x0 - pad) / page.canvas.width) * 100}%`;
    el.style.top = `${((y0 - pad) / page.canvas.height) * 100}%`;
    el.style.width = `${((x1 - x0 + pad * 2) / page.canvas.width) * 100}%`;
    el.style.height = `${((y1 - y0 + pad * 2) / page.canvas.height) * 100}%`;
    el.onclick = () => void play(pageIndex, i);
    pageEl.append(el);
  });
}

function highlight(index: number): void {
  pageEl.querySelectorAll(".bubble").forEach((el, i) => {
    el.classList.toggle("active", i === index);
    if (i === index) el.scrollIntoView({ block: "nearest", behavior: "smooth" });
  });
}

async function readBubbles(page: Page): Promise<Bubble[]> {
  page.lines ??= await recognizeLines(page.canvas);
  page.bubbles ??= buildBubbles(page.lines, directionSelect.value as ReadingDirection);
  return page.bubbles;
}

async function play(fromPage: number, fromBubble: number): Promise<void> {
  const myRun = ++run;
  narrator.stop();
  setState("playing");
  try {
    for (let p = fromPage; p < pages.length; p++) {
      pageIndex = p;
      renderPage();
      if (!pages[p].bubbles) setStatus("Finding the text on this page…");
      const bubbles = await readBubbles(pages[p]);
      if (myRun !== run) return;
      renderPage();

      for (let b = p === fromPage ? fromBubble : 0; b < bubbles.length; b++) {
        bubbleIndex = b;
        highlight(b);
        position = `Bubble ${b + 1} of ${bubbles.length}` + (pages.length > 1 ? ` · page ${p + 1} of ${pages.length}` : "");
        setStatus(voiceReady ? position : "Warming up the voice…");
        // Synthesise the following bubbles while this one is being spoken.
        const speaking = narrator.speak(bubbles[b].text, settings());
        for (const upcoming of bubbles.slice(b + 1, b + 3)) {
          void narrator.prepare(upcoming.text, settings()).catch(() => {});
        }
        const completed = await speaking;
        if (!completed || myRun !== run) return;
        await sleep(PAUSE_BETWEEN_BUBBLES_MS);
        if (myRun !== run) return;
      }
      if (bubbles.length === 0 && pages.length === 1) {
        setStatus("No readable text found on this page.");
        setState("idle");
        return;
      }
    }
    highlight(-1);
    bubbleIndex = 0;
    setStatus("Finished.");
    setState("idle");
  } catch (error) {
    if (myRun !== run) return;
    console.error(error);
    setStatus(`Something went wrong: ${error instanceof Error ? error.message : error}`);
    setState("idle");
  }
}

function loadPages(canvases: HTMLCanvasElement[]): void {
  if (canvases.length === 0) return;
  pages = canvases.map((canvas) => ({ canvas }));
  void play(0, 0);
}

async function imageToCanvas(source: Blob | string): Promise<HTMLCanvasElement> {
  const url = typeof source === "string" ? source : URL.createObjectURL(source);
  try {
    const img = new Image();
    img.src = url;
    await img.decode();
    return drawToCanvas(img, img.naturalWidth, img.naturalHeight);
  } finally {
    if (typeof source !== "string") URL.revokeObjectURL(url);
  }
}

function drawToCanvas(source: CanvasImageSource, width: number, height: number): HTMLCanvasElement {
  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;
  canvas.getContext("2d")!.drawImage(source, 0, 0, width, height);
  return canvas;
}

async function loadFiles(files: Iterable<File>): Promise<void> {
  const images = [...files]
    .filter((f) => f.type.startsWith("image/"))
    .sort((a, b) => a.name.localeCompare(b.name, undefined, { numeric: true }));
  loadPages(await Promise.all(images.map(imageToCanvas)));
}

// The shared screen stays open so each press of "Read my screen" reads whatever page is showing now.
let screen: HTMLVideoElement | null = null;

async function captureScreen(): Promise<void> {
  if (!screen) {
    const stream = await navigator.mediaDevices.getDisplayMedia({ video: true, audio: false });
    const video = document.createElement("video");
    video.srcObject = stream;
    video.muted = true;
    await video.play();
    stream.getVideoTracks()[0].addEventListener("ended", () => (screen = null));
    screen = video;
    // Let the browser's "sharing started" overlay clear before grabbing a frame.
    await sleep(400);
  }
  loadPages([drawToCanvas(screen, screen.videoWidth, screen.videoHeight)]);
}

playBtn.onclick = () => {
  if (state === "playing") {
    narrator.pause();
    setState("paused");
  } else if (state === "paused") {
    narrator.resume();
    setState("playing");
  } else {
    void play(pageIndex, bubbleIndex);
  }
};

function step(delta: number): void {
  const count = pages[pageIndex]?.bubbles?.length ?? 0;
  const target = bubbleIndex + delta;
  if (target < 0 && pageIndex > 0) void play(pageIndex - 1, 0);
  else if (target >= count && pageIndex < pages.length - 1) void play(pageIndex + 1, 0);
  else void play(pageIndex, Math.min(Math.max(target, 0), Math.max(count - 1, 0)));
}
prevBtn.onclick = () => step(-1);
nextBtn.onclick = () => step(1);

$<HTMLInputElement>("files").onchange = (e) => void loadFiles((e.target as HTMLInputElement).files ?? []);
$("sample").onclick = async () => loadPages([await imageToCanvas("/sample-page.svg")]);
$("capture").onclick = () =>
  captureScreen().catch((error) => {
    if ((error as DOMException).name !== "NotAllowedError") setStatus(`Could not read the screen: ${error.message}`);
  });

voiceSelect.onchange = () => localStorage.setItem("voice", voiceSelect.value);
speedInput.onchange = () => localStorage.setItem("speed", speedInput.value);
directionSelect.onchange = () => {
  localStorage.setItem("direction", directionSelect.value);
  for (const page of pages) page.bubbles = undefined;
  if (pages.length > 0) void play(pageIndex, 0);
};

document.addEventListener("paste", (e) => void loadFiles(e.clipboardData?.files ?? []));
stage.addEventListener("dragover", (e) => {
  e.preventDefault();
  stage.classList.add("dragging");
});
stage.addEventListener("dragleave", () => stage.classList.remove("dragging"));
stage.addEventListener("drop", (e) => {
  e.preventDefault();
  stage.classList.remove("dragging");
  void loadFiles(e.dataTransfer?.files ?? []);
});

document.addEventListener("keydown", (e) => {
  if (e.target instanceof HTMLSelectElement || e.target instanceof HTMLInputElement || pages.length === 0) return;
  if (e.code === "Space") {
    e.preventDefault();
    playBtn.click();
  } else if (e.code === "ArrowRight") step(directionSelect.value === "rtl" ? -1 : 1);
  else if (e.code === "ArrowLeft") step(directionSelect.value === "rtl" ? 1 : -1);
});

setState("idle");
