import {Folder, FileCode2, ShieldCheck, Server} from 'lucide-react';

interface Entry {
  path: string;
  label: string;
  icon: typeof Folder;
}

const PROJECT_ENTRIES: Entry[] = [
  {
    path: 'app/',
    label: 'Android app module (Kotlin, Jetpack Compose, resources, tests)',
    icon: Folder,
  },
  {
    path: 'backend/neonstriker-worker/',
    label: 'Cloudflare Worker billing and verification backend',
    icon: Server,
  },
  {
    path: 'gradle/, build.gradle.kts, settings.gradle.kts, gradlew',
    label: 'Gradle wrapper and Android build configuration',
    icon: FileCode2,
  },
  {
    path: 'firebase.json, firestore.rules, firestore.test.js, firebase-blueprint.json',
    label: 'Firebase configuration, security rules, and blueprint',
    icon: ShieldCheck,
  },
];

export default function App() {
  return (
    <main className="min-h-screen bg-zinc-950 text-zinc-100 flex items-center justify-center p-6">
      <div className="w-full max-w-2xl border border-zinc-800 bg-zinc-900/70 rounded-xl p-8 space-y-6">
        <div className="space-y-2">
          <h1 className="text-2xl font-semibold tracking-tight text-white">
            Neon Striker
          </h1>
          <p className="text-sm text-zinc-400">
            The Android project archive has been extracted into this workspace with the
            zip file and temporary artifacts removed. This preview shell exists so the
            AI Studio web runtime can install dependencies and build cleanly.
          </p>
        </div>

        <ul className="divide-y divide-zinc-800 border border-zinc-800 rounded-lg overflow-hidden">
          {PROJECT_ENTRIES.map(({path, label, icon: Icon}) => (
            <li key={path} className="flex items-start gap-3 p-4 bg-zinc-950/60">
              <Icon className="w-4 h-4 mt-0.5 text-cyan-400 shrink-0" />
              <div className="min-w-0">
                <p className="font-mono text-sm text-zinc-100 break-words">{path}</p>
                <p className="text-xs text-zinc-400 mt-0.5">{label}</p>
              </div>
            </li>
          ))}
        </ul>

        <p className="text-xs text-zinc-500">
          Open this directory in Android Studio to build and run the Kotlin/Compose app.
          If you want a repository with only the Android files, remove{' '}
          <span className="font-mono text-zinc-300">package.json</span>,{' '}
          <span className="font-mono text-zinc-300">vite.config.ts</span>,{' '}
          <span className="font-mono text-zinc-300">tsconfig.json</span>,{' '}
          <span className="font-mono text-zinc-300">index.html</span>, and{' '}
          <span className="font-mono text-zinc-300">src/</span> after pushing.
        </p>
      </div>
    </main>
  );
}
