import React, { useMemo, useState } from 'react';
import { Check, Copy, FileCode2, Search } from 'lucide-react';
import type { ProjectFile } from '../utils/projectFiles';

interface CodeExplorerProps {
  files: ProjectFile[];
}

type CategoryFilter = 'all' | ProjectFile['category'];

export const CodeExplorer: React.FC<CodeExplorerProps> = ({ files }) => {
  const [filter, setFilter] = useState<CategoryFilter>('all');
  const [query, setQuery] = useState('');
  const [selectedPath, setSelectedPath] = useState<string>(
    files.find((f) => f.path.endsWith('signal_engine.cpp'))?.path || files[0]?.path || ''
  );
  const [copied, setCopied] = useState(false);

  const filteredFiles = useMemo(() => {
    const q = query.trim().toLowerCase();
    return files.filter((f) => {
      const catOk = filter === 'all' || f.category === filter;
      const qOk = !q || f.path.toLowerCase().includes(q);
      return catOk && qOk;
    });
  }, [files, filter, query]);

  const activeFile = useMemo(
    () => files.find((f) => f.path === selectedPath) || filteredFiles[0] || files[0],
    [files, filteredFiles, selectedPath]
  );

  const handleCopy = async () => {
    if (!activeFile) return;
    await navigator.clipboard.writeText(activeFile.content);
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1800);
  };

  return (
    <div className="bg-white border border-slate-200 rounded-2xl overflow-hidden">
      {/* Toolbar */}
      <div className="p-4 border-b border-slate-200 flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-1 p-1 bg-slate-100 rounded-lg overflow-x-auto">
          {(
            [
              ['all', 'All Files'],
              ['java', 'Java 17'],
              ['cpp', 'C++17 NDK'],
              ['gradle', 'Gradle & CI'],
              ['resources', 'Manifest & XML'],
              ['docs', 'Docs'],
            ] as [CategoryFilter, string][]
          ).map(([id, label]) => (
            <button
              key={id}
              type="button"
              onClick={() => setFilter(id)}
              className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                filter === id
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        <div className="relative w-full sm:w-64">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Filter file path..."
            className="w-full pl-9 pr-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-600"
          />
        </div>
      </div>

      {/* Split tree + viewer */}
      <div className="grid grid-cols-1 lg:grid-cols-12 min-h-[520px]">
        <div className="lg:col-span-4 border-b lg:border-b-0 lg:border-r border-slate-200 max-h-[520px] overflow-y-auto divide-y divide-slate-100">
          {filteredFiles.length === 0 ? (
            <div className="p-6 text-xs text-slate-500 text-center">
              No matching project files found.
            </div>
          ) : (
            filteredFiles.map((file) => {
              const isSelected = activeFile?.path === file.path;
              return (
                <button
                  key={file.path}
                  type="button"
                  onClick={() => setSelectedPath(file.path)}
                  className={`w-full text-left px-4 py-2.5 flex items-center justify-between gap-2 transition-colors cursor-pointer ${
                    isSelected ? 'bg-blue-50 text-blue-900' : 'hover:bg-slate-50 text-slate-700'
                  }`}
                >
                  <div className="min-w-0">
                    <div className="text-xs font-semibold truncate">{file.name}</div>
                    <div className="text-[11px] text-slate-500 truncate font-mono">{file.path}</div>
                  </div>
                  <FileCode2 className="w-4 h-4 shrink-0 text-slate-400" />
                </button>
              );
            })
          )}
        </div>

        <div className="lg:col-span-8 flex flex-col bg-slate-950 text-slate-100 max-h-[520px]">
          {activeFile && (
            <>
              <div className="px-4 py-2.5 border-b border-slate-800 flex items-center justify-between gap-4 bg-slate-900">
                <span className="text-xs font-mono text-slate-300 truncate">{activeFile.path}</span>
                <button
                  type="button"
                  onClick={handleCopy}
                  className="px-3 py-1 rounded-md bg-slate-800 hover:bg-slate-700 text-xs font-medium text-slate-200 flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                >
                  {copied ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
                  <span>{copied ? 'Copied' : 'Copy'}</span>
                </button>
              </div>
              <pre className="p-4 text-xs font-mono leading-relaxed overflow-auto flex-1 text-slate-200">
                <code>{activeFile.content}</code>
              </pre>
            </>
          )}
        </div>
      </div>
    </div>
  );
};
