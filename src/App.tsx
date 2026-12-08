import React, { useEffect, useMemo, useState } from 'react';
import {
  BarChart3,
  Code2,
  Download,
  Home,
  Settings,
  ShieldCheck,
  Trash2,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { BlinkbonkMascot } from './components/BlinkbonkMascot';
import { FocusTrackerView } from './components/FocusTrackerView';
import { InsightsView } from './components/InsightsView';
import { EyeBreakView } from './components/EyeBreakView';
import { CodeExplorer } from './components/CodeExplorer';
import { downloadAndroidProjectZip, getProjectFiles } from './utils/projectFiles';
import { soundFx } from './utils/soundFx';
import { voiceCoach } from './utils/voiceCoach';
import type { FocusMode, FocusSessionRecord, GoalPlannerState, TeddyCostume } from './utils/signalMath';

type BottomTab = 'home' | 'stats' | 'settings';

const STORAGE_HISTORY_KEY = 'blinkbonk_history_v1';
const STORAGE_MUTED_KEY = 'blinkbonk_voice_muted_v1';
const STORAGE_MODE_KEY = 'blinkbonk_mode_v1';
const STORAGE_GOAL_KEY = 'blinkbonk_goal_v1';
const STORAGE_XP_KEY = 'blinkbonk_xp_v1';
const STORAGE_COINS_KEY = 'blinkbonk_coins_v1';
const STORAGE_OWNED_COSTUMES_KEY = 'blinkbonk_owned_costumes_v1';
const STORAGE_EQUIPPED_COSTUME_KEY = 'blinkbonk_equipped_costume_v1';

export default function App() {
  const projectFiles = useMemo(() => getProjectFiles(), []);
  const [activeTab, setActiveTab] = useState<BottomTab>('home');

  const [history, setHistory] = useState<FocusSessionRecord[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_HISTORY_KEY);
      return raw ? (JSON.parse(raw) as FocusSessionRecord[]) : [];
    } catch {
      return [];
    }
  });

  const [voiceMuted, setVoiceMuted] = useState<boolean>(() => {
    try {
      return localStorage.getItem(STORAGE_MUTED_KEY) === 'true';
    } catch {
      return false;
    }
  });

  const [selectedMode, setSelectedMode] = useState<FocusMode>(() => {
    try {
      const val = localStorage.getItem(STORAGE_MODE_KEY);
      return val === 'SCREEN' || val === 'BREAK' ? val : 'STUDY';
    } catch {
      return 'STUDY';
    }
  });

  const [goalPlanner, setGoalPlanner] = useState<GoalPlannerState>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_GOAL_KEY);
      return raw
        ? (JSON.parse(raw) as GoalPlannerState)
        : { subject: 'Physics', targetHours: 3, completedMinutes: 0 };
    } catch {
      return { subject: 'Physics', targetHours: 3, completedMinutes: 0 };
    }
  });

  const [gameXp, setGameXp] = useState<number>(() => {
    try {
      const val = Number(localStorage.getItem(STORAGE_XP_KEY));
      return Number.isFinite(val) && val > 0 ? val : 0;
    } catch {
      return 0;
    }
  });

  const [coins, setCoins] = useState<number>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_COINS_KEY);
      if (raw === null) return 50;
      const val = Number(raw);
      return Number.isFinite(val) && val >= 0 ? val : 50;
    } catch {
      return 50;
    }
  });

  const [ownedCostumes, setOwnedCostumes] = useState<TeddyCostume[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_OWNED_COSTUMES_KEY);
      return raw ? (JSON.parse(raw) as TeddyCostume[]) : [];
    } catch {
      return [];
    }
  });

  const [equippedCostume, setEquippedCostume] = useState<TeddyCostume>(() => {
    try {
      const val = localStorage.getItem(STORAGE_EQUIPPED_COSTUME_KEY);
      return val === 'sunglasses' || val === 'crown' || val === 'hoodie' ? val : 'none';
    } catch {
      return 'none';
    }
  });

  const [showCodeModal, setShowCodeModal] = useState(false);
  const [showEyeBreak, setShowEyeBreak] = useState(false);
  const [downloading, setDownloading] = useState(false);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_HISTORY_KEY, JSON.stringify(history));
    } catch {
      // ignore
    }
  }, [history]);

  useEffect(() => {
    voiceCoach.setMuted(voiceMuted);
    soundFx.setMuted(voiceMuted);
    try {
      localStorage.setItem(STORAGE_MUTED_KEY, String(voiceMuted));
    } catch {
      // ignore
    }
  }, [voiceMuted]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_MODE_KEY, selectedMode);
    } catch {
      // ignore
    }
  }, [selectedMode]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_GOAL_KEY, JSON.stringify(goalPlanner));
    } catch {
      // ignore
    }
  }, [goalPlanner]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_XP_KEY, String(gameXp));
    } catch {
      // ignore
    }
  }, [gameXp]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_COINS_KEY, String(coins));
    } catch {
      // ignore
    }
  }, [coins]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_OWNED_COSTUMES_KEY, JSON.stringify(ownedCostumes));
    } catch {
      // ignore
    }
  }, [ownedCostumes]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_EQUIPPED_COSTUME_KEY, equippedCostume);
    } catch {
      // ignore
    }
  }, [equippedCostume]);

  const handleSaveSession = (record: FocusSessionRecord) => {
    setHistory((prev) => [...prev, record]);
  };

  const handleSelectCostume = (costumeId: Exclude<TeddyCostume, 'none'>, price: number): boolean => {
    if (ownedCostumes.includes(costumeId)) {
      setEquippedCostume((prev) => (prev === costumeId ? 'none' : costumeId));
      return true;
    }
    if (coins < price) {
      return false;
    }
    setCoins((c) => Math.max(0, c - price));
    setOwnedCostumes((prev) => [...prev, costumeId]);
    setEquippedCostume(costumeId);
    return true;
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
    <div className="min-h-screen bg-gradient-to-b from-[#1A0B2E] to-[#0D081D] text-white flex flex-col">
      {/* Top Header */}
      <header className="w-full max-w-md mx-auto px-5 pt-4 pb-2 flex items-center justify-between gap-4">
        <button
          type="button"
          onClick={() => {
            setShowCodeModal(false);
            setShowEyeBreak(false);
            setActiveTab('home');
          }}
          className="flex items-center gap-2 cursor-pointer whitespace-nowrap shrink-0"
        >
          <BlinkbonkMascot iconOnly sizeClass="w-9 h-9" />
          <span className="text-2xl font-extrabold tracking-tight text-white font-display">
            Blinkbonk
          </span>
        </button>

        <span className="px-3.5 py-1 rounded-full bg-[#3B2870] border border-[#8B5CF6] text-purple-100 text-xs font-extrabold font-display whitespace-nowrap shrink-0">
          Pro
        </span>
      </header>

      {/* Main Content */}
      <main className="flex-1 w-full px-5 pb-24 pt-1">
        {showCodeModal ? (
          <div className="max-w-5xl mx-auto space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h1 className="text-xl font-bold text-white font-display">
                  Android Project Files
                </h1>
                <p className="text-xs font-semibold text-purple-300">
                  Java 17 · C++17 NDK · CameraX · ML Kit Face Detection · WindowManager Overlay · TextToSpeech
                </p>
              </div>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={handleDownloadZip}
                  disabled={downloading}
                  className="px-4 py-2 rounded-full bg-[#7C3AED] text-white text-xs font-bold flex items-center gap-1.5 cursor-pointer"
                >
                  <Download className="w-3.5 h-3.5" />
                  <span>{downloading ? 'Preparing...' : 'Download ZIP'}</span>
                </button>
                <button
                  type="button"
                  onClick={() => setShowCodeModal(false)}
                  className="px-4 py-2 rounded-full bg-[#251948] text-white text-xs font-bold cursor-pointer"
                >
                  Back
                </button>
              </div>
            </div>
            <CodeExplorer files={projectFiles} />
          </div>
        ) : showEyeBreak ? (
          <div className="max-w-md mx-auto w-full space-y-3">
            <EyeBreakView />
            <button
              type="button"
              onClick={() => setShowEyeBreak(false)}
              className="w-full min-h-[46px] rounded-full bg-[#2E2057] text-purple-100 text-xs font-bold cursor-pointer"
            >
              Done / Back
            </button>
          </div>
        ) : (
          <>
            {activeTab === 'home' && (
              <FocusTrackerView
                sessionCount={history.length}
                selectedMode={selectedMode}
                voiceMuted={voiceMuted}
                gameXp={gameXp}
                coins={coins}
                ownedCostumes={ownedCostumes}
                equippedCostume={equippedCostume}
                onAddXp={(delta) => setGameXp((x) => Math.max(0, x + delta))}
                onAddCoins={(delta) => setCoins((c) => Math.max(0, c + delta))}
                onSelectCostume={handleSelectCostume}
                goalPlanner={goalPlanner}
                onUpdateGoalPlanner={setGoalPlanner}
                onSelectMode={setSelectedMode}
                onSaveSession={handleSaveSession}
                onTriggerEyeBreak={() => setShowEyeBreak(true)}
              />
            )}

            {activeTab === 'stats' && (
              <InsightsView
                history={history}
                onLoadSampleHistory={(records) => setHistory(records)}
                onClearHistory={() => setHistory([])}
              />
            )}

            {activeTab === 'settings' && (
              <div className="max-w-md mx-auto w-full space-y-4">
                <div className="bg-[#1B1236] border border-[#33245E] rounded-[28px] p-6 space-y-3.5">
                  <div className="flex items-center gap-2.5 text-white">
                    <ShieldCheck className="w-5 h-5 text-emerald-400" />
                    <h2 className="text-xl font-bold font-display">Voice AI &amp; Privacy</h2>
                  </div>

                  <p className="text-sm text-purple-200/80 leading-relaxed">
                    100% Offline • No Video Saved • Local Processing. Stealth Floating Pill runs silently over YouTube, PDF, and Chrome.
                  </p>

                  <p className="text-xs font-semibold text-purple-300">
                    Zero-Touch Controls: Head Nod = Snooze 5 min · Double Blink = Start Eye Break
                  </p>

                  <button
                    type="button"
                    onClick={() => setVoiceMuted((m) => !m)}
                    className={`w-full min-h-[50px] rounded-full text-sm font-bold font-display flex items-center justify-center gap-2 cursor-pointer transition-colors ${
                      voiceMuted
                        ? 'bg-[#251948] text-slate-400'
                        : 'bg-[#7C3AED] text-white shadow-md'
                    }`}
                  >
                    {voiceMuted ? (
                      <>
                        <VolumeX className="w-4 h-4" />
                        <span>AI Voice: Muted (Tap to Unmute)</span>
                      </>
                    ) : (
                      <>
                        <Volume2 className="w-4 h-4" />
                        <span>AI Voice: On (Friendly Girl Voice)</span>
                      </>
                    )}
                  </button>

                  <button
                    type="button"
                    onClick={() => setShowEyeBreak(true)}
                    className="w-full min-h-[48px] rounded-full bg-[#2E2057] text-purple-100 text-sm font-bold font-display cursor-pointer"
                  >
                    20-Second Eye Break
                  </button>

                  <button
                    type="button"
                    onClick={handleDownloadZip}
                    disabled={downloading}
                    className="w-full min-h-[48px] rounded-full bg-gradient-to-r from-[#8B5CF6] to-[#6D28D9] text-white text-sm font-bold font-display flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Download className="w-4 h-4" />
                    <span>{downloading ? 'Preparing ZIP...' : 'Export Android Project ZIP'}</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => setShowCodeModal(true)}
                    className="w-full min-h-[46px] rounded-full bg-[#251948] text-purple-200 text-xs font-bold flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Code2 className="w-4 h-4 text-[#A855F7]" />
                    <span>Browse Android Source Files</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      setHistory([]);
                      setGameXp(0);
                      setCoins(50);
                      setOwnedCostumes([]);
                      setEquippedCostume('none');
                      setGoalPlanner((g) => ({ ...g, completedMinutes: 0 }));
                    }}
                    className="w-full min-h-[46px] rounded-full bg-rose-950/90 text-rose-300 text-xs font-bold flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Trash2 className="w-4 h-4" />
                    <span>Delete All Data</span>
                  </button>
                </div>
              </div>
            )}
          </>
        )}
      </main>

      {/* Bottom Navigation: Home, Stats, Settings */}
      <nav className="fixed bottom-0 left-0 right-0 z-40 bg-[#140D2A]/95 backdrop-blur-md border-t border-[#33245E]">
        <div className="max-w-md mx-auto px-6 py-2.5 grid grid-cols-3">
          {(
            [
              ['home', 'Home', Home],
              ['stats', 'Stats', BarChart3],
              ['settings', 'Settings', Settings],
            ] as const
          ).map(([id, label, Icon]) => {
            const active = !showCodeModal && !showEyeBreak && activeTab === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => {
                  setShowCodeModal(false);
                  setShowEyeBreak(false);
                  setActiveTab(id);
                }}
                className={`flex flex-col items-center justify-center gap-1 py-1 cursor-pointer transition-colors ${
                  active ? 'text-[#A855F7]' : 'text-slate-400 hover:text-purple-200'
                }`}
              >
                <Icon className="w-5 h-5" />
                <span className="text-[11px] font-bold font-display">{label}</span>
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
}
