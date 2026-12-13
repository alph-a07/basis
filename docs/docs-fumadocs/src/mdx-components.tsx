import defaultMdxComponents from 'fumadocs-ui/mdx';
import type { MDXComponents } from 'mdx/types';

import { DeprecatedBadge, SinceBadge } from '@/components/reference/Badges';
import { Fact } from '@/components/reference/Fact';
import { Sample } from '@/components/reference/Sample';

export function getMDXComponents(components?: MDXComponents): MDXComponents {
  return {
    ...defaultMdxComponents,
    Sample,
    Fact,
    SinceBadge,
    DeprecatedBadge,
    ...components,
  };
}
