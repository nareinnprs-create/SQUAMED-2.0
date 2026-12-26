import { describe, expect, it } from 'vitest';
import { TerminologyWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/terminology/code-systems' && method === 'GET') {
    return [
      { id: 'cs1', code: 'ICD-10', name: 'ICD 10th Revision', version: '2019', status: 'ACTIVE' },
    ];
  }
  if (path === '/terminology/code-systems' && method === 'POST') return { id: 'cs2' };
  if (path === '/terminology/concept-maps') {
    return method === 'GET'
      ? [
          {
            id: 'cm1',
            sourceSystem: 'ICD-10',
            sourceCode: 'E11',
            targetSystem: 'SNOMED-CT',
            targetCode: '44054006',
            equivalence: 'EQUIVALENT',
            status: 'ACTIVE',
          },
        ]
      : { id: 'cm2' };
  }
  if (path === '/terminology/fhir-resources') {
    return method === 'GET'
      ? [
          {
            id: 'fh1',
            patientId: null,
            resourceType: 'Observation',
            resourceId: 'obs-1',
            fhirVersion: 'R4',
            status: 'VALID',
            validatedAt: '2026-01-01T10:00:00Z',
          },
        ]
      : { id: 'fh2' };
  }
  if (path === '/terminology/hl7-messages') {
    return method === 'GET'
      ? [
          {
            id: 'hl1',
            messageType: 'ADT^A01',
            direction: 'INBOUND',
            messageControlId: 'MSG-001',
            status: 'RECEIVED',
            processedAt: null,
          },
        ]
      : { id: 'hl2' };
  }
  if (path === '/terminology/dicom-studies') {
    return method === 'GET'
      ? [
          {
            id: 'di1',
            patientId: null,
            studyUid: '1.2.840.113619',
            modality: 'CT',
            accessionNo: 'ACC-1',
            pacsUrl: null,
            status: 'REGISTERED',
          },
        ]
      : { id: 'di2' };
  }
  if (path === '/terminology/ihe-documents') {
    return method === 'GET'
      ? [
          {
            id: 'ih1',
            patientId: null,
            documentType: 'DischargeSummary',
            documentUid: '1.2.3.4',
            repositoryUrl: null,
            status: 'SUBMITTED',
          },
        ]
      : { id: 'ih2' };
  }
  if (path === '/terminology/namaste-mappings') {
    return method === 'GET'
      ? [{ id: 'nm1', diagnosisCode: 'E11', namasteCode: 'NAM-001', description: 'Diabetes', status: 'ACTIVE' }]
      : { id: 'nm2' };
  }
  if (path === '/terminology/summary') {
    return {
      activeCodeSystems: 6,
      activeConceptMaps: 1,
      validFhirResources: 1,
      processedHl7Messages: 0,
      availableDicomStudies: 1,
      acceptedIheDocuments: 1,
      activeNamasteMappings: 1,
      totalRecords: 11,
    };
  }
  return {};
}

describe('TerminologyWorkspace', () => {
  it('renders summary and registry tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TerminologyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Terminology & Interop Registry')).toBe(true);
    expect(textIncludes(mounted.container, 'Active code systems')).toBe(true);
    expect(textIncludes(mounted.container, 'ICD-10')).toBe(true);

    await clickButton(mounted.container, 'Concept maps');
    await flush();
    expect(textIncludes(mounted.container, '44054006')).toBe(true);

    await clickButton(mounted.container, 'HL7');
    await flush();
    expect(textIncludes(mounted.container, 'MSG-001')).toBe(true);

    await clickButton(mounted.container, 'DICOM');
    await flush();
    expect(textIncludes(mounted.container, '1.2.840.113619')).toBe(true);

    await clickButton(mounted.container, 'IHE');
    await flush();
    expect(textIncludes(mounted.container, 'DischargeSummary')).toBe(true);

    await clickButton(mounted.container, 'NAMASTE');
    await flush();
    expect(textIncludes(mounted.container, 'NAM-001')).toBe(true);
    mounted.unmount();
  });

  it('creates a code system', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TerminologyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Code system code', 'LOINC');
    await typeInto(mounted.container, 'Code system name', 'LOINC Codes');
    await typeInto(mounted.container, 'Code system version', '2.78');
    await clickButton(mounted.container, 'Create code system');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/terminology/code-systems' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      code: 'LOINC',
      name: 'LOINC Codes',
      version: '2.78',
    });
    mounted.unmount();
  });
});
