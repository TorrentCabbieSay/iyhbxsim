export type Language = "en" | "ru";

export interface LanguageOption {
  label: string;
  /** Tesseract language code. */
  ocr: string;
  sample: string;
  voices: [id: string, label: string][];
}

export const LANGUAGES: Record<Language, LanguageOption> = {
  en: {
    label: "English",
    ocr: "eng",
    sample: "/sample-page.svg",
    voices: [
      ["af_heart", "Heart — warm (US)"],
      ["af_bella", "Bella — lively (US)"],
      ["af_nicole", "Nicole — soft, hushed (US)"],
      ["am_michael", "Michael — calm (US)"],
      ["am_fenrir", "Fenrir — deep (US)"],
      ["bf_emma", "Emma — gentle (UK)"],
      ["bm_george", "George — storyteller (UK)"],
      ["bm_fable", "Fable — expressive (UK)"],
    ],
  },
  ru: {
    label: "Русский",
    ocr: "rus",
    sample: "/sample-page-ru.svg",
    voices: [
      ["ru_RU-irina-medium", "Ирина — женский"],
      ["ru_RU-ruslan-medium", "Руслан — мужской"],
      ["ru_RU-dmitri-medium", "Дмитрий — мужской"],
      ["ru_RU-denis-medium", "Денис — мужской"],
    ],
  },
};

/** Piper voices are named like "ru_RU-irina-medium"; everything else is a Kokoro (English) voice. */
export const isPiperVoice = (voice: string) => /^[a-z]{2}_[A-Z]{2}-/.test(voice);

/** Voices that share a model are ready together: all Kokoro voices, or one Piper voice. */
export const voiceModel = (voice: string) => (isPiperVoice(voice) ? voice : "kokoro");
