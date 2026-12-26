import { describe, expect, it } from 'vitest';
import { DicomViewerWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/dicom-viewer/series' && method === 'GET') {
    return [
      {
        id: 'se1',
        patientId: '11111111-1111-1111-1111-111111111111',
        studyUid: '1.2.840.10008.5.1.4.1.1.2',
        seriesUid: '1.2.840.10008.5.1.4.1.1.2.1',
        modality: 'CT',
        bodyPart: 'CHEST',
        imageCount: 2,
        status: 'LOADED',
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/dicom-viewer/series' && method === 'POST') return { id: 'se2' };
  if (path === '/dicom-viewer/series/se1/status' && method === 'PATCH') return { id: 'se1', status: 'FAILED' };
  if (path === '/dicom-viewer/instances' && method === 'GET') {
    return [
      {
        id: 'in1',
        seriesId: 'se1',
        sopInstanceUid: '1.2.840.10008.5.1.4.1.1.2.1.1',
        instanceNumber: 1,
        imageUrl: '/pacs/instance-1.png',
        thumbnailUrl: '/pacs/thumb-1.png',
        status: 'AVAILABLE',
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/dicom-viewer/instances' && method === 'POST') return { id: 'in2' };
  if (path === '/dicom-viewer/instances/in1/status' && method === 'PATCH') return { id: 'in1', status: 'MISSING' };
  if (path === '/dicom-viewer/presets' && method === 'GET') {
    return [
      {
        id: 'pr1',
        presetCode: 'BRAIN',
        name: 'Brain window',
        windowWidth: 80,
        windowLevel: 40,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/dicom-viewer/presets' && method === 'POST') return { id: 'pr2' };
  if (path === '/dicom-viewer/presets/pr1/status' && method === 'PATCH') return { id: 'pr1', status: 'INACTIVE' };
  if (path === '/dicom-viewer/annotations' && method === 'GET') {
    return [
      {
        id: 'an1',
        seriesId: 'se1',
        patientId: null,
        annotationType: 'ARROW',
        coordinates: '100,100 180,160',
        note: 'Nodule suspect',
        status: 'ACTIVE',
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/dicom-viewer/annotations' && method === 'POST') return { id: 'an2' };
  if (path === '/dicom-viewer/annotations/an1/status' && method === 'PATCH') return { id: 'an1', status: 'ARCHIVED' };
  if (path === '/dicom-viewer/layouts' && method === 'GET') {
    return [{ id: 'la1', layoutCode: 'QUAD', name: 'Quad view', rows: 2, cols: 2, status: 'ACTIVE' }];
  }
  if (path === '/dicom-viewer/layouts' && method === 'POST') return { id: 'la2' };
  if (path === '/dicom-viewer/layouts/la1/status' && method === 'PATCH') return { id: 'la1', status: 'INACTIVE' };
  if (path === '/dicom-viewer/session-events' && method === 'GET') {
    return [
      {
        id: 'ev1',
        sessionId: null,
        eventType: 'SERIES_OPENED',
        detail: 'Opened chest CT',
        occurredAt: '2026-01-01T10:05:00Z',
      },
    ];
  }
  if (path === '/dicom-viewer/session-events' && method === 'POST') return { id: 'ev2' };
  if (path === '/dicom-viewer/summary') {
    return {
      loadedSeries: 1,
      failedSeries: 0,
      availableInstances: 1,
      missingInstances: 0,
      activePresets: 1,
      activeAnnotations: 1,
      activeLayouts: 1,
      sessionEvents: 1,
    };
  }
  return {};
}

describe('DicomViewerWorkspace', () => {
  it('renders summary, series viewer and all tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DicomViewerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Loaded series')).toBe(true);
    expect(textIncludes(mounted.container, 'Available instances')).toBe(true);
    expect(textIncludes(mounted.container, '1.2.840.10008.5.1.4.1.1.2')).toBe(true);
    expect(mounted.container.querySelector('[data-testid="dicom-canvas-viewer"]')).toBeTruthy();
    expect(textIncludes(mounted.container, 'Layout 2x2')).toBe(true);

    await clickButton(mounted.container, 'Window presets');
    await flush();
    expect(textIncludes(mounted.container, 'Brain window')).toBe(true);

    await clickButton(mounted.container, 'Annotations');
    await flush();
    expect(textIncludes(mounted.container, 'Nodule suspect')).toBe(true);

    await clickButton(mounted.container, 'Layouts');
    await flush();
    expect(textIncludes(mounted.container, 'Quad view')).toBe(true);

    await clickButton(mounted.container, 'Session events');
    await flush();
    expect(textIncludes(mounted.container, 'SERIES_OPENED')).toBe(true);
    mounted.unmount();
  });

  it('creates a series, preset and annotation and updates statuses', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DicomViewerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Study UID', '1.2.3.4');
    await typeInto(mounted.container, 'Series UID', '1.2.3.4.5');
    await typeInto(mounted.container, 'Modality', 'MR');
    await clickButton(mounted.container, 'Create series');
    await flush();

    const seriesCall = fixture.calls.find((c) => c.path === '/dicom-viewer/series' && c.options?.method === 'POST');
    expect(seriesCall).toBeTruthy();
    expect(JSON.parse(String(seriesCall?.options?.body))).toMatchObject({
      studyUid: '1.2.3.4',
      seriesUid: '1.2.3.4.5',
      modality: 'MR',
    });

    await clickButton(mounted.container, 'Mark failed');
    await flush();
    const seriesPatch = fixture.calls.find((c) => c.path === '/dicom-viewer/series/se1/status' && c.options?.method === 'PATCH');
    expect(JSON.parse(String(seriesPatch?.options?.body))).toEqual({ status: 'FAILED' });

    await clickButton(mounted.container, 'Window presets');
    await flush();
    await typeInto(mounted.container, 'Preset code', 'LUNG');
    await typeInto(mounted.container, 'Preset name', 'Lung window');
    await typeInto(mounted.container, 'Preset window width', '1500');
    await typeInto(mounted.container, 'Preset window level', '-600');
    await clickButton(mounted.container, 'Create preset');
    await flush();
    const presetCall = fixture.calls.find((c) => c.path === '/dicom-viewer/presets' && c.options?.method === 'POST');
    expect(JSON.parse(String(presetCall?.options?.body))).toMatchObject({
      presetCode: 'LUNG',
      name: 'Lung window',
      windowWidth: 1500,
      windowLevel: -600,
    });

    await clickButton(mounted.container, 'Annotations');
    await flush();
    await typeInto(mounted.container, 'Annotation coordinates', '10,20 30,40');
    await clickButton(mounted.container, 'Create annotation');
    await flush();
    const annotationCall = fixture.calls.find((c) => c.path === '/dicom-viewer/annotations' && c.options?.method === 'POST');
    expect(JSON.parse(String(annotationCall?.options?.body))).toMatchObject({
      annotationType: 'ARROW',
      coordinates: '10,20 30,40',
    });
    mounted.unmount();
  });
});
