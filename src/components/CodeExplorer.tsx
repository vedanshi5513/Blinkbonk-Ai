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
    files.find((f) => f.path.endsWith('MainActivity.java'))?.path || files[0]?.path || ''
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
    <div className="bg-white border border-[#DDD6FE] rounded-[28px] overflow-hidden shadow-[0_14px_36px_-10px_rgba(109,40,217,0.14)]">
      <div className="p-4 border-b border-[#EDE9FE] flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-1.5 p-1 bg-[#F5F0FF] rounded-full overflow-x-auto">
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
              className={`px-3.5 py-1.5 text-xs font-bold rounded-full transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                filter === id
                  ? 'bg-[#7C3AED] text-white'
                  : 'text-[#6B5B8A] hover:text-[#2D1E4F]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        <div className="relative w-full sm:w-56">
          <Search className="w-4 h-4 text-[#6B5B8A] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Filter file path..."
            className="w-full pl-10 pr-4 py-2 text-xs bg-[#F5F0FF] border border-[#DDD6FE] rounded-full text-[#2D1E4F] placeholder:text-[#6B5B8A] focus:outline-none focus:ring-2 focus:ring-[#7C3AED]"
          />
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 min-h-[420px]">
        <div className="lg:col-span-4 border-b lg:border-b-0 lg:border-r border-[#EDE9FE] max-h-[420px] overflow-y-auto divide-y divide-[#F5F0FF]">
          {filteredFiles.length === 0 ? (
            <div className="p-6 text-xs text-[#6B5B8A] text-center">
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
                  className={`w-full text-left px-4 py-3 flex items-center justify-between gap-2 transition-colors cursor-pointer ${
                    isSelected ? 'bg-[#EDE9FE] text-[#2D1E4F]' : 'hover:bg-[#FAF5FF] text-[#4C3D6E]'
                  }`}
                >
                  <div className="min-w-0">
                    <div className="text-xs font-bold truncate">{file.name}</div>
                    <div className="text-[11px] text-[#6B5B8A] truncate font-mono">{file.path}</div>
                  </div>
                  <FileCode2 className="w-4 h-4 shrink-0 text-[#8B5CF6]" />
                </button>
              );
            })
          )}
        </div>

        <div className="lg:col-span-8 flex flex-col bg-[#1E1633] text-slate-100 max-h-[420px]">
          {activeFile && (
            <>
              <div className="px-4 py-3 border-b border-white/10 flex items-center justify-between gap-4 bg-[#2A1F47]">
                <span className="text-xs font-mono text-purple-200 truncate">{activeFile.path}</span>
                <button
                  type="button"
                  onClick={handleCopy}
                  className="px-4 py-1.5 rounded-full bg-white/10 hover:bg-white/20 text-xs font-bold text-white flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                >
                  {copied ? (
                    <Check className="w-3.5 h-3.5 text-emerald-300" />
                  ) : (
                    <Copy className="w-3.5 h-3.5" />
                  )}
                  <span>{copied ? 'Copied' : 'Copy'}</span>
                </button>
              </div>
              <pre className="p-4 text-xs font-mono leading-relaxed overflow-auto flex-1 text-purple-50">
                <code>{activeFile.content}</code>
              </pre>
            </>
          )}
        </div>
      </div>
    </div>
  );
};
