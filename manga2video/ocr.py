"""Read the text on each page and split it into speech bubbles in reading order."""
import re


def load_reader(languages):
    import easyocr

    return easyocr.Reader(languages, gpu=False, verbose=False)


def read_page(reader, image_path, reading_order="rtl", min_confidence=0.3):
    """Return the page's bubbles as a list of strings, in reading order."""
    from PIL import Image

    width, height = Image.open(image_path).size
    lines = []
    for box, text, confidence in reader.readtext(str(image_path)):
        if confidence < min_confidence or not re.search(r"\w", text):
            continue
        xs, ys = [p[0] for p in box], [p[1] for p in box]
        lines.append({"x0": min(xs), "y0": min(ys), "x1": max(xs), "y1": max(ys), "text": text})

    bubbles = _group(lines)
    band = height * 0.2
    sign = -1 if reading_order == "rtl" else 1
    bubbles.sort(key=lambda b: (int((b["y0"] + b["y1"]) / 2 // band), sign * (b["x0"] + b["x1"])))
    return [t for t in (clean(b["text"]) for b in bubbles) if t]


def _group(lines):
    """Merge text lines that sit directly under each other into one bubble."""
    parent = list(range(len(lines)))

    def find(i):
        while parent[i] != i:
            parent[i] = parent[parent[i]]
            i = parent[i]
        return i

    for i, a in enumerate(lines):
        for j in range(i + 1, len(lines)):
            b = lines[j]
            line_height = min(a["y1"] - a["y0"], b["y1"] - b["y0"])
            vertical_gap = max(a["y0"], b["y0"]) - min(a["y1"], b["y1"])
            horizontal_gap = max(a["x0"], b["x0"]) - min(a["x1"], b["x1"])
            stacked = vertical_gap < 0.8 * line_height and horizontal_gap < 0
            same_line = vertical_gap < 0 and horizontal_gap < 0.8 * line_height
            if stacked or same_line:
                parent[find(i)] = find(j)

    groups = {}
    for i, line in enumerate(lines):
        groups.setdefault(find(i), []).append(line)

    bubbles = []
    for members in groups.values():
        # Order word boxes row by row; boxes on one row rarely share an exact top edge.
        members.sort(key=lambda m: m["y0"] + m["y1"])
        rows = []
        for m in members:
            if rows and (m["y0"] + m["y1"]) / 2 < rows[-1][0]["y1"]:
                rows[-1].append(m)
            else:
                rows.append([m])
        for row in rows:
            row.sort(key=lambda m: m["x0"])
        bubbles.append(
            {
                "x0": min(m["x0"] for m in members),
                "y0": min(m["y0"] for m in members),
                "x1": max(m["x1"] for m in members),
                "y1": max(m["y1"] for m in members),
                "text": "\n".join(" ".join(m["text"] for m in row) for row in rows),
            }
        )
    return bubbles


# Latin letters the reader tends to output in place of look-alike Cyrillic ones.
LOOKALIKES = str.maketrans("ABCEHKMOPTXYaceopxyhkmtb", "АВСЕНКМОРТХУасеорхункмтв")


def clean(text):
    text = re.sub(r"(\w)-\n(\w)", r"\1\2", text)  # words hyphenated across lines
    text = re.sub(r"\s+", " ", text).strip()
    text = re.sub(r"\s+([.,!?:;…])", r"\1", text)
    letters = [c for c in text if c.isalpha()]
    if len(letters) < 2:
        return ""
    if sum("а" <= c.lower() <= "я" or c in "ёЁ" for c in letters) > len(letters) / 2:
        text = text.translate(LOOKALIKES)
    # Manga lettering is all caps, which a voice may spell out letter by letter.
    if sum(c.isupper() for c in letters) > 0.7 * len(letters):
        text = re.sub(r"(^|[.!?…]\s+)(\w)", lambda m: m.group(1) + m.group(2).upper(), text.lower())
    return text
