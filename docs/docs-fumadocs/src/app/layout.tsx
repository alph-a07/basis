import { RootProvider } from 'fumadocs-ui/provider/next';
import type { Metadata } from 'next';
import type { ReactNode } from 'react';

import StaticSearchDialog from '@/components/SearchDialog';

import './global.css';

export const metadata: Metadata = {
  title: {
    default: 'Basis — Android-first Compose design system',
    template: '%s | Basis',
  },
  description:
    'Basis turns a brand color, mood, and product domain into resolved, accessible Jetpack Compose tokens and components.',
};

export default function Layout({ children }: { children: ReactNode }) {
  return (
    <html lang="en" suppressHydrationWarning>
      <body>
        <RootProvider search={{ SearchDialog: StaticSearchDialog }}>{children}</RootProvider>
      </body>
    </html>
  );
}
