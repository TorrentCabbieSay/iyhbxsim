import { readFileSync } from "node:fs";
import { defineConfig } from "vite";

// Cross-origin isolation unlocks SharedArrayBuffer, which lets the voice models use
// several CPU threads. Whatever serves the production build must send the same headers.
const isolation = {
  "Cross-Origin-Opener-Policy": "same-origin",
  "Cross-Origin-Embedder-Policy": "credentialless",
};

const ortVersion: string = JSON.parse(
  readFileSync(new URL("./node_modules/onnxruntime-web/package.json", import.meta.url), "utf8"),
).version;

export default defineConfig({
  worker: { format: "es" },
  // kokoro-js ships a prebuilt browser bundle that dependency pre-bundling breaks.
  optimizeDeps: { exclude: ["kokoro-js"] },
  // The Russian voice fetches the WebAssembly half of onnxruntime-web from a CDN at this version.
  define: { __ORT_VERSION__: JSON.stringify(ortVersion) },
  server: { headers: isolation },
  preview: { headers: isolation },
});
