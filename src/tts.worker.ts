/// <reference lib="webworker" />
import { KokoroTTS } from "kokoro-js";

export type TtsRequest =
  | { type: "load" }
  | { type: "speak"; id: number; text: string; voice: string; speed: number };

export type TtsResponse =
  | { type: "progress"; loaded: number; total: number }
  | { type: "ready" }
  | { type: "audio"; id: number; wav: ArrayBuffer }
  | { type: "error"; id?: number; message: string };

const MODEL_ID = "onnx-community/Kokoro-82M-v1.0-ONNX";

let model: Promise<KokoroTTS> | null = null;
const post = (message: TtsResponse, transfer: Transferable[] = []) => self.postMessage(message, { transfer });

function load(): Promise<KokoroTTS> {
  model ??= KokoroTTS.from_pretrained(MODEL_ID, {
    dtype: "q8",
    device: "wasm",
    progress_callback: (p) => {
      if (p.status === "progress" && p.file.endsWith(".onnx")) {
        post({ type: "progress", loaded: p.loaded, total: p.total });
      }
    },
  });
  return model;
}

// Requests are handled strictly one at a time; the model is not re-entrant.
let queue: Promise<void> = Promise.resolve();

self.onmessage = (event: MessageEvent<TtsRequest>) => {
  const request = event.data;
  queue = queue.then(async () => {
    try {
      const tts = await load();
      if (request.type === "load") {
        post({ type: "ready" });
        return;
      }
      const audio = await tts.generate(request.text, {
        voice: request.voice as never,
        speed: request.speed,
      });
      const wav = audio.toWav();
      post({ type: "audio", id: request.id, wav }, [wav]);
    } catch (error) {
      if (request.type === "load") model = null;
      post({
        type: "error",
        id: request.type === "speak" ? request.id : undefined,
        message: error instanceof Error ? error.message : String(error),
      });
    }
  });
};
