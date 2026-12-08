import React, { useMemo, useState } from 'react';
import { Download, CheckCircle2, ShieldAlert, AlertTriangle } from 'lucide-react';
import { PhoneSimulator, type ScreenId } from './components/PhoneSimulator';
import { CodeExplorer } from './components/CodeExplorer';
import { downloadAndroidProjectZip, getProjectFiles } from './utils/projectFiles';
import { evaluateSignalModel, type SignalInputs } from './utils/signalMath';

const DEFAULT_INPUTS: SignalInputs = {
  ear: 0.3,
  blinkRatePerMin: 15,
  blinkDurationMs: 165,
  browTension: 0.16,
  headYawDeg: 2,
  headPitchDeg: 4,
  faceCount: 1,
  cameraPaused: false,
  sensitivity: 1.0,
  browSustainedSec: 0,
  missingFaceSec: 0,
};

const ACCEPTANCE_ROWS = [
  {
    id: 'F1',
    feature: 'Stealth Floating Mode',
    mechanism: 'FocusPillService + WindowManager TYPE_APPLICATION_OVERLAY (56dp pill, edge-snap)',
    targetFile: 'app/src/main/java/com/neurofocus/ai/overlay/FocusPillService.java',
  },
  {
    id: 'F2',
    feature: 'On-Device Privacy Badge',
    mechanism: 'Zero INTERNET permission + Onboarding explanation + Room wipeAllData()',
    targetFile: 'app/src/main/AndroidManifest.xml',
  },
  {
    id: 'F3',
    feature: 'Fatigue & Cognitive Load Index',
    mechanism: 'C++ rolling 60s PERCLOS + EAR/blink/brow blend + 3-min alert cooldown',
    targetFile: 'app/src/main/cpp/signal_engine.cpp',
  },
  {
    id: 'F4',
    feature: 'Activity vs Distraction Guard',
    mechanism: 'Pitch 15-45° Notes-making suppression, Yaw >30° distraction, >1 face Intruder',
    targetFile: 'app/src/main/java/com/neurofocus/ai/engine/FocusScoreEngine.java',
  },
  {
    id: 'F5',
    feature: 'Adaptive Goal & Pacing Planner',
    mechanism: 'Auto-shrinks 25/5 blocks to 20/7 or 15/10 on fatigue, persisted in DataStore',
    targetFile: 'app/src/main/java/com/neurofocus/ai/util/SettingsStore.java',
  },
  {
    id: 'F6',
    feature: 'Zero-Touch Air Gestures',
    mechanism: 'C++ gestureCode 1 (Head Nod <=700ms) -> Break, 2 (Double Blink <=600ms) -> Snooze',
    targetFile: 'app/src/main/java/com/neurofocus/ai/overlay/OverlayAlertView.java',
  },
  {
    id: 'F7',
    feature: '20-20-20 Eye-Yoga Mini-Game',
    mechanism: '20s near/far/left/right glowing orb sequence with Skip & break logging',
    targetFile: 'app/src/main/java/com/neurofocus/ai/ui/EyeYogaActivity.java',
  },
  {
    id: 'F8',
    feature: 'Focus DNA + 1080x1920 Share Card',
    mechanism: '7-day Room hourly Canvas BarChartView + FileProvider PNG ACTION_SEND',
    targetFile: 'app/src/main/java/com/neurofocus/ai/util/ShareCardRenderer.java',
  },
];

