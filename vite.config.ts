import { defineConfig } from "vite";

// Cross-origin isolation unlocks SharedArrayBuffer, which lets the voice model use
// several CPU threads. Whatever serves the production build must send the same headers.
const isolation = {
  "Cross-Origin-Opener-Policy": "same-origin",
  "Cross-Origin-Embedder-Policy": "credentialless",
};

export default defineConfig({
  worker: { format: "es" },
  // kokoro-js ships a prebuilt browser bundle that dependency pre-bundling breaks.
  optimizeDeps: { exclude: ["kokoro-js"] },
  server: { headers: isolation },
  preview: { headers: isolation },
});
