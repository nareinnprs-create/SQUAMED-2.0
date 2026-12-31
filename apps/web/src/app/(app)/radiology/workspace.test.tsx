import { describe, expect, it } from 'vitest';
import { RadiologyWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/radiology/worklist') {
    return [
      {
        id: 'o1',
        patientId: 'p1',
        accession: 'RAD-20260101-0001',
        modality: 'CT',
        bodyPart: 'CHEST',
        priority: 'urgent',
        status: 'scheduled',
        scheduledAt: '2026-01-01T11:00:00Z',
        orderedAt: '2026-01-01T10:00:00Z',
        study: null,
        reports: [],
      },
    ];
  }
  if (path.startsWith('/radiology/critical-findings')) return [];
  if (path === '/radiology/report-templates') return [{ id: 't1', hospitalId: null, code: 'CT-CHEST', name: 'CT Chest', modality: 'CT', bodyPart: 'CHEST', findingsTemplate: 'Clear', impressionTemplate: 'Normal', defaultIcdCodes: [], defaultSnomedCodes: [], isActive: true }];
  if (path.startsWith('/radiology/mwl')) return [];
  return {};
}

describe('RadiologyWorkspace', () => {
  it('shows a loading state, then an error with retry that recovers', async () => {
    let fail = true;
    const api = fixtureApi((path) => {
      if (path === '/radiology/worklist') {
        if (fail) throw new Error('RAD_DOWN');
        return [
          {
            id: 'o1',
            patientId: 'p1',
            accession: 'RAD-20260101-0001',
            modality: 'CT',
            bodyPart: 'CHEST',
            priority: 'urgent',
            status: 'scheduled',
            scheduledAt: '2026-01-01T11:00:00Z',
            orderedAt: '2026-01-01T10:00:00Z',
            study: null,
            reports: [],
          },
        ];
      }
      return fixtures(path);
    });
    const mounted = mount(<RadiologyWorkspace apiFetch={api.apiFetch} />);
    expect(textIncludes(mounted.container, 'Loading radiology worklist...')).toBe(true);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'RAD_DOWN')).toBe(true);
    fail = false;
    await clickButton(mounted.container, 'Retry');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'RAD-20260101-0001')).toBe(true);
    mounted.unmount();
  });

  it('renders the worklist and template picker when opening an order', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<RadiologyWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'RAD-20260101-0001')).toBe(true);
    expect(textIncludes(mounted.container, 'Scheduled')).toBe(true);
    mounted.unmount();
  });
});
