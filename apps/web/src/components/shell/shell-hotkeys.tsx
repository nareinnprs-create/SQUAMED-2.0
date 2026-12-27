'use client';

import { useMemo } from 'react';
import { useRouter } from 'next/navigation';
import { HotkeyHelpOverlay, useHotkeys, type HotkeyShortcut } from '@/lib/use-hotkeys';

/** Global shell shortcuts: "?" help overlay plus "g <key>" route jumps. */
export function ShellHotkeys() {
  const router = useRouter();
  const shortcuts = useMemo<HotkeyShortcut[]>(
    () => [
      { keys: 'g d', label: 'Go to Dashboard', handler: () => router.push('/dashboard') },
      { keys: 'g p', label: 'Go to Patients', handler: () => router.push('/patients') },
      { keys: 'g w', label: 'Go to Worklists', handler: () => router.push('/worklists') },
      { keys: 'g a', label: 'Go to Approvals', handler: () => router.push('/approvals') },
    ],
    [router],
  );
  const { helpOpen, setHelpOpen, shortcuts: registered } = useHotkeys(shortcuts);
  return <HotkeyHelpOverlay open={helpOpen} shortcuts={registered} onClose={() => setHelpOpen(false)} />;
}
