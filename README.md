# Manga Narrator

Reads the text on a manga page aloud with a natural, human-sounding voice, bubble by bubble, highlighting each one as it is spoken.

## Run it

```sh
npm install
npm run dev
```

Open the printed URL in Chrome or Edge, then either:

- **Open pages** – pick one or more page images (they are read in filename order), or drop / paste them in.
- **Read my screen** – share the window or tab where your manga reader is open. Each press reads the page showing at that moment, so turn the page there and press again.
- **Try a sample** – a built-in demo page.

Space pauses and resumes, the arrow keys jump between bubbles, and clicking a bubble starts reading from it. Voice, speed and reading order (manga right-to-left or comic left-to-right) are in the top bar.

## How it works

1. **Find the lettering** (`src/segment.ts`) – keeps only ink that sits fully inside a light area such as a speech bubble, so screentone and artwork never reach the OCR.
2. **Read it** (`src/ocr.ts`) – Tesseract OCR on the cleaned page.
3. **Order it** (`src/bubbles.ts`) – groups lines into bubbles, sorts them in reading order and turns ALL-CAPS lettering back into normal sentences so the voice gets the intonation right.
4. **Speak it** (`src/narrator.ts`, `src/tts.worker.ts`) – [Kokoro](https://huggingface.co/hexgrad/Kokoro-82M), a neural voice model that runs in the browser. Upcoming bubbles are synthesised while the current one plays.

Everything runs locally: no account, no API key, and pages never leave the machine. The voice model (about 90 MB) is downloaded once and then cached by the browser.

## Limits

- English text only. The OCR and the voice are both English; Japanese originals need a different OCR model and voice.
- Text must sit on a light background (bubbles, caption boxes). Lettering drawn straight onto dark artwork, and stylised sound effects, are skipped.
- When hosting the production build, send the `Cross-Origin-Opener-Policy` and `Cross-Origin-Embedder-Policy` headers from `vite.config.ts`; without them the voice runs on a single CPU thread and is noticeably slower.

## Scripts

`npm test` runs the unit tests, `npm run build` type-checks and builds.
