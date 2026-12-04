"""Render one clip per page and join the clips into the final video."""
import subprocess
from pathlib import Path


def render_page(image_path, wav_path, seconds, clip_path, width, height):
    fit = (
        f"scale={width}:{height}:force_original_aspect_ratio=decrease,"
        f"pad={width}:{height}:(ow-iw)/2:(oh-ih)/2,setsar=1,format=yuv420p"
    )
    subprocess.run(
        ["ffmpeg", "-v", "error", "-y", "-loop", "1", "-framerate", "25", "-i", str(image_path),
         "-i", str(wav_path), "-vf", fit, "-c:v", "libx264", "-tune", "stillimage",
         "-c:a", "aac", "-b:a", "160k", "-ar", "44100", "-ac", "2",
         "-t", f"{seconds:.3f}", str(clip_path)],
        check=True,
    )


def join(clip_paths, output_path):
    listing = Path(clip_paths[0]).parent / "clips.txt"
    listing.write_text(
        "".join(f"file '{Path(p).resolve().as_posix()}'\n" for p in clip_paths), "utf-8"
    )
    subprocess.run(
        ["ffmpeg", "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", str(listing),
         "-c", "copy", "-movflags", "+faststart", str(output_path)],
        check=True,
    )
