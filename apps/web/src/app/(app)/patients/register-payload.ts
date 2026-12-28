export interface RegistrationForm {
  firstName: string;
  lastName: string;
  dateOfBirth: string;
  // India: an age is a valid answer when the date of birth is unknown.
  ageYears: string;
  fatherName: string;
  spouseName: string;
  gender: string;
  phone: string;
  email: string;
  nationality: string;
  city: string;
  state: string;
  preferredLanguage: string;
  aadhaar: string;
  pmjayId: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  caregiverName: string;
  caregiverPhone: string;
}

export const PREFERRED_LANGUAGES = [
  { code: 'en', label: 'English' },
  { code: 'hi', label: 'हिन्दी (Hindi)' },
  { code: 'ta', label: 'தமிழ் (Tamil)' },
  { code: 'mr', label: 'मराठी (Marathi)' },
  { code: 'bn', label: 'বাংলা (Bengali)' },
  { code: 'te', label: 'తెలుగు (Telugu)' },
  { code: 'kn', label: 'ಕನ್ನಡ (Kannada)' },
  { code: 'ml', label: 'മലയാളം (Malayalam)' },
  { code: 'gu', label: 'ગુજરાતી (Gujarati)' },
  { code: 'pa', label: 'ਪੰਜਾਬੀ (Punjabi)' },
  { code: 'or', label: 'ଓଡ଼ିଆ (Odia)' },
  { code: 'as', label: 'অসমীয়া (Assamese)' },
  { code: 'ur', label: 'اردو (Urdu)' },
] as const;

function trimmed(value: string): string | undefined {
  const next = value.trim();
  return next ? next : undefined;
}

/**
 * Builds the POST /patients body. Unknown patients send only the flag (server applies
 * sentinel identity + pending status); Indian identifiers are attached as identifier rows.
 * Caregiver phone/name have no dedicated patient column: stored as caregiver contact points.
 */
export function buildRegistrationPayload(
  form: RegistrationForm,
  unknownPatient: boolean,
  idType: string,
  idValue: string,
): Record<string, unknown> {
  const identifiers: Array<{ idType: string; idValue: string }> = [];
  const abha = idValue.trim();
  if (abha) identifiers.push({ idType, idValue: abha });
  const aadhaar = form.aadhaar.replace(/[\s-]/g, '');
  if (aadhaar) identifiers.push({ idType: 'AADHAAR', idValue: aadhaar });
  const pmjay = trimmed(form.pmjayId);
  if (pmjay) identifiers.push({ idType: 'PMJAY', idValue: pmjay });

  const contactPoints: Array<Record<string, unknown>> = [];
  const caregiverName = trimmed(form.caregiverName);
  const caregiverPhone = trimmed(form.caregiverPhone);
  if (caregiverName) contactPoints.push({ type: 'caregiver_name', value: caregiverName, purpose: 'caregiver' });
  if (caregiverPhone) {
    contactPoints.push({ type: 'phone', value: caregiverPhone, purpose: 'caregiver', isPrimary: false });
  }

  const city = trimmed(form.city);
  const state = trimmed(form.state);
  const addresses =
    city || state
      ? [
          {
            type: 'home',
            city,
            stateProvince: state,
            country: trimmed(form.nationality),
            isPrimary: true,
          },
        ]
      : undefined;

  return {
    ...(unknownPatient
      ? { unknownPatient: true }
      : {
          firstName: form.firstName,
          lastName: form.lastName,
          dateOfBirth: form.dateOfBirth || undefined,
          ageYears: !form.dateOfBirth && form.ageYears ? Number(form.ageYears) : undefined,
          fatherName: form.fatherName || undefined,
          spouseName: form.spouseName || undefined,
          gender: form.gender,
        }),
    phone: form.phone || undefined,
    email: form.email || undefined,
    nationality: form.nationality || undefined,
    city: form.city || undefined,
    languagePreference: trimmed(form.preferredLanguage),
    emergencyContactName: trimmed(form.emergencyContactName),
    emergencyContactPhone: trimmed(form.emergencyContactPhone),
    addresses,
    contactPoints: contactPoints.length ? contactPoints : undefined,
    identifiers: identifiers.length ? identifiers : undefined,
  };
}

/** Unknown patients skip the identity fields; known patients need name, gender, and DOB or age. */
export function registrationRequired(
  form: RegistrationForm,
  unknownPatient: boolean,
): boolean {
  const born = Boolean(form.dateOfBirth) || Boolean(form.ageYears.trim());
  return unknownPatient || Boolean(form.firstName.trim() && form.lastName.trim() && born && form.gender);
}
