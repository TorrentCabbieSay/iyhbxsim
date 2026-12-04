"""Draw a tiny original three-page sample comic (and a gallery page for it) to try the tool on."""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

# First font that exists: Linux, Windows, macOS.
FONTS = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "C:/Windows/Fonts/arialbd.ttf",
    "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
]
FONT = next(f for f in FONTS if Path(f).exists())
PAGES = [
    [((620, 80), "ДОБРОЕ УТРО!\nТЫ УЖЕ ПРОСНУЛСЯ?"), ((80, 160), "ЕЩЁ НЕТ...\nДАЙ МНЕ ПЯТЬ МИНУТ."),
     ((420, 1050), "ЗАВТРАК ОСТЫНЕТ!")],
    [],
    [((560, 120), "GOOD MORNING!\nARE YOU AWAKE?"), ((90, 900), "FIVE MORE\nMINUTES, PLEASE.")],
]


def main(out_dir):
    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    font = ImageFont.truetype(FONT, 36)
    for number, bubbles in enumerate(PAGES, 1):
        page = Image.new("RGB", (1100, 1500), "white")
        draw = ImageDraw.Draw(page)
        draw.rectangle((20, 20, 1080, 1480), outline="black", width=6)
        draw.ellipse((400, 500, 700, 800), outline="black", width=6)
        for (x, y), text in bubbles:
            box = draw.multiline_textbbox((x, y), text, font=font)
            draw.rounded_rectangle((box[0] - 30, box[1] - 30, box[2] + 30, box[3] + 30),
                                   radius=40, outline="black", width=4)
            draw.multiline_text((x, y), text, font=font, fill="black")
        page.save(out / f"page{number}.png")
    Image.new("RGB", (120, 160), "gray").save(out / "thumb.jpg")
    (out / "index.html").write_text(
        '<html><body><img src="thumb.jpg">'
        + "".join(f'<img data-src="page{n}.png">' for n in range(1, len(PAGES) + 1))
        + "</body></html>"
    )


if __name__ == "__main__":
    main(sys.argv[1])
