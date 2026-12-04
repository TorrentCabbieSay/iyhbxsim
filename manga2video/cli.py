import argparse
import hashlib
import json
from pathlib import Path

from . import ocr, pages, video, voice


def main(argv=None):
    p = argparse.ArgumentParser(
        prog="manga2video",
        description="Download a manga, narrate every page and render a video.",
    )
    p.add_argument("source", help="link to the manga, a page saved from the browser (.html), "
                                "or a folder / zip / cbz of page images")
    p.add_argument("-o", "--output", default="manga.mp4")
    p.add_argument("--workdir", help="where pages, script and audio are cached (default: .manga2video/<id>)")
    p.add_argument("--languages", default="ru,en", help="languages to read on the pages (default: ru,en)")
    p.add_argument("--reading-order", choices=["rtl", "ltr"], default="rtl",
                   help="rtl for manga, ltr for western comics (default: rtl)")
    p.add_argument("--voice-ru", default=voice.DEFAULT_VOICES["ru"])
    p.add_argument("--voice-en", default=voice.DEFAULT_VOICES["en"])
    p.add_argument("--rate", default="-15%", help="speaking speed relative to normal (default: -15%%)")
    p.add_argument("--lead-in", type=float, default=1.5, help="silence before the first line of a page")
    p.add_argument("--gap", type=float, default=0.9, help="pause between speech bubbles")
    p.add_argument("--tail", type=float, default=2.0, help="silence after the last line of a page")
    p.add_argument("--min-page-seconds", type=float, default=6.0, help="shortest time a page stays on screen")
    p.add_argument("--size", default="1920x1080", help="video size (default: 1920x1080)")
    p.add_argument("--min-side", type=int, default=500, help="ignore downloaded images smaller than this")
    p.add_argument("--cookies", help="Cookie header to send when downloading")
    p.add_argument("--script-only", action="store_true",
                   help="stop after writing script.json so the text can be corrected by hand")
    args = p.parse_args(argv)

    width, height = (int(v) for v in args.size.lower().split("x"))
    work = Path(args.workdir or Path(".manga2video") / hashlib.sha1(args.source.encode()).hexdigest()[:10])
    work.mkdir(parents=True, exist_ok=True)

    page_paths = pages.collect_pages(args.source, work / "pages", args.min_side, cookies=args.cookies)
    print(f"{len(page_paths)} pages in {work / 'pages'}")

    # script.json is the narration text per page; edit it and re-run to fix misread words.
    script_path = work / "script.json"
    script = json.loads(script_path.read_text("utf-8")) if script_path.exists() else {}
    if any(path.name not in script for path in page_paths):
        reader = ocr.load_reader(args.languages.split(","))
        for path in page_paths:
            if path.name not in script:
                script[path.name] = ocr.read_page(reader, path, args.reading_order)
                script_path.write_text(json.dumps(script, ensure_ascii=False, indent=2), "utf-8")
                print(f"read {path.name}: {len(script[path.name])} bubbles")
    if args.script_only:
        print(f"Script written to {script_path}")
        return

    voices = {"ru": args.voice_ru, "en": args.voice_en}
    clips_dir = work / "clips"
    clips_dir.mkdir(exist_ok=True)
    clips = []
    for path in page_paths:
        bubbles = script[path.name]
        # Clips are cached by everything that shapes them, so a re-run only redoes changed pages.
        key = hashlib.sha1(json.dumps(
            [bubbles, voices, args.rate, args.lead_in, args.gap, args.tail,
             args.min_page_seconds, args.size], ensure_ascii=False).encode()).hexdigest()[:10]
        clip = clips_dir / f"{path.stem}.{key}.mp4"
        if not clip.exists():
            wav = clips_dir / f"{path.stem}.wav"
            seconds = voice.narrate_page(bubbles, wav, voices, args.rate, args.lead_in,
                                         args.gap, args.tail, args.min_page_seconds)
            partial = clip.with_suffix(".part.mp4")
            video.render_page(path, wav, seconds, partial, width, height)
            partial.rename(clip)
            wav.unlink()
            print(f"narrated {path.name}: {seconds:.1f}s")
        clips.append(clip)

    video.join(clips, args.output)
    print(f"Video written to {args.output}")