export default function App() {
  const projectFiles = useMemo(() => getProjectFiles(), []);
  const [screen, setScreen] = useState<ScreenId>('live');
  const [inputs, setInputs] = useState<SignalInputs>(DEFAULT_INPUTS);
  const [gestureCode, setGestureCode] = useState<0 | 1 | 2>(0);
  const [alertDismissed, setAlertDismissed] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [lastGestureLog, setLastGestureLog] = useState<string>('None');

  const snapshot = useMemo(
    () => evaluateSignalModel(inputs, gestureCode),
    [inputs, gestureCode]
  );

  const manifestFile = useMemo(
    () => projectFiles.find((f) => f.path.endsWith('AndroidManifest.xml')),
    [projectFiles]
  );
  const hasNoInternetPermission = useMemo(
    () =>
      Boolean(manifestFile) &&
      !manifestFile!.content.includes('android.permission.INTERNET'),
    [manifestFile]
  );

  const applyPreset = (
    name: 'focused' | 'notes' | 'fatigue' | 'brow' | 'distracted' | 'intruder'
  ) => {
    setAlertDismissed(false);
    setGestureCode(0);
    setScreen('live');
    if (name === 'focused') {
      setInputs({ ...DEFAULT_INPUTS, sensitivity: inputs.sensitivity });
    } else if (name === 'notes') {
      setInputs({
        ...DEFAULT_INPUTS,
        headPitchDeg: 28,
        headYawDeg: 4,
        browTension: 0.45,
        sensitivity: inputs.sensitivity,
      });
    } else if (name === 'fatigue') {
      setInputs({
        ...DEFAULT_INPUTS,
        ear: 0.2,
        blinkRatePerMin: 27,
        blinkDurationMs: 310,
        browTension: 0.6,
        sensitivity: inputs.sensitivity,
      });
    } else if (name === 'brow') {
      setInputs({
        ...DEFAULT_INPUTS,
        ear: 0.29,
        browTension: 0.78,
        browSustainedSec: 95,
        sensitivity: inputs.sensitivity,
      });
    } else if (name === 'distracted') {
      setInputs({
        ...DEFAULT_INPUTS,
        headYawDeg: 38,
        sensitivity: inputs.sensitivity,
      });
    } else if (name === 'intruder') {
      setInputs({
        ...DEFAULT_INPUTS,
        faceCount: 2,
        sensitivity: inputs.sensitivity,
      });
    }
  };

  const triggerGesture = (code: 1 | 2) => {
    setGestureCode(code);
    if (code === 1) {
      setLastGestureLog('gestureCode = 1 (Head Nod -> Eye-Yoga Break)');
      setAlertDismissed(true);
      setScreen('eyeyoga');
    } else {
      setLastGestureLog('gestureCode = 2 (Double Blink -> Snooze 5 min)');
      setAlertDismissed(true);
      setScreen('live');
    }
  };

  const handleDownloadZip = async () => {
    setDownloading(true);
    try {
      await downloadAndroidProjectZip();
    } finally {
      setDownloading(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 flex flex-col">
      {/* Three-Zone Single-Row Top Bar */}
      <header className="sticky top-0 z-40 bg-white/95 backdrop-blur-sm border-b border-slate-200">
        <div className="max-w-7xl mx-auto px-6 py-3.5 flex items-center justify-between gap-8">
          <a
            href="#simulator"
            className="text-lg font-bold tracking-tight text-slate-900 whitespace-nowrap shrink-0 font-display"
          >
            NeuroFocus AI
          </a>

          <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-slate-600">
            <a
              href="#simulator"
              className="hover:text-slate-900 hover:underline underline-offset-4 whitespace-nowrap shrink-0"
            >
              Simulator
            </a>
            <a
              href="#signal-engine"
              className="hover:text-slate-900 hover:underline underline-offset-4 whitespace-nowrap shrink-0"
            >
              Signal Engine
            </a>
            <a
              href="#code-explorer"
              className="hover:text-slate-900 hover:underline underline-offset-4 whitespace-nowrap shrink-0"
            >
              Code Explorer
            </a>
            <a
              href="#privacy-audit"
              className="hover:text-slate-900 hover:underline underline-offset-4 whitespace-nowrap shrink-0"
            >
              Privacy Audit
            </a>
          </nav>

          <button
            type="button"
            onClick={handleDownloadZip}
            disabled={downloading}
            className="px-4 py-2 rounded-lg bg-blue-600 text-white text-xs font-semibold hover:bg-blue-700 transition-colors flex items-center gap-2 whitespace-nowrap shrink-0 cursor-pointer disabled:opacity-60"
          >
            <Download className="w-4 h-4" />
            <span>{downloading ? 'Packaging...' : 'Download Project ZIP'}</span>
          </button>
        </div>
      </header>

      <main className="flex-1 max-w-7xl w-full mx-auto px-6 py-8 space-y-12">
        {/* Hero & Interactive Simulator Workbench */}
        <section id="simulator" className="space-y-6">
          <div className="max-w-3xl space-y-2">
            <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
              <span>Java 17</span>
              <span aria-hidden="true">·</span>
              <span>C++17 NDK</span>
              <span aria-hidden="true">·</span>
              <span>CameraX + MediaPipe Face Landmarker</span>
              <span aria-hidden="true">·</span>
              <span>{projectFiles.length} Project Files Ready</span>
            </div>
            <h1 className="text-3xl sm:text-4xl font-bold tracking-tight text-slate-900 [text-wrap:balance]">
              Offline Cognitive Focus &amp; Fatigue Tracker for Android
            </h1>
            <p className="text-sm sm:text-base text-slate-600 leading-relaxed">
              Test the floating Stealth Pill, Activity vs Distraction Guard, zero-touch head gestures, and 1080x1920 Canvas share card below, or inspect and export the complete Gradle + C++17 NDK repository.
            </p>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-stretch">
            {/* Left Column: Android Phone Simulator */}
            <div className="lg:col-span-5 bg-white border border-slate-200 rounded-2xl p-6 flex flex-col justify-center">
              <PhoneSimulator
                screen={screen}
                onScreenChange={setScreen}
                snapshot={snapshot}
                cameraPaused={inputs.cameraPaused}
                onToggleCameraPaused={() =>
                  setInputs((prev) => ({ ...prev, cameraPaused: !prev.cameraPaused }))
                }
                alertDismissed={alertDismissed}
                onDismissAlert={() => setAlertDismissed(true)}
                onSnoozeAlert={() => setAlertDismissed(true)}
                sensitivity={inputs.sensitivity}
                onSensitivityChange={(s) =>
                  setInputs((prev) => ({ ...prev, sensitivity: s }))
                }
              />
            </div>

            {/* Right Column: C++ Signal & Gesture Telemetry Workbench */}
            <div
              id="signal-engine"
              className="lg:col-span-7 bg-white border border-slate-200 rounded-2xl p-6 flex flex-col justify-between space-y-6"
            >
              <div className="space-y-5">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <h2 className="text-lg font-bold text-slate-900">
                      C++ Signal Engine &amp; Guard Simulator
                    </h2>
                    <p className="text-xs text-slate-500">
                      Mirrors <code className="font-mono">NativeEngine.update()</code> and{' '}
                      <code className="font-mono">FocusScoreEngine.evaluate()</code>
                    </p>
                  </div>
                  <div className="text-xs font-medium text-slate-700">
                    Adaptive Block:{' '}
                    <span className="font-mono tabular-nums font-semibold text-blue-600">
                      {snapshot.blockMinutes}m / {snapshot.breakMinutes}m
                    </span>
                  </div>
                </div>

                {/* Preset Scenarios */}
                <div className="space-y-2">
                  <div className="text-xs font-medium text-slate-700">
                    Simulate Study States (F3 / F4 / F5)
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <button
                      type="button"
                      onClick={() => applyPreset('focused')}
                      className="px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 text-xs font-medium text-slate-800 cursor-pointer whitespace-nowrap"
                    >
                      Focused Study
                    </button>
                    <button
                      type="button"
                      onClick={() => applyPreset('notes')}
                      className="px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 text-xs font-medium text-slate-800 cursor-pointer whitespace-nowrap"
                    >
                      Notes Making (Pitch 28°)
                    </button>
                    <button
                      type="button"
                      onClick={() => applyPreset('fatigue')}
                      className="px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 text-xs font-medium text-slate-800 cursor-pointer whitespace-nowrap"
                    >
                      Fatigue Drop
                    </button>
                    <button
                      type="button"
                      onClick={() => applyPreset('brow')}
                      className="px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 text-xs font-medium text-slate-800 cursor-pointer whitespace-nowrap"
                    >
                      Brow Load (90s+)
                    </button>
                    <button
                      type="button"
                      onClick={() => applyPreset('distracted')}
                      className="px-3 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 text-xs font-medium text-slate-800 cursor-pointer whitespace-nowrap"
                    >
                      Distracted (Yaw 38°)
                    </button>
                    <button
                      type="button"
                      onClick={() => applyPreset('intruder')}
                      className="px-3 py-1.5 rounded-lg bg-red-50 hover:bg-red-100 text-xs font-medium text-red-700 border border-red-200 cursor-pointer whitespace-nowrap"
                    >
                      Intruder (2 Faces)
                    </button>
                  </div>
                </div>

                {/* Live Landmark Metric Sliders */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2 border-t border-slate-100">
                  <label className="block space-y-1">
                    <div className="flex justify-between text-xs">
                      <span className="text-slate-600">Eye Aspect Ratio (EAR)</span>
                      <span className="font-mono tabular-nums font-medium">
                        {inputs.ear.toFixed(2)}
                      </span>
                    </div>
                    <input
                      type="range"
                      min={0.14}
                      max={0.36}
                      step={0.01}
                      value={inputs.ear}
                      onChange={(e) => {
                        setAlertDismissed(false);
                        setInputs((p) => ({ ...p, ear: Number(e.target.value) }));
                      }}
                      className="w-full accent-blue-600"
                    />
                  </label>

                  <label className="block space-y-1">
                    <div className="flex justify-between text-xs">
                      <span className="text-slate-600">Brow Tension (0–1)</span>
                      <span className="font-mono tabular-nums font-medium">
                        {inputs.browTension.toFixed(2)}
                      </span>
                    </div>
                    <input
                      type="range"
                      min={0}
                      max={1}
                      step={0.02}
                      value={inputs.browTension}
                      onChange={(e) => {
                        setAlertDismissed(false);
                        setInputs((p) => ({
                          ...p,
                          browTension: Number(e.target.value),
                          browSustainedSec: 95,
                        }));
                      }}
                      className="w-full accent-blue-600"
                    />
                  </label>

                  <label className="block space-y-1">
                    <div className="flex justify-between text-xs">
                      <span className="text-slate-600">Head Pitch (Deg, +Down)</span>
                      <span className="font-mono tabular-nums font-medium">
                        {inputs.headPitchDeg}°
                      </span>
                    </div>
                    <input
                      type="range"
                      min={-25}
                      max={50}
                      step={1}
                      value={inputs.headPitchDeg}
                      onChange={(e) => {
                        setAlertDismissed(false);
                        setInputs((p) => ({ ...p, headPitchDeg: Number(e.target.value) }));
                      }}
                      className="w-full accent-blue-600"
                    />
                  </label>

                  <label className="block space-y-1">
                    <div className="flex justify-between text-xs">
                      <span className="text-slate-600">Head Yaw (Deg)</span>
                      <span className="font-mono tabular-nums font-medium">
                        {inputs.headYawDeg}°
                      </span>
                    </div>
                    <input
                      type="range"
                      min={-50}
                      max={50}
                      step={1}
                      value={inputs.headYawDeg}
                      onChange={(e) => {
                        setAlertDismissed(false);
                        setInputs((p) => ({ ...p, headYawDeg: Number(e.target.value) }));
                      }}
                      className="w-full accent-blue-600"
                    />
                  </label>

                  <label className="block space-y-1">
                    <div className="flex justify-between text-xs">
                      <span className="text-slate-600">Blink Rate (/min)</span>
                      <span className="font-mono tabular-nums font-medium">
                        {inputs.blinkRatePerMin}
                      </span>
                    </div>
                    <input
                      type="range"
                      min={8}
                      max={34}
                      step={1}
                      value={inputs.blinkRatePerMin}
                      onChange={(e) => {
                        setAlertDismissed(false);
                        setInputs((p) => ({
                          ...p,
                          blinkRatePerMin: Number(e.target.value),
                        }));
                      }}
                      className="w-full accent-blue-600"
                    />
                  </label>

                  <label className="block space-y-1">
                    <div className="flex justify-between text-xs">
                      <span className="text-slate-600">Detected Faces</span>
                      <span className="font-mono tabular-nums font-medium">
                        {inputs.faceCount}
                      </span>
                    </div>
                    <input
                      type="range"
                      min={0}
                      max={3}
                      step={1}
                      value={inputs.faceCount}
                      onChange={(e) => {
                        setAlertDismissed(false);
                        setInputs((p) => ({
                          ...p,
                          faceCount: Number(e.target.value),
                          missingFaceSec: Number(e.target.value) === 0 ? 4 : 0,
                        }));
                      }}
                      className="w-full accent-blue-600"
                    />
                  </label>
                </div>

                {/* Zero-Touch Gesture Simulator (F6) */}
                <div className="pt-3 border-t border-slate-100 flex flex-wrap items-center justify-between gap-3">
                  <div className="text-xs text-slate-600">
                    <span className="font-medium text-slate-800">Zero-Touch Air Gestures:</span>{' '}
                    <span className="font-mono">{lastGestureLog}</span>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => triggerGesture(1)}
                      className="px-3 py-1.5 rounded-lg bg-slate-900 text-white text-xs font-medium hover:bg-slate-800 cursor-pointer whitespace-nowrap"
                    >
                      Head Nod (Break)
                    </button>
                    <button
                      type="button"
                      onClick={() => triggerGesture(2)}
                      className="px-3 py-1.5 rounded-lg bg-white border border-slate-300 text-slate-800 text-xs font-medium hover:bg-slate-50 cursor-pointer whitespace-nowrap"
                    >
                      Double Blink (Snooze)
                    </button>
                  </div>
                </div>
              </div>

              {/* Packed float[10] JNI Output Readout */}
              <div className="bg-slate-50 border border-slate-200 rounded-xl p-4 space-y-3">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-semibold text-slate-800">
                    JNI Return Vector <code className="font-mono">float[10]</code>
                  </span>
                  <span className="font-medium text-slate-600">
                    Guard State:{' '}
                    <span
                      className={`font-semibold ${
                        snapshot.guardState === 'INTRUDER'
                          ? 'text-red-600'
                          : snapshot.guardState === 'DISTRACTED'
                            ? 'text-amber-600'
                            : 'text-emerald-700'
                      }`}
                    >
                      {snapshot.guardState}
                    </span>
                  </span>
                </div>
                <div className="grid grid-cols-2 sm:grid-cols-5 gap-2 text-xs font-mono tabular-nums">
                  {[
                    ['ear', snapshot.ear.toFixed(2)],
                    ['blink/m', snapshot.blinkRatePerMin.toFixed(0)],
                    ['blinkMs', snapshot.blinkDurationMs.toFixed(0)],
                    ['brow', snapshot.browTension.toFixed(2)],
                    ['yaw°', snapshot.headYawDeg.toFixed(0)],
                    ['pitch°', snapshot.headPitchDeg.toFixed(0)],
                    ['faces', String(snapshot.faceCount)],
                    ['fatigue', `${Math.round(snapshot.fatigueIndex * 100)}%`],
                    ['focus', `${Math.round(snapshot.focusScore * 100)}%`],
                    ['gesture', String(snapshot.gestureCode)],
                  ].map(([k, v]) => (
                    <div
                      key={k}
                      className="bg-white border border-slate-200 rounded-lg px-2.5 py-1.5 flex items-center justify-between"
                    >
                      <span className="text-slate-500">{k}</span>
                      <span className="font-semibold text-slate-900">{v}</span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Native Code & Gradle Project Explorer */}
        <section id="code-explorer" className="space-y-4">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <h2 className="text-2xl font-bold tracking-tight text-slate-900">
                Native Android Project Explorer
              </h2>
              <p className="text-sm text-slate-600">
                Inspect every Java 17, C++17 NDK, Gradle Kotlin DSL, Room, CameraX, and CI workflow file in this workspace.
              </p>
            </div>
            <div className="text-xs text-slate-500 font-mono tabular-nums">
              {projectFiles.length} source &amp; config files indexed
            </div>
          </div>

          <CodeExplorer files={projectFiles} />
        </section>

        {/* Privacy & Feature Verification Matrix */}
        <section id="privacy-audit" className="space-y-4">
          <div>
            <h2 className="text-2xl font-bold tracking-tight text-slate-900">
              Privacy &amp; Feature Acceptance Matrix
            </h2>
            <p className="text-sm text-slate-600">
              Live check against <code className="font-mono">app/src/main/AndroidManifest.xml</code> and feature requirements F1–F8.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="bg-white border border-slate-200 rounded-xl p-4 flex items-start gap-3">
              {hasNoInternetPermission ? (
                <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
              ) : (
                <ShieldAlert className="w-5 h-5 text-red-600 shrink-0 mt-0.5" />
              )}
              <div>
                <div className="text-sm font-semibold text-slate-900">
                  {hasNoInternetPermission
                    ? 'Zero INTERNET Permission Verified'
                    : 'INTERNET Permission Found'}
                </div>
                <p className="text-xs text-slate-600 mt-0.5">
                  Checked directly in <code className="font-mono">AndroidManifest.xml</code>. CI workflow also enforces this guard.
                </p>
              </div>
            </div>

            <div className="bg-white border border-slate-200 rounded-xl p-4 flex items-start gap-3">
              <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
              <div>
                <div className="text-sm font-semibold text-slate-900">
                  RAM-Only CameraX YUV_420_888
                </div>
                <p className="text-xs text-slate-600 mt-0.5">
                  <code className="font-mono">FaceAnalyzer.java</code> closes every{' '}
                  <code className="font-mono">ImageProxy</code> in <code className="font-mono">finally</code> with zero disk writes.
                </p>
              </div>
            </div>

            <div className="bg-white border border-slate-200 rounded-xl p-4 flex items-start gap-3">
              <AlertTriangle className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
              <div>
                <div className="text-sm font-semibold text-slate-900">
                  MediaPipe Model Asset Step
                </div>
                <p className="text-xs text-slate-600 mt-0.5">
                  Download <code className="font-mono">face_landmarker.task</code> (~3.7 MB) from Google MediaPipe into{' '}
                  <code className="font-mono">app/src/main/assets/</code> before building APK.
                </p>
              </div>
            </div>
          </div>

          <div className="bg-white border border-slate-200 rounded-2xl overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-slate-600">
                    <th className="py-3 px-4 font-semibold">Feature</th>
                    <th className="py-3 px-4 font-semibold">Implementation Mechanism</th>
                    <th className="py-3 px-4 font-semibold">Primary File</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {ACCEPTANCE_ROWS.map((row) => (
                    <tr key={row.id} className="hover:bg-slate-50">
                      <td className="py-3 px-4 font-semibold text-slate-900 whitespace-nowrap">
                        {row.id}. {row.feature}
                      </td>
                      <td className="py-3 px-4 text-slate-600">{row.mechanism}</td>
                      <td className="py-3 px-4 font-mono text-slate-700 whitespace-nowrap">
                        {row.targetFile}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </section>
      </main>

      <footer className="border-t border-slate-200 bg-white mt-12">
        <div className="max-w-7xl mx-auto px-6 py-5 flex flex-wrap items-center justify-between gap-4 text-xs text-slate-500">
          <span>NeuroFocus AI · 100% Offline Android Project (Java 17 + C++17 NDK)</span>
          <span>See README.md &amp; IMPLEMENTATION_NOTES.md in project root</span>
        </div>
      </footer>
    </div>
  );
}
