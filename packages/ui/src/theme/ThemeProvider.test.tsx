import { act, cleanup, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { ThemeProvider, useOptionalTheme, useTheme } from './ThemeProvider';

function Probe() {
  const theme = useTheme();
  return (
    <button type="button" onClick={() => theme.setMode('command')}>
      {theme.mode}
    </button>
  );
}

function OptionalProbe() {
  const theme = useOptionalTheme();
  return <span>{theme ? theme.mode : 'none'}</span>;
}

beforeEach(() => {
  window.localStorage.clear();
  document.documentElement.removeAttribute('data-theme');
});

afterEach(() => cleanup());

describe('ThemeProvider', () => {
  it('applies data-theme and persists the selected mode', () => {
    render(
      <ThemeProvider initialMode="clinical">
        <Probe />
      </ThemeProvider>,
    );
    expect(document.documentElement.getAttribute('data-theme')).toBe('clinical');
    act(() => {
      screen.getByRole('button', { name: 'clinical' }).click();
    });
    expect(document.documentElement.getAttribute('data-theme')).toBe('command');
    expect(document.documentElement.style.colorScheme).toBe('dark');
    expect(window.localStorage.getItem('squamed.theme-mode')).toBe('command');
  });

  it('exposes an optional hook for chrome rendered outside the provider', () => {
    render(<OptionalProbe />);
    expect(screen.getByText('none')).toBeTruthy();
  });
});
