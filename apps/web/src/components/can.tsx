'use client';

import type { ReactNode } from 'react';
import { useOptionalAuth } from '@squamed/auth';

/**
 * Hides an action the seat cannot perform. The API already refuses it, but a button that can only
 * answer "permission required" is a broken demo, not a guard.
 *
 * Without an auth provider (tests, embeds) it renders: the API remains the boundary.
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
  const auth = useOptionalAuth();
  if (!auth?.user) return <>{children}</>;
  const permissions = auth.user.permissions ?? [];
  if (permissions.length === 0) return <>{children}</>;

  const matches = (required: string) =>
    permissions.some((granted) => {
      if (granted === required) return true;
      const grantedParts = granted.split(':');
      const requiredParts = required.split(':');
      if (grantedParts.length < 2 || requiredParts.length < 2) return false;
      if (grantedParts[0] !== '*' && grantedParts[0] !== requiredParts[0]) return false;
      if (grantedParts[1] !== '*' && grantedParts[1] !== requiredParts[1]) return false;
      if (
        grantedParts.length > 2 &&
        requiredParts.length > 2 &&
        grantedParts[2] !== '*' &&
        grantedParts[2] !== requiredParts[2]
      ) {
        return false;
      }
      return true;
    });

  const any = anyOf === undefined ? undefined : Array.isArray(anyOf) ? anyOf : [anyOf];
  const granted =
    allOf !== undefined && allOf.length > 0
      ? allOf.every(matches)
      : any !== undefined && any.length > 0
        ? any.some(matches)
        : true;
  return granted ? <>{children}</> : null;
}
