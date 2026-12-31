import { describe, expect, it } from 'vitest';
import { humanizeStatus } from './portal-display';

describe('portal display helpers', () => {
  it('humanizes raw API statuses', () => {
    expect(humanizeStatus('SCHEDULED')).toBe('Scheduled');
    expect(humanizeStatus('partially_paid')).toBe('Partially paid');
    expect(humanizeStatus('no-show')).toBe('No show');
    expect(humanizeStatus('IN_PROGRESS')).toBe('In progress');
    expect(humanizeStatus(null)).toBe('—');
    expect(humanizeStatus('')).toBe('—');
  });
});
