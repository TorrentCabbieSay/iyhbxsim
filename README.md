# manga2video

Turns a manga into a narrated video: it downloads the pages, reads the text in the speech
bubbles, voices it with a natural-sounding neural voice at an unhurried pace, and renders one
MP4 in which every page stays on screen while it is being read.

## Setup

Needs Python 3.10+ and `ffmpeg` on the PATH.

```sh
python -m venv .venv
.venv/bin/pip install -r requirements.txt
```

On Windows the virtual environment's programs are in `.venv\Scripts`, so use
`.venv\Scripts\pip` and `.venv\Scripts\python` wherever this page says `.venv/bin/pip` and
`.venv/bin/python`. Install ffmpeg with `winget install ffmpeg` and open a new terminal.

## Use

```sh
.venv/bin/python -m manga2video "https://example.org/some-manga.html" -o manga.mp4
```

The source can also be a page saved from the browser, a folder of page images or a `.zip` /
`.cbz` archive. Use that when a site refuses automated downloads (the tool tells you when it
does): open the manga in your browser, scroll to the end so every page loads, save it with
"Save as → Webpage, Complete", and pass the saved `.html` file. Keep the `..._files` folder the
browser saves next to it; the page images are in there.

Only process manga you have the right to use, and keep the result private unless you hold the
rights to publish it.

### Pacing and voice

| Option | Default | Meaning |
| --- | --- | --- |
| `--rate` | `-15%` | speaking speed relative to the voice's normal speed |
| `--lead-in` | `1.5` | seconds of silence before the first line of a page |
| `--gap` | `0.9` | pause between speech bubbles |
| `--tail` | `2.0` | silence after the last line of a page |
| `--min-page-seconds` | `6` | shortest time a page stays on screen (pages without text) |
| `--voice-ru`, `--voice-en` | `ru-RU-SvetlanaNeural`, `en-US-AriaNeural` | voices; list all with `.venv/bin/edge-tts --list-voices` |
| `--reading-order` | `rtl` | `rtl` for manga, `ltr` for western comics |
| `--languages` | `ru,en` | languages to recognise on the pages |
| `--size` | `1920x1080` | video size, e.g. `1080x1920` for a vertical video |

### Fixing misread text

Text recognition is not perfect on hand-lettered pages. Everything is cached in
`.manga2video/<id>/` (or `--workdir`), including `script.json`, the text spoken on each page.
Run with `--script-only`, correct `script.json`, and run again: only the pages whose text
changed are re-voiced.

## Trying it without a manga

```sh
.venv/bin/python tests/make_sample.py /tmp/sample
.venv/bin/python -m manga2video /tmp/sample -o sample.mp4
```
