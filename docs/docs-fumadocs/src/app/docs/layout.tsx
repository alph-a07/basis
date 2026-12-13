import { DocsLayout } from 'fumadocs-ui/layouts/docs';
import type { CSSProperties, ReactNode } from 'react';

import { ThemeToggle } from '@/components/ThemeToggle';
import { source } from '@/lib/source';

export default function Layout({ children }: { children: ReactNode }) {
  return (
    <DocsLayout
      tree={source.pageTree}
      nav={{ title: 'Basis', url: '/' }}
      slots={{ themeSwitch: ThemeToggle }}
      containerProps={{
        style: { '--fd-layout-width': 'min(1760px, 100dvw)' } as CSSProperties,
      }}
    >
      {children}
    </DocsLayout>
  );
}
