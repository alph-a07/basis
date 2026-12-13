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
        // Hug the left edge: the grid's 1fr spacer absorbs leftover width on the right only,
        // instead of centering the container and pushing the sidebar inward on wide screens.
        style: {
          '--fd-layout-width': 'min(1760px, 100dvw)',
          marginInlineStart: '0px',
        } as CSSProperties,
      }}
    >
      {children}
    </DocsLayout>
  );
}
