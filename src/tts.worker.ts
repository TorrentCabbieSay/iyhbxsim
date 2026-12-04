/// <reference lib="webworker" />
import { KokoroTTS } from "kokoro-js";
import { TtsSession } from "@mintplex-labs/piper-tts-web";
import { isPiperVoice } from "./voices";

export type TtsRequest =
  | { type: "load"; voice: string }
  | { type: "speak"; id: number; text: string; voice: string; speed: number };

export type TtsResponse =
  | { type: "progress"; loaded: number; total: number }
  | { type: "ready"; voice: string }
  | { type: "audio"; id: number; wav: ArrayBuffer }
  | { type: "error"; id?: number; message: string };

type Synthesize = (text: string, voice: string, speed: number) => Promise<ArrayBuffer>;

const KOKORO_MODEL = "onnx-community/Kokoro-82M-v1.0-ONNX";
const PIPER_ASSETS = "https://cdn.jsdelivr.net/npm/@diffusionstudio/piper-wasm@1.0.0/build/piper_phonemize";

const post = (message: TtsResponse, transfer: Transferable[] = []) => self.postMessage(message, { transfer });
const reportProgress = (loaded: number, total: number) => post({ type: "progress", loaded, total });

let kokoro: Promise<Synthesize> | null = null;

function loadKokoro(): Promise<Synthesize> {
  kokoro ??= KokoroTTS.from_pretrained(KOKORO_MODEL, {
    dtype: "q8",
    device: "wasm",
    progress_callback: (p) => {
      if (p.status === "progress" && p.file.endsWith(".onnx")) reportProgress(p.loaded, p.total);
    },
  }).then((tts) => async (text, voice, speed) => {
    const audio = await tts.generate(text, { voice: voice as never, speed });
    return audio.toWav();
  });
  kokoro.catch(() => (kokoro = null));
  return kokoro;
}

let piper: { voice: string; engine: Promise<Synthesize> } | null = null;

function loadPiper(voice: string): Promise<Synthesize> {
  if (piper?.voice !== voice) {
    // The library keeps a single session and will not switch its model once created.
    (TtsSession as unknown as { _instance: unknown })._instance = null;
    const engine = TtsSession.create({
      voiceId: voice as never,
      progress: (p) => reportProgress(p.loaded, p.total),
      wasmPaths: {
        // Must match the installed onnxruntime-web, whose JavaScript half is bundled with the app.
        onnxWasm: `https://cdn.jsdelivr.net/npm/onnxruntime-web@${__ORT_VERSION__}/dist/`,
        piperData: `${PIPER_ASSETS}.data`,
        piperWasm: `${PIPER_ASSETS}.wasm`,
      },
    }).then((session): Synthesize => async (text) => (await session.predict(text)).arrayBuffer());
    const entry = { voice, engine };
    engine.catch(() => {
      if (piper === entry) piper = null;
    });
    piper = entry;
  }
  return piper.engine;
}

const load = (voice: string) => (isPiperVoice(voice) ? loadPiper(voice) : loadKokoro());

// Requests are handled strictly one at a time; the models are not re-entrant.
let queue: Promise<void> = Promise.resolve();

self.onmessage = (event: MessageEvent<TtsRequest>) => {
  const request = event.data;
  queue = queue.then(async () => {
    try {
      const synthesize = await load(request.voice);
      if (request.type === "load") {
        post({ type: "ready", voice: request.voice });
        return;
      }
      const wav = await synthesize(request.text, request.voice, request.speed);
      post({ type: "audio", id: request.id, wav }, [wav]);
    } catch (error) {
      post({
        type: "error",
        id: request.type === "speak" ? request.id : undefined,
        message: error instanceof Error ? error.message : String(error),
      });
    }
  });
};
