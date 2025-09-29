# Telemetry Lab — One‑Pager

A tiny app that simulates an on‑device “edge inference” loop and shows how to keep UI smooth while doing real CPU work.

What it does
- Start/Stop: runs a 20 Hz frame loop (10 Hz if Battery Saver).
- Compute Load (1–5): repeats a 3×3 convolution N times on a 256×256 float buffer off the main thread.
- Dashboard: current frame latency, moving average, Jank % (last 30s), jank frames.
- Foreground Service with a visible notification and Android 14 FGS type dataSync.

Threading & backpressure (how I kept things smooth)
- Compute thread: All math runs on Dispatchers.Default inside TelemetryManager. The UI thread never does work.
- Framerate: The loop ticks at fixed Hz (20/10). Work is time‑sliced by delaying to the next tick; no busy loops.
- Backpressure: Each finished frame posts just a small summary (latency, stats) into a Channel. A single collector updates a bounded moving average list. That means we never push huge arrays or spam recompositions.
- Compose hygiene: UI reads StateFlow and derives display text via derivedStateOf so recompositions stay cheap; lists use stable keys.

Why Foreground Service (FGS) over WorkManager
- This workload is user‑initiated, interactive, and long‑running while the app is in foreground. FGS is the right primitive when the user expects continuous work with a visible notification and immediate Start/Stop.
- WorkManager shines for deferrable, guaranteed background work (app not in foreground, OS can batch). Our use case needs realtime-ish cadence (20 Hz), tight user control, and visible state—so FGS fits better. If we ever add a batch/offline variant, we’d run it as a foreground WorkManager job for the duration of the burst.
- FGS type: dataSync. We’re “processing/transforming” sensor-like data. It’s Android 14 compliant and doesn’t require special exemptions. Alternatives like connectedDevice would fit only if we were tied to a tethered accessory.

Battery saver behavior
- If Battery Saver is ON: drop to 10 Hz and reduce compute load by 1 (floor 1). A small banner shows “Power‑save mode”.

JankStats result (load = 2, 30s window)
- From Logcat (example on a mid‑tier device):

```text path=null start=null
[14:20:10.412] Telemetry: jank=3.2% (janky=58 / frames=1800) load=2 hz=20 avgLatency=7.8ms
```

How to reproduce

https://github.com/user-attachments/assets/a9d7fb5f-36ef-463d-9883-adc4d521f5e0


1) Launch the app, tap Start, set Compute Load = 2. Let it run ~30s.
2) Watch the Jank % on screen, or in Logcat filter by tag: Telemetry.

Build & run
- Android Studio: Run app (API 24+). On Android 13+, allow notifications.
- CLI: .\gradlew.bat :app:installDebug

Notes
- Kernel is fixed (simple 3×3). Arrays are randomized per frame to avoid “free” cache reuse.
- Moving average uses a bounded list; we only keep small doubles, never the big buffers.
