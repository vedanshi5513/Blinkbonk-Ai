import JSZip from 'jszip';

export interface ProjectFile {
  path: string;
  name: string;
  category: 'java' | 'cpp' | 'gradle' | 'resources' | 'docs';
  content: string;
}

const rawModules = import.meta.glob(
  [
    '/gradlew',
    '/gradlew.bat',
    '/settings.gradle.kts',
    '/build.gradle.kts',
    '/gradle.properties',
    '/gradle/wrapper/gradle-wrapper.properties',
    '/README.md',
    '/IMPLEMENTATION_NOTES.md',
    '/.github/workflows/android.yml',
    '/app/build.gradle.kts',
    '/app/proguard-rules.pro',
    '/app/src/main/AndroidManifest.xml',
    '/app/src/main/assets/ASSET_README.txt',
    '/app/src/main/cpp/*',
    '/app/src/main/res/**/*.xml',
    '/app/src/main/java/**/*.java',
    '/app/src/test/java/**/*.java',
  ],
  { query: '?raw', import: 'default', eager: true }
) as Record<string, string>;

function classifyCategory(filePath: string): ProjectFile['category'] {
  if (filePath.endsWith('.java')) return 'java';
  if (
    filePath.endsWith('.cpp') ||
    filePath.endsWith('.h') ||
    filePath.endsWith('CMakeLists.txt')
  ) {
    return 'cpp';
  }
  if (
    filePath === 'gradlew' ||
    filePath === 'gradlew.bat' ||
    filePath.endsWith('.kts') ||
    filePath.endsWith('.properties') ||
    filePath.endsWith('.yml') ||
    filePath.endsWith('.pro')
  ) {
    return 'gradle';
  }
  if (filePath.endsWith('.xml')) return 'resources';
  return 'docs';
}

export function getProjectFiles(): ProjectFile[] {
  return Object.entries(rawModules)
    .map(([fullPath, content]) => {
      const cleanPath = fullPath.startsWith('/') ? fullPath.slice(1) : fullPath;
      const parts = cleanPath.split('/');
      return {
        path: cleanPath,
        name: parts[parts.length - 1],
        category: classifyCategory(cleanPath),
        content,
      };
    })
    .sort((a, b) => a.path.localeCompare(b.path));
}

export async function downloadAndroidProjectZip(): Promise<void> {
  const zip = new JSZip();
  const files = getProjectFiles();
  for (const file of files) {
    zip.file(file.path, file.content);
  }
  const blob = await zip.generateAsync({ type: 'blob' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = 'Blinkbonk-AI-Android.zip';
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
  URL.revokeObjectURL(url);
}
