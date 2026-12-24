"""Synthesises the app's workout sounds (the "ember and glacier" set) as 44.1 kHz mono WAV files.

Warm tines carry the work cues and falling ice marks a finished
set, so the ear can tell the two apart. The sounds are our own work, made by this script: pure Python,
no samples, deterministic (seeded noise), all tuned to D major so they read as one family. scripts/sounds/build-sounds.sh encodes them into res/raw.

    python3 scripts/sounds/generate_workout_sounds.py <output-dir>
"""
import math, os, random, struct, sys, wave

SR = 44100


def silence(sec):
    return [0.0] * int(SR * sec)


def mix(*tracks):
    n = max(len(t) for t in tracks)
    return [sum(t[i] for t in tracks if i < len(t)) for i in range(n)]


def at(track, sec, total=None):
    pad = [0.0] * int(SR * sec)
    return pad + track


def normalise(x, peak_db):
    peak = max(abs(v) for v in x) or 1.0
    g = 10 ** (peak_db / 20) / peak
    return [v * g for v in x]


def fade_tail(x, sec=0.01):
    n = int(SR * sec)
    for i in range(1, n + 1):
        if i <= len(x):
            x[-i] *= (i - 1) / n
    return x


def fade_out(x, sec):
    """A smooth (raised-cosine) release over the last sec seconds, so a ringing bell dies away
    instead of stopping mid-ring."""
    n = min(len(x), int(SR * sec))
    start = len(x) - n
    for i in range(n):
        x[start + i] *= 0.5 * (1 + math.cos(math.pi * i / n))
    return x


def partials(freq, ratios, amps, decays, dur, attack=0.002):
    """Sum of decaying sine partials: the basis for mallets and bells."""
    n = int(SR * dur)
    out = [0.0] * n
    a_n = max(1, int(SR * attack))
    for r, a, d in zip(ratios, amps, decays):
        f = freq * r
        if f > SR / 2.2:
            continue
        w = 2 * math.pi * f / SR
        k = math.exp(-1.0 / (SR * d))
        env = a
        for i in range(n):
            att = min(1.0, i / a_n)
            out[i] += math.sin(w * i) * env * att
            env *= k
    return out


def noise_click(dur, decay, seed, lowpass=0.35):
    rnd = random.Random(seed)
    n = int(SR * dur)
    out, prev, env = [], 0.0, 1.0
    k = math.exp(-1.0 / (SR * decay))
    for _ in range(n):
        v = rnd.uniform(-1, 1)
        prev = prev + lowpass * (v - prev)
        out.append(prev * env)
        env *= k
    return out


def fit(x, sec):
    n = int(SR * sec)
    return (x + [0.0] * n)[:n]


# ---- instruments -------------------------------------------------------
# [ring] is how long the fundamental takes to fall to 1/e, in seconds.

def ember(freq, dur, ring):
    """A warm tine."""
    return partials(freq, [1, 2, 3, 6.27], [1, 0.55, 0.3, 0.1], [ring, ring * 0.6, ring * 0.3, ring * 0.08], dur, attack=0.004)


def ice(freq, dur, ring):
    """A glassy strike with a slow beat between two close partials."""
    return partials(freq, [1, 1.003, 2.32, 4.25], [0.6, 0.4, 0.35, 0.15], [ring, ring, ring * 0.5, ring * 0.2], dur, attack=0.001)


def crackle():
    """Four small sparks under the start cue."""
    return [at([v * 0.18 for v in noise_click(0.012, 0.002, 20 + i, lowpass=0.8)], t) for i, t in enumerate((0.10, 0.17, 0.29, 0.46))]


# D major pitches
D5, A5, D6, E6, Fs6, A6 = 587.33, 880.0, 1174.66, 1318.51, 1479.98, 1760.0

# One sound per moment. The more often a sound plays, the shorter and quieter it is.
SOUNDS = {
    # Last three seconds of any countdown.
    "countdown": lambda: normalise(ice(E6, 0.22, 0.05), -1),
    # A set or work phase starts: two warm notes a fifth apart. It fades over the last 0.6 s.
    "go": lambda: normalise(fade_out(fit(mix(ember(D5, 1.4, 0.40), at(ember(A5, 1.3, 0.36), 0.06), *crackle()), 1.4), 0.6), -1),
    # Target reached or hold finished: three notes of ice falling to D, fading over the last 0.55 s.
    "set_done": lambda: normalise(fade_out(fit(mix(
        [v * 0.8 for v in ice(A6, 0.6, 0.16)], at([v * 0.9 for v in ice(Fs6, 0.8, 0.2)], 0.14), at(ice(D6, 1.17, 0.40), 0.28)), 1.45), 0.55), -1),
    # Each rep, when the count sound is on: short and soft, so thirty in a row stay light.
    "rep": lambda: normalise(ember(D6, 0.06, 0.022), -7),
    # Every few seconds of a hold, when that sound is on.
    "hold_tick": lambda: normalise(ember(D5, 0.16, 0.04), -4),
}


def write(path, x):
    x = fade_tail(list(x))
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", max(-32767, min(32767, int(v * 32767)))) for v in x))


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    for name, make in SOUNDS.items():
        x = make()
        # The longer cues must die away: their last 50 ms stay below 1 % of the peak.
        if name in ("go", "set_done"):
            tail = max(abs(v) for v in x[-int(SR * 0.05):])
            assert tail < 0.01 * max(abs(v) for v in x), f"{name} ends abruptly"
        write(os.path.join(out, name + ".wav"), x)
