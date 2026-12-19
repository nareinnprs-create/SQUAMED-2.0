'use client';

import { useEffect, useRef } from 'react';

export interface HotkeyDefinition {
  key: string;
  ctrlOrMeta?: boolean;
  alt?: boolean;
  shift?: boolean;
  /** Default true: shortcuts do not fire while a form control has focus. */
  allowInInput?: boolean;
  handler: (event: KeyboardEvent) => void;
}

export function isTypingTarget(target: EventTarget | null): boolean {
  if (!target || typeof target !== 'object') return false;
  const element = target as Partial<HTMLElement>;
  const tag = element.tagName?.toUpperCase();
  if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return true;
  return element.isContentEditable === true;
}

function matches(event: KeyboardEvent, hotkey: HotkeyDefinition): boolean {
  if (event.key.toLowerCase() !== hotkey.key.toLowerCase()) return false;
  const ctrlOrMeta = event.ctrlKey || event.metaKey;
  if (Boolean(hotkey.ctrlOrMeta) !== ctrlOrMeta) return false;
  if (Boolean(hotkey.alt) !== event.altKey) return false;
  if (Boolean(hotkey.shift) !== event.shiftKey) return false;
  return true;
}

/**
 * Keyboard-first shortcuts for high-volume desks. Inputs are ignored unless the shortcut opts in
 * (Escape / help), so typing an MRN or amount never triggers a tab switch or refresh.
 */
export function useHotkeys(hotkeys: readonly HotkeyDefinition[], enabled = true): void {
  const ref = useRef(hotkeys);
  ref.current = hotkeys;

  useEffect(() => {
    if (!enabled || typeof window === 'undefined') return;
    const listener = (event: KeyboardEvent) => {
      const typing = isTypingTarget(event.target);
      for (const hotkey of ref.current) {
        if (typing && !hotkey.allowInInput) continue;
        if (!matches(event, hotkey)) continue;
        hotkey.handler(event);
        return;
      }
    };
    window.addEventListener('keydown', listener);
    return () => window.removeEventListener('keydown', listener);
  }, [enabled]);
}
