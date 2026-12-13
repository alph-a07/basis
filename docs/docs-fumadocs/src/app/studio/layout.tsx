import Script from 'next/script';
import type { ReactNode } from 'react';

import '@/styles/studio.css';
import '@/styles/studio-scene.css';

const RUNTIME_FILES = [
  'kotlin-kotlin-stdlib.js',
  'kotlin_org_jetbrains_kotlin_kotlin_dom_api_compat.js',
  'kotlinx-serialization-kotlinx-serialization-core.js',
  'kotlinx-serialization-kotlinx-serialization-json.js',
  'Basis-basis-theme.js',
  'Basis-docs-runtime.js',
];

export default function StudioLayout({ children }: { children: ReactNode }) {
  return (
    <>
      {/* Pre-load the docs-runtime UMD dependency chain for instant client-side resolution. */}
      {RUNTIME_FILES.map((file) => (
        <Script key={file} src={`/docs-runtime/${file}`} strategy="beforeInteractive" />
      ))}
      {children}
    </>
  );
}
