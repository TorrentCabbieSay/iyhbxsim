import type { TtsRequest, TtsResponse } from "./tts.worker";
import { isPiperVoice } from "./voices";

export interface VoiceSettings {
  voice: string;
  speed: number;
}

interface Pending {
  resolve: (url: string) => void;
  reject: (error: Error) => void;
}

/** Speaks text with a neural voice (Kokoro for English, Piper for Russian) running locally in a worker. */
export class Narrator {
  onModelProgress: (fraction: number) => void = () => {};
  onReady: (voice: string) => void = () => {};

  private worker = new Worker(new URL("./tts.worker.ts", import.meta.url), { type: "module" });
  private audio = new Audio();
  private clips = new Map<string, Promise<string>>();
  private pending = new Map<number, Pending>();
  private nextId = 0;
  private paused = false;
  private cancelCurrent: (() => void) | null = null;

  constructor() {
    this.worker.onmessage = ({ data }: MessageEvent<TtsResponse>) => {
      if (data.type === "ready") {
        this.onReady(data.voice);
      } else if (data.type === "progress") {
        this.onModelProgress(data.total ? data.loaded / data.total : 0);
      } else if (data.type === "audio") {
        const url = URL.createObjectURL(new Blob([data.wav], { type: "audio/wav" }));
        this.pending.get(data.id)?.resolve(url);
        this.pending.delete(data.id);
      } else if (data.type === "error" && data.id !== undefined) {
        this.pending.get(data.id)?.reject(new Error(data.message));
        this.pending.delete(data.id);
      }
    };
  }

  /** Downloads and loads the model behind a voice so the first bubble starts sooner. */
  warmUp(voice: string): void {
    this.send({ type: "load", voice });
  }

  /** Starts synthesising a clip ahead of time so the next bubble follows without a gap. */
  prepare(text: string, settings: VoiceSettings): Promise<string> {
    const key = `${settings.voice}|${settings.speed}|${text}`;
    let clip = this.clips.get(key);
    if (!clip) {
      clip = new Promise<string>((resolve, reject) => {
        const id = this.nextId++;
        this.pending.set(id, { resolve, reject });
        this.send({ type: "speak", id, text, ...settings });
      });
      clip.catch(() => this.clips.delete(key));
      this.clips.set(key, clip);
    }
    return clip;
  }

  /** Resolves true when the clip played to the end, false when it was stopped. */
  async speak(text: string, settings: VoiceSettings): Promise<boolean> {
    this.stop();
    let cancelled = false;
    let finish: (completed: boolean) => void = () => {};
    const done = new Promise<boolean>((resolve) => (finish = resolve));
    this.cancelCurrent = () => {
      cancelled = true;
      finish(false);
    };

    const url = await this.prepare(text, settings);
    if (cancelled) return false;

    this.audio.src = url;
    // Kokoro synthesises at the requested speed; Piper clips are sped up on playback instead.
    this.audio.playbackRate = isPiperVoice(settings.voice) ? settings.speed : 1;
    this.audio.onended = () => finish(true);
    this.audio.onerror = () => finish(true);
    if (!this.paused) await this.audio.play();
    return done;
  }

  pause(): void {
    this.paused = true;
    this.audio.pause();
  }

  resume(): void {
    this.paused = false;
    if (this.audio.src && !this.audio.ended) void this.audio.play();
  }

  stop(): void {
    this.paused = false;
    this.audio.pause();
    this.audio.onended = this.audio.onerror = null;
    this.audio.removeAttribute("src");
    this.cancelCurrent?.();
    this.cancelCurrent = null;
  }

  private send(request: TtsRequest): void {
    this.worker.postMessage(request);
  }
}
