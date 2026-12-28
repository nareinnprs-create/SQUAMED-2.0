import { describe, expect, it } from 'vitest';
import { buildRegistrationPayload, registrationRequired, type RegistrationForm } from './register-payload';

const full: RegistrationForm = {
  firstName: 'Asha',
  lastName: 'Rao',
  dateOfBirth: '1990-05-05',
  ageYears: '',
  fatherName: '',
  spouseName: '',
  gender: 'female',
  phone: '9876543210',
  email: 'asha@x.local',
  nationality: 'Indian',
  city: 'Pune',
  state: 'Maharashtra',
  preferredLanguage: 'mr',
  aadhaar: '1234 5678 9012',
  pmjayId: 'PMJAY-001',
  emergencyContactName: 'Ravi Rao',
  emergencyContactPhone: '9876500000',
  caregiverName: 'Meera Rao',
  caregiverPhone: '9876511111',
};

describe('buildRegistrationPayload', () => {
  it('sends identity and India fields for known patients and drops empty optionals', () => {
    expect(buildRegistrationPayload(full, false, 'ABHA', '')).toEqual({
      firstName: 'Asha',
      lastName: 'Rao',
      dateOfBirth: '1990-05-05',
      gender: 'female',
      phone: '9876543210',
      email: 'asha@x.local',
      nationality: 'Indian',
      city: 'Pune',
      languagePreference: 'mr',
      emergencyContactName: 'Ravi Rao',
      emergencyContactPhone: '9876500000',
      addresses: [
        {
          type: 'home',
          city: 'Pune',
          stateProvince: 'Maharashtra',
          country: 'Indian',
          isPrimary: true,
        },
      ],
      contactPoints: [
        { type: 'caregiver_name', value: 'Meera Rao', purpose: 'caregiver' },
        { type: 'phone', value: '9876511111', purpose: 'caregiver', isPrimary: false },
      ],
      identifiers: [
        { idType: 'AADHAAR', idValue: '123456789012' },
        { idType: 'PMJAY', idValue: 'PMJAY-001' },
      ],
    });
    expect(buildRegistrationPayload(full, false, 'ABHA', '')['qid']).toBeUndefined();
  });

  it('unknown patients send only the flag, never identity fields', () => {
    const payload = buildRegistrationPayload(full, true, 'ABHA', '');
    expect(payload['unknownPatient']).toBe(true);
    expect(payload['firstName']).toBeUndefined();
    expect(payload['dateOfBirth']).toBeUndefined();
  });

  it('attaches trimmed ABHA, Aadhaar and PM-JAY identifiers only when set', () => {
    const payload = buildRegistrationPayload(full, false, 'ABHA', ' 12345678901234 ');
    expect(payload['identifiers']).toEqual([
      { idType: 'ABHA', idValue: '12345678901234' },
      { idType: 'AADHAAR', idValue: '123456789012' },
      { idType: 'PMJAY', idValue: 'PMJAY-001' },
    ]);
    const empty = buildRegistrationPayload(
      {
        ...full,
        aadhaar: '  ',
        pmjayId: '',
        city: '',
        state: '',
        caregiverName: '',
        caregiverPhone: '',
      },
      false,
      'ABHA',
      '   ',
    );
    expect(empty['identifiers']).toBeUndefined();
    expect(empty['addresses']).toBeUndefined();
    expect(empty['contactPoints']).toBeUndefined();
  });

  it('maps an ABHA address identifier type unchanged', () => {
    expect(buildRegistrationPayload(full, false, 'ABHA_ADDRESS', ' asha@abdm ')['identifiers']).toContainEqual({
      idType: 'ABHA_ADDRESS',
      idValue: 'asha@abdm',
    });
  });
});

describe('registrationRequired', () => {
  it('requires name, DOB and gender for known patients', () => {
    expect(registrationRequired(full, false)).toBe(true);
    expect(registrationRequired({ ...full, gender: '' }, false)).toBe(false);
  });

  it('never blocks unknown patients', () => {
    expect(registrationRequired({ ...full, firstName: '', lastName: '', dateOfBirth: '', gender: '' }, true)).toBe(true);
  });
});
