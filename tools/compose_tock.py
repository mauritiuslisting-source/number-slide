# Generates the soft wooden "tock" played when a tile slides.
import numpy as np, wave, sys
SR = 44100
t = np.arange(int(0.12 * SR)) / SR
rng = np.random.default_rng(3)
body = 0.8 * np.sin(2 * np.pi * 620 * t) * np.exp(-t / 0.028) \
     + 0.35 * np.sin(2 * np.pi * 1240 * t * 1.003) * np.exp(-t / 0.012) \
     + 0.25 * np.sin(2 * np.pi * 310 * t) * np.exp(-t / 0.04)
noise = rng.normal(0, 1, len(t))
noise = np.convolve(noise, np.ones(12) / 12, mode="same") * np.exp(-t / 0.004) * 0.5
s = (body + noise) * np.minimum(1, t / 0.0015)
s = s / np.max(np.abs(s)) * 0.6
with wave.open(sys.argv[1], "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((s * 32767).astype("<i2").tobytes())
