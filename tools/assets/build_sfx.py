#!/usr/bin/env python3
"""Generate 10 lightweight retro arcade WAV sound effects for Lorenzo (stdlib only)."""
import math
import os
import random
import struct
import wave

OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "android", "assets", "data")
SR = 44100


def write_wav(name, samples, gain=0.62):
    os.makedirs(OUT_DIR, exist_ok=True)
    peak = max((abs(s) for s in samples), default=1.0) or 1.0
    scale = (gain * 32767.0) / peak
    path = os.path.join(OUT_DIR, name)
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        frames = bytearray()
        for s in samples:
            v = int(max(-32767, min(32767, s * scale)))
            frames += struct.pack("<h", v)
        wf.writeframes(bytes(frames))
    print(f"wrote {name} ({len(samples)} samples, {len(samples) / SR:.2f}s)")


def env_ad(i, n, attack=0.008):
    t = i / SR
    dur = n / SR
    if t < attack:
        return t / max(1e-5, attack)
    return max(0.0, 1.0 - (t - attack) / max(1e-5, dur - attack))


def make_jump():
    n = int(SR * 0.13)
    out = []
    phase = 0.0
    for i in range(n):
        u = i / n
        freq = 220.0 + 340.0 * (u ** 0.75)
        phase += 2.0 * math.pi * freq / SR
        s = 0.75 * math.sin(phase) + 0.25 * math.sin(2.0 * phase)
        out.append(s * env_ad(i, n, 0.006))
    return out


def make_land():
    n = int(SR * 0.09)
    rng = random.Random(1)
    out = []
    phase = 0.0
    for i in range(n):
        u = i / n
        freq = 125.0 * (1.0 - 0.55 * u)
        phase += 2.0 * math.pi * freq / SR
        noise = (rng.random() * 2.0 - 1.0) * math.exp(-u * 14.0)
        s = (0.7 * math.sin(phase) + 0.3 * noise) * math.exp(-u * 9.0)
        out.append(s)
    return out


def make_bounce():
    n = int(SR * 0.26)
    out = []
    phase = 0.0
    for i in range(n):
        u = i / n
        wobble = math.sin(2.0 * math.pi * 18.0 * u * 0.26) * 55.0 * (1.0 - u)
        freq = 200.0 + 480.0 * (u ** 0.6) + wobble
        phase += 2.0 * math.pi * freq / SR
        s = 0.72 * math.sin(phase) + 0.28 * (1.0 if math.sin(phase) > 0 else -1.0) * 0.45
        out.append(s * env_ad(i, n, 0.005))
    return out


def make_crumble():
    n = int(SR * 0.24)
    rng = random.Random(2)
    out = []
    lp = 0.0
    for i in range(n):
        u = i / n
        raw = rng.random() * 2.0 - 1.0
        lp = 0.72 * lp + 0.28 * raw
        crack = 1.0 if (i % 2800 < 500 or (0.35 < u < 0.42)) else 0.55
        s = lp * crack * math.exp(-u * 5.0)
        out.append(s)
    return out


def make_fake():
    n = int(SR * 0.22)
    rng = random.Random(3)
    out = []
    phase = 0.0
    lp = 0.0
    for i in range(n):
        u = i / n
        freq = 680.0 * (1.0 - 0.65 * u)
        phase += 2.0 * math.pi * freq / SR
        raw = rng.random() * 2.0 - 1.0
        lp = 0.85 * lp + 0.15 * raw
        s = (0.35 * math.sin(phase) + 0.85 * lp) * math.exp(-u * 6.5) * env_ad(i, n, 0.01)
        out.append(s)
    return out


def make_bonk():
    n = int(SR * 0.14)
    out = []
    phase = 0.0
    for i in range(n):
        u = i / n
        freq = 170.0 * (1.0 - 0.52 * u) + 30.0 * math.sin(u * 40.0)
        phase += 2.0 * math.pi * freq / SR
        s = math.tanh(1.6 * math.sin(phase)) * math.exp(-u * 10.0)
        out.append(s)
    return out


def make_special():
    notes = [523.25, 659.25, 783.99, 1046.50]
    seg = int(SR * 0.075)
    tail = int(SR * 0.22)
    out = [0.0] * (seg * len(notes) + tail)
    for idx, freq in enumerate(notes):
        start = idx * seg
        dur = (seg * 2) if idx < len(notes) - 1 else tail
        for i in range(dur):
            if start + i >= len(out):
                break
            t = i / SR
            a = min(1.0, t / 0.008) * math.exp(-t * (6.0 if idx < 3 else 4.2))
            val = (0.75 * math.sin(2.0 * math.pi * freq * t)
                   + 0.25 * math.sin(2.0 * math.pi * freq * 2.0 * t)) * a
            out[start + i] += val
    return out


def make_border():
    notes = [392.00, 493.88, 587.33, 783.99]
    n = int(SR * 0.55)
    out = [0.0] * n
    for idx, freq in enumerate(notes):
        offset = int(idx * SR * 0.08)
        for i in range(offset, n):
            t = (i - offset) / SR
            a = min(1.0, t / 0.015) * math.exp(-t * 3.8)
            out[i] += (0.7 * math.sin(2.0 * math.pi * freq * t)
                       + 0.3 * math.sin(2.0 * math.pi * freq * 1.5 * t)) * a
    return out


def make_low_lard():
    n = int(SR * 0.24)
    out = []
    for i in range(n):
        t = i / SR
        if 0.0 <= t < 0.085:
            u = t / 0.085
            s = math.sin(2.0 * math.pi * 240.0 * t) * math.sin(math.pi * u)
        elif 0.125 <= t < 0.215:
            u = (t - 0.125) / 0.09
            s = math.sin(2.0 * math.pi * 195.0 * t) * math.sin(math.pi * u)
        else:
            s = 0.0
        out.append(s)
    return out


def make_oink():
    n = int(SR * 0.28)
    out = []
    phase = 0.0
    for i in range(n):
        u = i / n
        base = 240.0 + 180.0 * math.sin(math.pi * (u ** 0.75))
        raspy = math.sin(2.0 * math.pi * 34.0 * u * 0.28)
        freq = base + 35.0 * raspy
        phase += 2.0 * math.pi * freq / SR
        s = math.tanh(2.1 * (0.7 * math.sin(phase) + 0.35 * math.sin(2.0 * phase)))
        out.append(s * (0.65 + 0.35 * raspy) * math.sin(math.pi * u) ** 0.6)
    return out


if __name__ == "__main__":
    write_wav("sfx_jump.wav", make_jump(), 0.50)
    write_wav("sfx_land.wav", make_land(), 0.42)
    write_wav("sfx_bounce.wav", make_bounce(), 0.60)
    write_wav("sfx_crumble.wav", make_crumble(), 0.55)
    write_wav("sfx_fake.wav", make_fake(), 0.48)
    write_wav("sfx_bonk.wav", make_bonk(), 0.58)
    write_wav("sfx_special.wav", make_special(), 0.60)
    write_wav("sfx_border.wav", make_border(), 0.58)
    write_wav("sfx_low_lard.wav", make_low_lard(), 0.48)
    write_wav("sfx_oink.wav", make_oink(), 0.62)
