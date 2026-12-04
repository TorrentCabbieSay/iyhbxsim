"""Collect page images from a URL, a folder, or a zip/cbz archive."""
import io
import re
import shutil
import time
import zipfile
from pathlib import Path
from urllib.parse import unquote, urljoin

import requests
from PIL import Image

IMAGE_EXT = (".jpg", ".jpeg", ".png", ".webp")
IMAGE_URL = re.compile(
    r"""["'(]([^"'()\s<>]+\.(?:jpe?g|png|webp)(?:\?[^"'()\s<>]*)?)["')]""", re.I
)
USER_AGENT = (
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/126.0 Safari/537.36"
)


def natural_key(name):
    return [int(p) if p.isdigit() else p.lower() for p in re.split(r"(\d+)", str(name))]


def collect_pages(source, out_dir, min_side=500, delay=0.5, cookies=None):
    """Put page images into out_dir as 0001.jpg, 0002.jpg... and return the paths."""
    out_dir = Path(out_dir)
    existing = sorted(out_dir.glob("*.jpg"))
    if existing:
        return existing
    out_dir.mkdir(parents=True, exist_ok=True)

    if re.match(r"https?://", source):
        images = _from_url(source, min_side, delay, cookies)
    elif Path(source).is_dir():
        files = sorted(
            (p for p in Path(source).iterdir() if p.suffix.lower() in IMAGE_EXT),
            key=lambda p: natural_key(p.name),
        )
        images = (Image.open(p) for p in files)
    elif Path(source).suffix.lower() in (".html", ".htm") and Path(source).is_file():
        images = _from_html_file(source, min_side, delay, cookies)
    elif Path(source).is_file() and zipfile.is_zipfile(source):
        images = _from_zip(source)
    else:
        raise SystemExit(f"Not a URL, folder, saved .html page or zip/cbz archive: {source}")

    paths = []
    for image in images:
        path = out_dir / f"{len(paths) + 1:04d}.jpg"
        image.convert("RGB").save(path, quality=95)
        paths.append(path)
    if not paths:
        shutil.rmtree(out_dir, ignore_errors=True)
        raise SystemExit(f"No page images found in {source}")
    return paths


def _from_zip(source):
    with zipfile.ZipFile(source) as archive:
        names = sorted(
            (n for n in archive.namelist() if n.lower().endswith(IMAGE_EXT)),
            key=natural_key,
        )
        for name in names:
            yield Image.open(io.BytesIO(archive.read(name)))


def _from_url(url, min_side, delay, cookies):
    session = requests.Session()
    session.headers.update({"User-Agent": USER_AGENT, "Referer": url})
    if cookies:
        session.headers["Cookie"] = cookies
    response = session.get(url, timeout=30)
    if response.status_code in (403, 429, 503):
        raise SystemExit(
            f"{url} answered HTTP {response.status_code}: the site is refusing automated "
            "requests from this machine. Save the pages from your browser and pass the "
            "folder (or a zip/cbz) instead of the link."
        )
    response.raise_for_status()
    if "charset" not in response.headers.get("content-type", "").lower():
        response.encoding = response.apparent_encoding

    yield from _images_in_html(response.text, session, min_side, delay, base_url=url)


def _from_html_file(path, min_side, delay, cookies):
    """A page saved from the browser; its images sit in the folder saved next to it."""
    session = requests.Session()
    session.headers.update({"User-Agent": USER_AGENT})
    if cookies:
        session.headers["Cookie"] = cookies
    raw = Path(path).read_bytes()
    try:
        text = raw.decode("utf-8")
    except UnicodeDecodeError:
        text = raw.decode("cp1251", errors="replace")
    yield from _images_in_html(text, session, min_side, delay, base_dir=Path(path).parent)


def _images_in_html(text, session, min_side, delay, base_url=None, base_dir=None):
    seen = set()
    for match in IMAGE_URL.finditer(text):
        ref = match.group(1).replace("\\/", "/")
        if ref.startswith("//"):
            ref = "https:" + ref
        if base_url:
            ref = urljoin(base_url, ref)
        if ref in seen:
            continue
        seen.add(ref)
        try:
            if re.match(r"https?://", ref):
                data = session.get(ref, timeout=60)
                data.raise_for_status()
                image = Image.open(io.BytesIO(data.content))
                time.sleep(delay)
            else:
                image = Image.open(base_dir / unquote(ref.split("?")[0]))
            image.load()
        except Exception:
            continue
        # Thumbnails, avatars and banners are far smaller than a page scan.
        if min(image.size) >= min_side:
            yield image
