/** Display helpers for patient registration/detail surfaces (RPT-021). */

const ID_TYPE_LABELS: Record<string, string> = {
  ABHA: 'ABHA number',
  ABHA_NUMBER: 'ABHA number',
  ABHA_ADDRESS: 'ABHA address',
  AADHAAR: 'Aadhaar',
  AADHAR: 'Aadhaar',
  PMJAY: 'PM-JAY',
  PM_JAY: 'PM-JAY',
  NATIONAL_ID: 'National ID',
  PASSPORT: 'Passport',
  OTHER: 'Other',
};

const LANGUAGE_NAMES: Record<string, string> = {
  en: 'English',
  hi: 'Hindi',
  ta: 'Tamil',
  mr: 'Marathi',
  bn: 'Bengali',
  te: 'Telugu',
  kn: 'Kannada',
  ml: 'Malayalam',
  gu: 'Gujarati',
  pa: 'Punjabi',
  or: 'Odia',
  as: 'Assamese',
  ur: 'Urdu',
};

export function humanizeStatus(value: string | null | undefined): string {
  if (!value) return '—';
  return value
    .replace(/[_-]+/g, ' ')
    .trim()
    .split(/\s+/)
    .map((word, index) =>
      index === 0 ? word.charAt(0).toUpperCase() + word.slice(1).toLowerCase() : word.toLowerCase(),
    )
    .join(' ');
}

export function formatIdentifierType(type: string | null | undefined): string {
  if (!type) return 'Other';
  const key = type.trim().toUpperCase();
  return ID_TYPE_LABELS[key] ?? humanizeStatus(type);
}

export function maskAadhaar(value: string): string {
  const digits = value.replace(/\D/g, '');
  if (!digits) return 'XXXX XXXX XXXX';
  return `XXXX XXXX ${digits.slice(-4)}`;
}

export function maskIdentifier(idType: string | null | undefined, value: string): string {
  const key = (idType ?? '').trim().toUpperCase();
  return key.includes('AADHAAR') || key.includes('AADHAR') ? maskAadhaar(value) : value;
}

/** Card identifiers arrive as "TYPE: value" strings; mask Aadhaar and humanize the type. */
export function formatCardIdentifier(identifier: string): string {
  const separator = identifier.indexOf(':');
  if (separator < 0) return identifier;
  const type = identifier.slice(0, separator).trim();
  const value = identifier.slice(separator + 1).trim();
  return `${formatIdentifierType(type)}: ${maskIdentifier(type, value)}`;
}

export function formatGender(value: string | null | undefined): string {
  if (!value) return '';
  return humanizeStatus(value);
}

export function formatLanguage(code: string | null | undefined): string | null {
  if (!code) return null;
  const base = code.trim().toLowerCase().split('-')[0];
  return LANGUAGE_NAMES[base] ?? code;
}

export interface ContactPointView {
  type?: string | null;
  value?: string | null;
  purpose?: string | null;
  isPrimary?: boolean | null;
}

export interface AddressView {
  city?: string | null;
  stateProvince?: string | null;
  isPrimary?: boolean | null;
}

export function formatCaregiverContacts(contactPoints: ContactPointView[] | null | undefined): string[] {
  const rows: string[] = [];
  for (const point of contactPoints ?? []) {
    const type = (point.type ?? '').toLowerCase();
    const purpose = (point.purpose ?? '').toLowerCase();
    if (!point.value) continue;
    if (type === 'caregiver_name') rows.push(`Name: ${point.value}`);
    else if (purpose === 'caregiver' || type.includes('caregiver')) {
      rows.push(`${type === 'phone' ? 'Phone' : humanizeStatus(point.type)}: ${point.value}`);
    }
  }
  return rows;
}

export function formatEmergencyContact(patient: {
  emergencyContactName?: string | null;
  emergencyContactPhone?: string | null;
  emergencyContactRelation?: string | null;
}): string | null {
  const parts = [
    patient.emergencyContactName,
    patient.emergencyContactRelation ? `(${humanizeStatus(patient.emergencyContactRelation)})` : null,
    patient.emergencyContactPhone,
  ].filter(Boolean);
  return parts.length ? parts.join(' ') : null;
}

export function formatAddressState(addresses: AddressView[] | null | undefined): string | null {
  const list = addresses ?? [];
  const primary = list.find((entry) => entry.isPrimary) ?? list[0];
  return primary?.stateProvince ?? null;
}
