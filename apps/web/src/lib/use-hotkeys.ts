'use client';

import { createElement, useEffect, useRef, useState } from 'react';

export interface HotkeyShortcut {
  /** Combo such as "ctrl+k", "shift+/" or "?". */
  keys: string;
  /** Human label shown in the help overlay. */
  label: string;
  handler?: () => void;
  /** Default false: shortcuts do not fire while a form control has focus. */
  allowInInput?: boolean;
}

interface ParsedCombo {
  key: string;
  ctrlOrMeta: boolean;
  alt: boolean;
  shift: boolean;
}

function parseCombo(combo: string): ParsedCombo {
  const parts = combo
    .toLowerCase()
    .split('+')
    .map((part) => part.trim())
    .filter(Boolean);
  const key = parts[parts.length - 1] ?? '';
  const mods = new Set(parts.slice(0, -1));
  return {
    key,
    ctrlOrMeta: mods.has('ctrl') || mods.has('mod') || mods.has('meta') || mods.has('cmd'),
    alt: mods.has('alt'),
    shift: mods.has('shift'),
  };
}

function matches(event: KeyboardEvent, combo: ParsedCombo): boolean {
  if (event.key.toLowerCase() !== combo.key) return false;
  const ctrlOrMeta = event.ctrlKey || event.metaKey;
  if (ctrlOrMeta !== combo.ctrlOrMeta) return false;
  if (event.altKey !== combo.alt) return false;
  if (combo.shift && !event.shiftKey) return false;
  return true;
}

// Space-separated combos such as "g d" are key sequences, not simultaneous chords.
function parseSequence(combo: string): ParsedCombo[] {
  return combo
    .trim()
    .split(/\s+/)
    .filter(Boolean)
    .map(parseCombo);
}

function isTypingTarget(target: EventTarget | null): boolean {
  if (!target || typeof target !== 'object') return false;
  const element = target as Partial<HTMLElement>;
  const tag = element.tagName?.toUpperCase();
  if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return true;
  return element.isContentEditable === true;
}

export interface UseHotkeysResult {
  helpOpen: boolean;
  setHelpOpen: (open: boolean) => void;
  shortcuts: readonly HotkeyShortcut[];
}

/**
 * Registers keyboard shortcuts and a "?" help toggle. The returned `helpOpen` drives
 * HotkeyHelpOverlay; Escape closes it even from inside an input.
 */
export function useHotkeys(
  shortcuts: readonly HotkeyShortcut[],
  options: { enabled?: boolean; helpShortcut?: boolean } = {},
): UseHotkeysResult {
  const { enabled = true, helpShortcut = true } = options;
  const [helpOpen, setHelpOpen] = useState(false);
  const shortcutsRef = useRef(shortcuts);
  shortcutsRef.current = shortcuts;
  const helpOpenRef = useRef(helpOpen);
  helpOpenRef.current = helpOpen;

  useEffect(() => {
    if (!enabled || typeof window === 'undefined') return;
    // Several sequences can share a prefix ("g d", "g p"); keep every candidate until the next key.
    let pending: Array<{ steps: ParsedCombo[]; handler?: () => void }> | null = null;
    let pendingTimer: ReturnType<typeof setTimeout> | null = null;
    const clearPending = () => {
      pending = null;
      if (pendingTimer !== null) {
        clearTimeout(pendingTimer);
        pendingTimer = null;
      }
    };
    const armPendingTimer = () => {
      if (pendingTimer !== null) clearTimeout(pendingTimer);
      pendingTimer = setTimeout(clearPending, 1500);
    };
    const listener = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        clearPending();
        if (helpOpenRef.current) {
          setHelpOpen(false);
          return;
        }
      }
      const typing = isTypingTarget(event.target);
      if (helpShortcut && !typing && event.key === '?' && !event.ctrlKey && !event.metaKey && !event.altKey) {
        clearPending();
        event.preventDefault();
        setHelpOpen((open) => !open);
        return;
      }
      if (pending && !typing) {
        const matched = pending.filter((candidate) => matches(event, candidate.steps[0]));
        if (matched.length > 0) {
          event.preventDefault();
          const completed = matched.find((candidate) => candidate.steps.length === 1);
          if (completed) {
            clearPending();
            completed.handler?.();
            return;
          }
          pending = matched.map((candidate) => ({
            ...candidate,
            steps: candidate.steps.slice(1),
          }));
          armPendingTimer();
          return;
        }
        clearPending();
      }
      if (typing) clearPending();
      for (const shortcut of shortcutsRef.current) {
        if (typing && !shortcut.allowInInput) continue;
        const sequence = parseSequence(shortcut.keys);
        if (sequence.length === 0 || !matches(event, sequence[0])) continue;
        event.preventDefault();
        if (sequence.length > 1) {
          pending = shortcutsRef.current
            .map((candidate) => ({ steps: parseSequence(candidate.keys), handler: candidate.handler }))
            .filter((candidate) => candidate.steps.length > 1 && matches(event, candidate.steps[0]))
            .map((candidate) => ({ steps: candidate.steps.slice(1), handler: candidate.handler }));
          armPendingTimer();
        } else {
          shortcut.handler?.();
        }
        return;
      }
    };
    window.addEventListener('keydown', listener);
    return () => {
      clearPending();
      window.removeEventListener('keydown', listener);
    };
  }, [enabled, helpShortcut]);

  return { helpOpen, setHelpOpen, shortcuts };
}

/** Accessible shortcut cheat-sheet rendered as a modal dialog. */
export function HotkeyHelpOverlay({
  open,
  shortcuts,
  onClose,
  title = 'Keyboard shortcuts',
}: {
  open: boolean;
  shortcuts: readonly HotkeyShortcut[];
  onClose: () => void;
  title?: string;
}) {
  if (!open) return null;
  return createElement(
    'div',
    {
      role: 'dialog',
      'aria-modal': 'true',
      'aria-label': title,
      onClick: (event: { target: unknown; currentTarget: unknown }) => {
        if (event.target === event.currentTarget) onClose();
      },
      style: {
        position: 'fixed',
        inset: 0,
        zIndex: 1100,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        background: 'rgba(0, 0, 0, 0.45)',
      },
    },
    createElement(
      'div',
      {
        style: {
          minWidth: 280,
          maxWidth: 480,
          maxHeight: '80vh',
          overflow: 'auto',
          padding: 16,
          borderRadius: 8,
          background: 'var(--sq-surface, #ffffff)',
          color: 'var(--sq-fg, #15191a)',
          border: '1px solid var(--sq-border, #dde2df)',
        },
      },
      createElement(
        'div',
        { style: { display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 } },
        createElement('h2', { style: { margin: 0, fontSize: 16 } }, title),
        createElement(
          'button',
          { type: 'button', onClick: onClose, 'aria-label': 'Close keyboard shortcuts' },
          'Close',
        ),
      ),
      createElement(
        'ul',
        { style: { listStyle: 'none', margin: 0, padding: 0, display: 'grid', gap: 8 } },
        ...shortcuts.map((shortcut) =>
          createElement(
            'li',
            { key: shortcut.keys, style: { display: 'flex', justifyContent: 'space-between', gap: 12 } },
            createElement('span', null, shortcut.label),
            createElement(
              'kbd',
              {
                style: {
                  padding: '2px 6px',
                  borderRadius: 4,
                  border: '1px solid var(--sq-border, #dde2df)',
                  background: 'var(--sq-secondary, #eef1ef)',
                  fontFamily: 'var(--sq-font-mono, monospace)',
                  fontSize: 12,
                },
              },
              shortcut.keys,
            ),
          ),
        ),
      ),
    ),
  );
}
