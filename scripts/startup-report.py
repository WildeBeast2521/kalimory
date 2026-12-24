#!/usr/bin/env python3
"""Turns a cold-start Macrobenchmark result into a short Markdown table.

    python3 -I scripts/startup-report.py <...-benchmarkData.json>

It reads StartupBenchmark's coldStartWithoutProfile and coldStartWithProfile runs (time to initial
display) and prints the median, fastest and slowest, and what the Baseline Profile saves. Emulator
numbers vary from run to run and are only comparable with each other; read them as a trend.

Frame times are added when the result has them (API 31+), and the APK's size when the
benchmarkRelease APK has been built.
"""
import json
import pathlib
import subprocess
import sys


def frame_times(data: dict) -> None:
    rows = [(f"{b['name']}", key, value) for b in data.get("benchmarks", [])
            for key, value in b.get("sampledMetrics", {}).items() if key.startswith("frame")]
    if not rows:
        return
    print("\n### Frame times\n")
    print("| Journey | Metric | P50 | P90 | P95 | P99 |")
    print("|---|---|---:|---:|---:|---:|")
    for name, key, value in rows:
        print(f"| {name} | {key} | " + " | ".join(f"{value[p]:.1f}" for p in ("P50", "P90", "P95", "P99")) + " |")


def apk_size() -> None:
    root = pathlib.Path(__file__).resolve().parent.parent
    for apk in sorted(root.glob("app/build/outputs/apk/benchmarkRelease/*.apk")):
        print(flush=True)
        subprocess.run([sys.executable, "-I", str(root / "scripts/apk-size-report.py"), str(apk)], check=True)


def main() -> None:
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    data = json.load(open(sys.argv[1], encoding="utf-8"))
    device = data.get("context", {}).get("build", {})
    runs = {}
    for benchmark in data.get("benchmarks", []):
        metric = benchmark.get("metrics", {}).get("timeToInitialDisplayMs")
        if metric:
            runs[benchmark["name"]] = metric
    rows = [("Without the Baseline Profile", runs.get("coldStartWithoutProfile")),
            ("With the Baseline Profile", runs.get("coldStartWithProfile"))]
    print("### Cold start (time to first display)\n")
    print(f"Device: {device.get('model', 'unknown')}, API {device.get('version', {}).get('sdk', '?')}. "
          "Emulator numbers vary between runs; compare them with other runs, not with phones.\n")
    print("| | Median | Fastest | Slowest | Runs |")
    print("|---|---:|---:|---:|---:|")
    for label, metric in rows:
        if metric is None:
            print(f"| {label} | not measured | | | |")
        else:
            print(f"| {label} | {metric['median']:.0f} ms | {metric['minimum']:.0f} ms | "
                  f"{metric['maximum']:.0f} ms | {len(metric.get('runs', []))} |")
    without, with_profile = rows[0][1], rows[1][1]
    if without and with_profile and without["median"] > 0:
        saved = without["median"] - with_profile["median"]
        share = abs(saved) / without["median"]
        if saved >= 0:
            print(f"\nThe Baseline Profile saves {saved:.0f} ms ({share:.0%}) at the median.")
        else:
            print(f"\nWith the Baseline Profile the median is {-saved:.0f} ms ({share:.0%}) slower in this run.")
    frame_times(data)
    apk_size()


if __name__ == "__main__":
    main()
