import { render, screen } from '@testing-library/react';
import '@testing-library/jest-dom/vitest';
import { describe, expect, it } from 'vitest';
import { Alert } from './Alert';

describe('Alert roles', () => {
  it('uses role=alert for critical and warning variants', () => {
    const { rerender } = render(<Alert variant="critical" title="Allergy conflict" />);
    expect(screen.getByRole('alert')).toHaveTextContent('Allergy conflict');
    rerender(<Alert variant="warning" title="Renal dose warning" />);
    expect(screen.getByRole('alert')).toHaveTextContent('Renal dose warning');
  });

  it('uses role=status for info and success variants', () => {
    const { rerender } = render(<Alert variant="info" title="Saved draft" />);
    expect(screen.getByRole('status')).toHaveTextContent('Saved draft');
    rerender(<Alert variant="success" title="Order signed" />);
    expect(screen.getByRole('status')).toHaveTextContent('Order signed');
  });
});
