import { describe, expect, it } from "vitest";
import { buildBubbles, orderBubbles, toSpokenText, type OcrLine } from "./bubbles";

const line = (text: string, x0: number, y0: number, w = 200, h = 30): OcrLine => ({
  text,
  box: { x0, y0, x1: x0 + w, y1: y0 + h },
});

describe("toSpokenText", () => {
  it("turns capital lettering into sentences", () => {
    expect(toSpokenText(["WAIT! I THINK", "I'M LOST...", "IS IT HERE?"])).toBe(
      "Wait! I think I'm lost… Is it here?",
    );
  });

  it("re-joins words hyphenated across lines", () => {
    expect(toSpokenText(["THIS IS UNBE-", "LIEVABLE"])).toBe("This is unbelievable");
  });

  it("handles Russian lettering without English-only fixes", () => {
    expect(toSpokenText(["ЭЙ! ТЫ СЛЫШАЛ", "ЭТОТ ШУМ?"], "ru")).toBe("Эй! Ты слышал этот шум?");
    expect(toSpokenText(["1 ГОД НАЗАД..."], "ru")).toBe("1 год назад…");
  });

  it("leaves mixed-case text alone", () => {
    expect(toSpokenText(["Tokyo is far", "from NASA."])).toBe("Tokyo is far from NASA.");
  });
});

describe("buildBubbles", () => {
  it("groups stacked lines and reads right to left, top to bottom", () => {
    const lines = [
      line("LEFT TOP", 100, 100),
      line("SECOND LINE", 110, 135),
      line("RIGHT TOP", 700, 120),
      line("BOTTOM", 400, 600),
    ];
    expect(buildBubbles(lines, "rtl").map((b) => b.text)).toEqual([
      "Right top",
      "Left top second line",
      "Bottom",
    ]);
    expect(buildBubbles(lines, "ltr")[0].text).toBe("Left top second line");
  });

  it("joins loosely spaced lines only when they share a bubble outline", () => {
    const loose = (region?: number) => [
      { ...line("FIRST LINE", 100, 100), region },
      { ...line("SECOND LINE", 100, 165), region },
    ];
    expect(buildBubbles(loose(7), "rtl")).toHaveLength(1);
    expect(buildBubbles(loose(), "rtl")).toHaveLength(2);
  });

  it("drops unpronounceable OCR noise", () => {
    expect(buildBubbles([line("|/ ;", 0, 0), line("HELLO", 500, 500)], "rtl")).toHaveLength(1);
  });
});

describe("orderBubbles", () => {
  it("keeps a tall bubble in the row it starts in", () => {
    const tall = { id: "tall", box: { x0: 600, y0: 0, x1: 800, y1: 300 } };
    const small = { id: "small", box: { x0: 100, y0: 150, x1: 300, y1: 200 } };
    const below = { id: "below", box: { x0: 700, y0: 320, x1: 800, y1: 360 } };
    expect(orderBubbles([below, small, tall], "rtl").map((b) => b.id)).toEqual(["tall", "small", "below"]);
  });
});
