'use client';

import type { ReactNode } from 'react';
import { usePermissions } from '@squamed/auth';

/**
 * Hides an action the seat cannot perform. The API already refuses it, but a button that can only
 * answer "permission required" is a broken demo, not a guard.
 */
export function Can({
  anyOf,
  allOf,
  children,
}: {
  anyOf?: string | string[];
  allOf?: string[];
  children: ReactNode;
}) {
  const any = anyOf === undefined ? undefined : Array.isArray(anyOf) ? anyOf : [anyOf];
  const granted = usePermissions(allOf, any);
  return granted ? <>{children}</> : null;
}
