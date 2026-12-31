import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ThemeProvider, setLocale } from '@squamed/ui';
import { ShellPreferences } from './shell-preferences';

vi.mock('@/components/ux/accessibility-toolbar', () => ({ AccessibilityToolbar: () => null }));
vi.mock('@/components/ux/language-switcher', () => ({ LanguageSwitcher: () => null }));

beforeEach(() => {
  window.localStorage.clear();
  setLocale('en');
  document.documentElement.removeAttribute('data-theme');
});

afterEach(() => {
  cleanup();
  setLocale('en');
});

describe('ShellPreferences theme switcher', () => {
  it('switches data-theme between clinical, enterprise and dark and persists it', async () => {
    const user = userEvent.setup();
    render(
      <ThemeProvider initialMode="clinical">
        <ShellPreferences />
      </ThemeProvider>,
    );
    await user.click(screen.getByRole('button', { name: 'Preferences' }));
    expect(screen.getByRole('group', { name: 'Theme' })).toBeTruthy();

    await user.click(screen.getByRole('button', { name: 'Dark' }));
    expect(document.documentElement.getAttribute('data-theme')).toBe('command');
    expect(window.localStorage.getItem('squamed.theme-mode')).toBe('command');

    await user.click(screen.getByRole('button', { name: 'Enterprise' }));
    expect(document.documentElement.getAttribute('data-theme')).toBe('enterprise');
    expect(screen.getByRole('button', { name: 'Enterprise' })).toHaveAttribute('aria-pressed', 'true');
  });
});
