import { describe, expect, it, vi } from 'vitest';
import { PatientCardModal } from './PatientCardModal';
import { fixtureApi, flush, mount } from '@/test-support/react-dom-test';

vi.mock('qrcode', () => ({
  default: { toDataURL: vi.fn(async () => 'data:image/png;base64,QRTEST') },
}));

const card = {
  patientId: 'p-1',
  mrn: 'MQ-2026-0001',
  name: 'Asha Rao',
  firstName: 'Asha',
  lastName: 'Rao',
  dateOfBirth: '1990-05-05',
  ageYears: 36,
  gender: 'female',
  bloodGroup: 'O+',
  phone: '9876543210',
  address: 'Pune',
  city: 'Pune',
  qid: 'LEGACY-QID-999',
  identifiers: ['AADHAAR: 555566667777', 'ABHA: 90123456789012'],
  barcodeValue: 'MQ-2026-0001',
  qrPayload: 'SQM-PAT:H1:MQ-2026-0001:p-1',
  issuedAt: '2026-11-18T08:30:00Z',
};

describe('PatientCardModal', () => {
  it('masks Aadhaar, humanizes identifiers and drops legacy QID', async () => {
    const fixture = fixtureApi(() => card);
    const mounted = mount(
      <PatientCardModal apiFetch={fixture.apiFetch} patientId="p-1" onClose={() => {}} />,
    );
    await flush();
    await flush();

    expect(fixture.calls[0]?.path).toBe('/patients/p-1/card');
    const body = document.body.textContent ?? '';
    expect(body).toContain('Aadhaar: XXXX XXXX 7777');
    expect(body).toContain('ABHA number: 90123456789012');
    expect(body).not.toContain('555566667777');
    expect(body).not.toContain('LEGACY-QID-999');
    expect(body).not.toContain('QID');
    expect(body).toContain('Female');
    mounted.unmount();
  });
});
