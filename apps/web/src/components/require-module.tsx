'use client';

import { usePathname } from 'next/navigation';
import type { ReactNode } from 'react';
import { useAuth } from '@squamed/auth';
import { canAccessPath } from '@/lib/nav-entitlements';

/**
 * The sidebar hid modules a role cannot read, but a typed URL still rendered the page. This guard
 * uses the same permission map as the menu, so a kitchen seat that opens /billing sees a refusal
 * instead of a finance screen it cannot use.
 */
export function RequireModule({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const { user, isLoading } = useAuth();

  if (isLoading || !user) return <>{children}</>;
  if (canAccessPath(pathname ?? '', user.permissions, user.roles)) return <>{children}</>;

  return (
    <div role="alert" style={{ padding: 32, maxWidth: 560 }}>
      <h2 style={{ margin: 0, fontSize: 20, fontWeight: 600 }}>Not part of your role</h2>
      <p style={{ marginTop: 8, color: 'var(--sq-fg-muted)' }}>
        This module is not included in the {user.roles.join(', ') || 'current'} seat. Ask the hospital
        administrator if you need access.
      </p>
    </div>
  );
}
