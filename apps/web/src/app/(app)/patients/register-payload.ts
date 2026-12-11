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
  qid: string;
  email: string;
  nationality: string;
  city: string;
}

/**
 * Builds the POST /patients body. Unknown patients send only the flag (server applies
 * sentinel identity + pending status); the optional ABHA identifier is attached when set.
 */
export function buildRegistrationPayload(
  form: RegistrationForm,
  unknownPatient: boolean,
  idType: string,
  idValue: string,
): Record<string, unknown> {
  const identifier = idValue.trim() ? [{ idType, idValue: idValue.trim() }] : undefined;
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
    qid: form.qid || undefined,
    email: form.email || undefined,
    nationality: form.nationality || undefined,
    city: form.city || undefined,
    identifiers: identifier,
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
