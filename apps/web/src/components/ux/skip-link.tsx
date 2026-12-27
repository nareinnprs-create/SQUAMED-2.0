'use client';

import { useState } from 'react';

/**
 * Keyboard users land here first: hidden until focused, then jumps past the nav to the page's
 * main landmark. Give the page body `id="main-content"` (or pass targetId) for the anchor to work.
 */
export function SkipLink({
  targetId = 'main-content',
  label = 'Skip to main content',
}: {
  targetId?: string;
  label?: string;
}) {
  const [focused, setFocused] = useState(false);

  return (
    <a
      href={`#${targetId}`}
      onFocus={() => setFocused(true)}
      onBlur={() => setFocused(false)}
      onClick={(event) => {
        const target = document.getElementById(targetId);
        if (!target) return;
        event.preventDefault();
        if (!target.hasAttribute('tabindex')) target.setAttribute('tabindex', '-1');
        target.focus();
        target.scrollIntoView();
      }}
      style={{
        position: focused ? 'fixed' : 'absolute',
        top: focused ? 8 : -100,
        left: focused ? 8 : -100,
        zIndex: 1000,
        padding: '8px 14px',
        borderRadius: 4,
        background: 'var(--sq-primary, #087f7a)',
        color: 'var(--sq-primary-fg, #ffffff)',
        fontWeight: 600,
        textDecoration: 'none',
        outline: '2px solid var(--sq-focus-ring, #087f7a)',
        outlineOffset: 2,
      }}
    >
      {label}
    </a>
  );
}
