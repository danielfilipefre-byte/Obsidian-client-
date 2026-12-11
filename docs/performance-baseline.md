# Performance baseline and profiling protocol

## Status

No gameplay performance measurements are published yet. The repository CI compiles and tests the Fabric mod but does not run a Minecraft client. This sandbox has no local JDK or installed game profile, so startup, frame-time, allocation, and memory values must remain **unmeasured** until a developer captures them on real hardware. Do not replace the empty result table with estimates or CI build timings.

## Reproducible test matrix

For every captured baseline, record the exact commit SHA, Minecraft/Fabric/Java versions, OS, CPU, GPU and driver, memory, display resolution/refresh rate, render distance, graphics preset, power mode, and the complete mod list. Keep the machine plugged in, close unrelated heavy workloads, and use the same profile for baseline and comparison.

Run each configuration three times after one warm-up launch. For frame-time results, collect at least five minutes of steady-state gameplay in a repeatable scene (same world, location, camera direction, and player motion). Capture both an idle scene and representative movement. Report p50, p95, and p99 frame time in milliseconds; do not substitute average FPS for frame-time percentiles. Record GC/allocation data and heap use over the same interval.

| Commit | Hardware / OS | MC / Loader / Java | Mods and scene | Startup (s), 3 runs | Frame time p50 / p95 / p99 (ms) | Allocation rate (MB/s) | Heap used min / max (MB) | Profile artifact / notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Not measured | — | 1.21.1 / Fabric / 21 target | A live, reproducible game profile is not available in CI or this sandbox. | — | — | — | — | Capture before making performance claims. |

## Capture procedure

1. Build the exact client revision with `cd client && ./gradlew build` and install that JAR in a clean, version-pinned 1.21.1 profile. Do not include worlds, assets, accounts, or other user data in the report.
2. Capture startup wall-clock time from process launch until the world is interactive. Repeat three times; report all runs, not only the fastest.
3. Use Java Flight Recorder (JFR) against the Minecraft Java process for CPU, allocation, and GC data. With a JDK 21 `jcmd`, start a recording on the game PID with `jcmd <pid> JFR.start name=obsidian-settings settings=profile duration=5m filename=obsidian-settings.jfr`; for controlled gameplay, omit `duration` and stop after the interval using `jcmd <pid> JFR.stop name=obsidian-settings filename=obsidian-settings.jfr`. Keep recordings local unless sanitized and explicitly reviewed; JFR data may contain paths and machine details.
4. Collect frame-time percentiles using a documented, version-pinned profiler/capture tool compatible with the tested renderer. Include tool version and settings. Do not treat the FPS HUD as a frame-time profiler.
5. Repeat with the client mod disabled using the same scene and settings. Compare medians across the three runs and report the delta plus spread. Attribute changes only after profiling shows a plausible cause.
6. Store the written results and sanitized summary in the repository; do not commit raw JFR recordings, game logs, worlds, or personal machine data.

## Optimization acceptance

Only optimize a demonstrated bottleneck. Preserve correctness and compatibility first. For each optimization, record the before/after commit, test matrix, raw-run summary, profiler evidence, and any regression trade-off. A performance claim requires the hardware, game build, mod set, capture method, and measurements beside it. No “zero allocation,” universal FPS gain, or guaranteed frame-pacing claims are accepted without evidence.
