import { render } from '@testing-library/react';
import '@testing-library/jest-dom/vitest';
import { describe, expect, it } from 'vitest';
import { Skeleton } from './Skeleton';

describe('Skeleton', () => {
  it('renders a decorative shimmer that uses the motion tokens', () => {
    const { container } = render(<Skeleton width={120} height={16} />);
    const el = container.firstElementChild as HTMLElement;
    expect(el).toHaveAttribute('aria-hidden', 'true');
    expect(el).toHaveClass('sq-skeleton');
    expect(el.style.animation).toContain('sq-skeleton-shimmer');
    expect(el.style.animation).toContain('--sq-duration-slow');
    expect(el.style.backgroundImage).toContain('linear-gradient');
  });
});
