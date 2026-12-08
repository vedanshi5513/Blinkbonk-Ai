import React, { useMemo, useState } from 'react';
import { BarChart3, Code2, Download, Home, Settings, ShieldCheck, Trash2 } from 'lucide-react';
import { BlinkbonkMascot } from './components/BlinkbonkMascot';
import { FocusTrackerView } from './components/FocusTrackerView';
import { InsightsView } from './components/InsightsView';
import { EyeBreakView } from './components/EyeBreakView';
import { CodeExplorer } from './components/CodeExplorer';
import { downloadAndroidProjectZip, getProjectFiles } from './utils/projectFiles';
import type { FocusSessionRecord } from './utils/signalMath';

type BottomTab = 'home' | 'stats' | 'settings';

export default function App() {
  const projectFiles = useMemo(() => getProjectFiles(), []);
  const [activeTab, setActiveTab] = useState<BottomTab>('home');
  const [history, setHistory] = useState<FocusSessionRecord[]>([]);
  const [showCodeModal, setShowCodeModal] = useState(false);
  const [showEyeBreak, setShowEyeBreak] = useState(false);
  const [downloading, setDownloading] = useState(false);

  const handleSaveSession = (record: FocusSessionRecord) => {
    setHistory((prev) => [...prev, record]);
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
    <div className="min-h-screen bg-[#E8E0F5] text-[#2D1E4F] flex flex-col">
      {/* Top Header: small teddy bear icon + "Blinkbonk" logo, right side "Pro" badge */}
      <header className="w-full max-w-md mx-auto px-5 pt-5 pb-3 flex items-center justify-between gap-4">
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
          <span className="text-2xl font-extrabold tracking-tight text-[#2D1E4F] font-display">
            Blinkbonk
          </span>
        </button>

        <span className="px-3.5 py-1 rounded-full bg-[#DDD6FE] text-[#6D28D9] text-xs font-extrabold font-display whitespace-nowrap shrink-0">
          Pro
        </span>
      </header>

      {/* Main Content */}
      <main className="flex-1 w-full px-5 pb-24 pt-1">
        {showCodeModal ? (
          <div className="max-w-5xl mx-auto space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h1 className="text-xl font-bold text-[#2D1E4F] font-display">
                  Android Project Files
                </h1>
                <p className="text-xs font-semibold text-[#6B5B8A]">
                  Java 17 · C++17 NDK · CameraX · Bundled Google ML Kit Face Detection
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
                  className="px-4 py-2 rounded-full bg-white text-[#2D1E4F] text-xs font-bold cursor-pointer"
                >
                  Back
                </button>
              </div>
            </div>
            <CodeExplorer files={projectFiles} />
          </div>
        ) : (
          <>
            {activeTab === 'home' && (
              <FocusTrackerView
                sessionCount={history.length}
                onSaveSession={handleSaveSession}
              />
            )}

            {activeTab === 'stats' && (
              <InsightsView
                history={history}
                onClearHistory={() => setHistory([])}
              />
            )}

            {activeTab === 'settings' && (
              <div className="max-w-md mx-auto w-full space-y-4">
                {showEyeBreak ? (
                  <div className="space-y-3">
                    <EyeBreakView />
                    <button
                      type="button"
                      onClick={() => setShowEyeBreak(false)}
                      className="w-full min-h-[44px] rounded-full bg-white text-[#6D28D9] text-xs font-bold cursor-pointer"
                    >
                      Back to Settings
                    </button>
                  </div>
                ) : (
                  <div className="bg-white rounded-[32px] p-6 shadow-[0_14px_36px_-10px_rgba(109,40,217,0.18)] space-y-4">
                    <div className="flex items-center gap-2.5 text-[#2D1E4F]">
                      <ShieldCheck className="w-5 h-5 text-[#7C3AED]" />
                      <h2 className="text-xl font-bold font-display">Settings &amp; Privacy</h2>
                    </div>

                    <p className="text-sm text-[#6B5B8A] leading-relaxed">
                      100% on-device blink and focus detection powered by Google ML Kit. Camera frames stay in memory and are never saved or uploaded.
                    </p>

                    <button
                      type="button"
                      onClick={() => setShowEyeBreak(true)}
                      className="w-full min-h-[48px] rounded-full bg-[#EDE9FE] text-[#6D28D9] text-sm font-bold font-display cursor-pointer"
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
                      className="w-full min-h-[46px] rounded-full bg-[#F5F0FF] text-[#2D1E4F] text-xs font-bold flex items-center justify-center gap-2 cursor-pointer"
                    >
                      <Code2 className="w-4 h-4 text-[#7C3AED]" />
                      <span>Browse Android Source Files</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => setHistory([])}
                      disabled={history.length === 0}
                      className="w-full min-h-[46px] rounded-full bg-red-50 text-red-600 disabled:opacity-45 text-xs font-bold flex items-center justify-center gap-2 cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                      <span>Delete All Data</span>
                    </button>
                  </div>
                )}
              </div>
            )}
          </>
        )}
      </main>

      {/* Bottom Navigation: Home, Stats, Settings */}
      <nav className="fixed bottom-0 left-0 right-0 z-40 bg-white/95 backdrop-blur-md border-t border-[#EDE9FE]">
        <div className="max-w-md mx-auto px-6 py-2.5 grid grid-cols-3">
          {(
            [
              ['home', 'Home', Home],
              ['stats', 'Stats', BarChart3],
              ['settings', 'Settings', Settings],
            ] as const
          ).map(([id, label, Icon]) => {
            const active = !showCodeModal && activeTab === id;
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
                  active ? 'text-[#7C3AED]' : 'text-slate-400 hover:text-[#6B5B8A]'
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
