#!/usr/bin/env python3
"""Regenerate the EV9-inspired keypad tones in app/src/main/res/raw."""

import math
import os
import struct
import wave

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "raw")
SR = 44100


def write_wav(path, samples):
    with wave.open(path, "w") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(SR)
        frames = b"".join(
            struct.pack("<h", max(-32767, min(32767, int(sample * 32767))))
            for sample in samples
        )
        wav.writeframes(frames)


def envelope(i, n, attack=0.004, release=0.08):
    t = i / SR
    dur = n / SR
    a = min(1.0, t / attack) if attack > 0 else 1.0
    rel_start = max(0.0, dur - release)
    r = 1.0 if t < rel_start else max(0.0, 1.0 - (t - rel_start) / release)
    return a * r


def synth(duration, partials, attack=0.003, release=0.07, noise=0.0, noise_decay=0.02):
    n = int(SR * duration)
    samples = []
    for i in range(n):
        t = i / SR
        sample = 0.0
        for freq, amp, decay in partials:
            sample += amp * math.sin(2 * math.pi * freq * t) * math.exp(-t / decay)
        if noise:
            nse = math.sin(i * 12.9898) * 43758.5453
            nse = nse - math.floor(nse)
            sample += noise * (nse * 2 - 1) * math.exp(-t / noise_decay)
        samples.append(sample * envelope(i, n, attack, release))
    peak = max(1e-9, max(abs(x) for x in samples))
    return [0.86 * x / peak for x in samples]


def main():
    os.makedirs(OUT, exist_ok=True)
    write_wav(os.path.join(OUT, "digit_tap.wav"), synth(
        0.085,
        [(784.0, 0.55, 0.045), (1174.7, 0.22, 0.03), (1568.0, 0.08, 0.02)],
        attack=0.0015, release=0.05, noise=0.12, noise_decay=0.008,
    ))
    write_wav(os.path.join(OUT, "backspace.wav"), synth(
        0.09,
        [(523.25, 0.5, 0.05), (392.0, 0.28, 0.055), (784.0, 0.1, 0.03)],
        attack=0.002, release=0.055, noise=0.08, noise_decay=0.01,
    ))
    write_wav(os.path.join(OUT, "submit.wav"), synth(
        0.14,
        [(659.25, 0.42, 0.07), (987.77, 0.32, 0.08), (1318.5, 0.16, 0.06)],
        attack=0.003, release=0.08, noise=0.05, noise_decay=0.012,
    ))
    write_wav(os.path.join(OUT, "correct.wav"), synth(
        0.28,
        [(523.25, 0.28, 0.16), (659.25, 0.26, 0.18), (783.99, 0.30, 0.20), (1046.5, 0.18, 0.16)],
        attack=0.006, release=0.14, noise=0.02, noise_decay=0.02,
    ))
    write_wav(os.path.join(OUT, "miss.wav"), synth(
        0.22,
        [(196.0, 0.55, 0.12), (146.83, 0.35, 0.14), (98.0, 0.22, 0.16)],
        attack=0.002, release=0.12, noise=0.18, noise_decay=0.03,
    ))
    print("wrote tones to", OUT)


if __name__ == "__main__":
    main()
