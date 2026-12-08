import React, { useMemo, useState } from 'react';
import { Download } from 'lucide-react';
import { FocusTrackerView } from './components/FocusTrackerView';
import { InsightsView } from './components/InsightsView';
import { EyeBreakView } from './components/EyeBreakView';
import { CodeExplorer } from './components/CodeExplorer';
import { downloadAndroidProjectZip, getProjectFiles } from './utils/projectFiles';
import { INITIAL_HISTORY, type FocusSessionRecord } from './utils/signalMath';

type AppTab = 'focus' | 'insights' | 'eyebreak' | 'android';

export default function App() {
  const projectFiles = useMemo(() => getProjectFiles(), []);
  const [activeTab, setActiveTab] = useState<AppTab>('focus');
  const [history, setHistory] = useState<FocusSessionRecord[]>(INITIAL_HISTORY);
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
    <div className="min-h-screen bg-[#070913] text-slate-100 flex flex-col">
      {/* Three-Zone Top Bar */}
      <header className="sticky top-0 z-40 bg-[#070913]/85 backdrop-blur-md border-b border-white/10">
        <div className="max-w-6xl mx-auto px-6 py-4 flex items-center justify-between gap-8">
          <button
            type="button"
            onClick={() => setActiveTab('focus')}
            className="text-lg font-bold tracking-tight text-white whitespace-nowrap shrink-0 font-display cursor-pointer"
          >
            Blinkbonk AI
          </button>

          <nav className="flex items-center gap-6 text-sm font-medium text-slate-300 overflow-x-auto">
            {(
              [
                ['focus', 'Focus'],
                ['insights', 'Insights'],
                ['eyebreak', 'Eye Break'],
                ['android', 'Android Project'],
              ] as [AppTab, string][]
            ).map(([tab, label]) => (
              <button
                key={tab}
                type="button"
                onClick={() => setActiveTab(tab)}
                className={`transition-colors whitespace-nowrap shrink-0 cursor-pointer pb-0.5 ${
                  activeTab === tab
                    ? 'text-white border-b-2 border-purple-500'
                    : 'text-slate-400 hover:text-white'
                }`}
              >
                {label}
              </button>
            ))}
          </nav>

          <button
            type="button"
            onClick={handleDownloadZip}
            disabled={downloading}
            className="px-5 py-2.5 rounded-full bg-gradient-to-r from-purple-600 to-blue-600 hover:from-purple-500 hover:to-blue-500 text-white text-xs font-semibold transition-all flex items-center gap-2 whitespace-nowrap shrink-0 cursor-pointer disabled:opacity-60"
          >
            <Download className="w-4 h-4" />
            <span>{downloading ? 'Preparing...' : 'Export Android'}</span>
          </button>
        </div>
      </header>

      <main className="flex-1 w-full px-6 py-8">
        {activeTab === 'focus' && <FocusTrackerView onSaveSession={handleSaveSession} />}

        {activeTab === 'insights' && (
          <InsightsView history={history} onClearHistory={() => setHistory([])} />
        )}

        {activeTab === 'eyebreak' && <EyeBreakView />}

        {activeTab === 'android' && (
          <div className="max-w-6xl mx-auto space-y-6">
            <div>
              <h1 className="text-2xl sm:text-3xl font-bold tracking-tight text-white">
                Android Source &amp; Build Files
              </h1>
              <p className="text-sm text-slate-400 mt-0.5">
                Offline Java 17, C++17 NDK, CameraX, MediaPipe, Room, and Gradle project files
              </p>
            </div>
            <CodeExplorer files={projectFiles} />
          </div>
        )}
      </main>

      <footer className="border-t border-white/10">
        <div className="max-w-6xl mx-auto px-6 py-5 flex flex-wrap items-center justify-between gap-4 text-xs text-slate-500">
          <span>Blinkbonk AI</span>
          <span>100% On-Device · No Video Saved · English Only</span>
        </div>
      </footer>
    </div>
  );
}
