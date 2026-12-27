'use client';

import { Button, PatientBanner, useI18n } from '@squamed/ui';
import { useShellStore } from '@/lib/shell-store';
import { usePatientContextCarry } from '@/lib/use-patient-context-carry';

/**
 * Session-scoped patient context above the shell content. Set by the patient
 * record and 360 pages; persists across routes until explicitly dismissed (✕),
 * so clinical pages keep the active patient in view. Cleared only via the
 * banner's close button — no route-based auto-clear.
 */
export function PatientContextBar() {
  const { t } = useI18n();
  const patient = usePatientContextCarry();
  const visit = useShellStore((state) => state.activeVisit);
  const setPatient = useShellStore((state) => state.setPatient);
  const setVisit = useShellStore((state) => state.setVisit);

  if (!patient) return null;

  return (
    <div
      role="region"
      aria-label={t('shell.patient.context')}
      style={{
        display: 'flex',
        alignItems: 'flex-start',
        gap: 10,
        marginBottom: 14,
      }}
    >
      <div style={{ flex: 1, minWidth: 0 }}>
        <PatientBanner
          name={patient.name}
          mrn={patient.mrn}
          dateOfBirth={patient.dateOfBirth ?? ''}
          gender={patient.gender ?? '—'}
          age={patient.age ?? 0}
          bloodGroup={patient.bloodGroup}
          allergySummary={patient.allergySummary}
          isEmergency={patient.isEmergency ?? false}
        />
      </div>
      {visit ? (
        <div
          role="region"
          aria-label={t('shell.visit.context')}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 6,
            padding: '6px 10px',
            borderRadius: 8,
            border: '1px solid var(--sq-border, #d8dee9)',
            background: 'var(--sq-surface, #fff)',
            fontSize: 13,
            whiteSpace: 'nowrap',
          }}
        >
          <strong>{visit.visitNumber}</strong>
          <span>{visit.visitType}</span>
          <span style={{ opacity: 0.7 }}>{visit.status}</span>
          <button
            type="button"
            aria-label={t('shell.visit.clear')}
            title={t('shell.visit.clear')}
            onClick={() => setVisit(null)}
            style={{ border: 0, background: 'transparent', cursor: 'pointer', fontSize: 13 }}
          >
            {'✕'}
          </button>
        </div>
      ) : null}
      <Button
        variant="outline"
        size="sm"
        aria-label={t('shell.patient.clear')}
        title={t('shell.patient.clear')}
        onClick={() => setPatient(null)}
      >
        {'✕'}
      </Button>
    </div>
  );
}
