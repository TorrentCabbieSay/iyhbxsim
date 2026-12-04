"""Narrate a page with a neural voice, leaving pauses to look at the artwork."""
import asyncio
import re
import subprocess
import wave
from pathlib import Path

import edge_tts

SAMPLE_RATE = 44100
DEFAULT_VOICES = {"ru": "ru-RU-SvetlanaNeural", "en": "en-US-AriaNeural"}


def pick_voice(text, voices):
    letters = [c for c in text if c.isalpha()]
    cyrillic = sum(bool(re.match(r"[а-яёА-ЯЁ]", c)) for c in letters)
    return voices["ru"] if letters and cyrillic > len(letters) / 2 else voices["en"]


async def _speak(text, voice, rate, mp3_path):
    for attempt in range(3):
        try:
            await edge_tts.Communicate(text, voice, rate=rate).save(str(mp3_path))
            return
        except Exception:
            if attempt == 2:
                raise
            await asyncio.sleep(2 * (attempt + 1))


def _silence(seconds):
    return b"\x00\x00" * int(SAMPLE_RATE * seconds)


def narrate_page(bubbles, wav_path, voices, rate, lead_in, gap, tail, min_seconds):
    """Write the page's narration to wav_path and return its length in seconds."""
    wav_path = Path(wav_path)
    audio = _silence(lead_in)
    for index, text in enumerate(bubbles):
        mp3_path = wav_path.with_suffix(f".{index}.mp3")
        asyncio.run(_speak(text, pick_voice(text, voices), rate, mp3_path))
        pcm = subprocess.run(
            ["ffmpeg", "-v", "error", "-i", str(mp3_path), "-f", "s16le", "-ac", "1",
             "-ar", str(SAMPLE_RATE), "-"],
            check=True, capture_output=True,
        ).stdout
        mp3_path.unlink()
        if index:
            audio += _silence(gap)
        audio += pcm
    audio += _silence(tail)
    shortfall = min_seconds - len(audio) / 2 / SAMPLE_RATE
    if shortfall > 0:
        audio += _silence(shortfall)

    with wave.open(str(wav_path), "wb") as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(SAMPLE_RATE)
        out.writeframes(audio)
    return len(audio) / 2 / SAMPLE_RATE
