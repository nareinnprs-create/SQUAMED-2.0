import { describe, expect, it } from 'vitest';
import {
  formatAddressState,
  formatCardIdentifier,
  formatCaregiverContacts,
  formatEmergencyContact,
  formatIdentifierType,
  formatLanguage,
  humanizeStatus,
  maskAadhaar,
  maskIdentifier,
} from './patient-display';

describe('patient display helpers', () => {
  it('masks Aadhaar to the last four digits only', () => {
    expect(maskAadhaar('1234 5678 9012')).toBe('XXXX XXXX 9012');
    expect(maskAadhaar('123456789012')).not.toContain('12345678');
    expect(maskIdentifier('AADHAAR', '1234 5678 9012')).toBe('XXXX XXXX 9012');
    expect(maskIdentifier('aadhaar', '123456789012')).toBe('XXXX XXXX 9012');
  });

  it('leaves non-Aadhaar identifiers intact', () => {
    expect(maskIdentifier('ABHA', '90123456789012')).toBe('90123456789012');
    expect(maskIdentifier('PMJAY', 'PMJ-001')).toBe('PMJ-001');
  });

  it('formats card identifiers with humanized types and masked Aadhaar', () => {
    expect(formatCardIdentifier('ABHA_ADDRESS: name@abdm')).toBe('ABHA address: name@abdm');
    expect(formatCardIdentifier('AADHAAR: 123456789012')).toBe('Aadhaar: XXXX XXXX 9012');
    expect(formatCardIdentifier('NATIONAL_ID: 9988')).toBe('National ID: 9988');
  });

  it('humanizes raw statuses and identifier types', () => {
    expect(humanizeStatus('in-progress')).toBe('In progress');
    expect(humanizeStatus('PARTIALLY_PAID')).toBe('Partially paid');
    expect(humanizeStatus('no-show')).toBe('No show');
    expect(humanizeStatus(null)).toBe('—');
    expect(formatIdentifierType('ABHA')).toBe('ABHA number');
    expect(formatIdentifierType('ABHA_ADDRESS')).toBe('ABHA address');
    expect(formatIdentifierType('PMJAY')).toBe('PM-JAY');
    expect(formatIdentifierType('AADHAAR')).toBe('Aadhaar');
    expect(formatIdentifierType('PASSPORT')).toBe('Passport');
    expect(formatIdentifierType('SOME_CUSTOM')).toBe('Some custom');
  });

  it('formats caregiver contact points, emergency contact, language and state', () => {
    expect(
      formatCaregiverContacts([
        { type: 'caregiver_name', value: 'Asha', purpose: 'caregiver' },
        { type: 'phone', value: '9876543210', purpose: 'caregiver' },
        { type: 'email', value: 'x@y.z', purpose: 'billing' },
      ]),
    ).toEqual(['Name: Asha', 'Phone: 9876543210']);
    expect(
      formatEmergencyContact({
        emergencyContactName: 'Ravi',
        emergencyContactRelation: 'father',
        emergencyContactPhone: '9999999999',
      }),
    ).toBe('Ravi (Father) 9999999999');
    expect(formatEmergencyContact({})).toBeNull();
    expect(formatLanguage('ta')).toBe('Tamil');
    expect(formatLanguage('hi-IN')).toBe('Hindi');
    expect(formatLanguage(null)).toBeNull();
    expect(formatAddressState([{ city: 'Pune', stateProvince: 'Maharashtra', isPrimary: true }])).toBe('Maharashtra');
    expect(formatAddressState([])).toBeNull();
  });
});
