'use client';

import { useState } from 'react';
import { Badge, ContentPanel } from '@squamed/ui';
import type { ApiFetch, PickerOption } from '@/components/pickers/types';
import { EntityPicker, type EntityPickerKind } from '@/components/ux/entity-picker';
import { usePatientContextCarry } from '@/lib/use-patient-context-carry';
import { useShellStore } from '@/lib/shell-store';

export type StatusVariant = 'success' | 'critical' | 'warning' | 'information' | 'neutral';

export function statusLabel(status: string): string {
  return status
    .toLowerCase()
    .split(/[_\s]+/)
    .filter(Boolean)
    .map((word, index) => (index === 0 ? word.charAt(0).toUpperCase() + word.slice(1) : word))
    .join(' ');
}

export function StatusBadge({ status, variant, label }: { status: string; variant: StatusVariant; label?: string }) {
  return <Badge variant={variant}>{label ?? statusLabel(status)}</Badge>;
}

export function EntityField({
  apiFetch,
  kind,
  label,
  value,
  onChange,
  onSelectOption,
}: {
  apiFetch: ApiFetch;
  kind: EntityPickerKind;
  label: string;
  value: string;
  onChange: (id: string) => void;
  onSelectOption?: (option: PickerOption | null) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  const current = selected && selected.id === value ? selected : null;
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind={kind}
      label={label}
      value={current}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
        onSelectOption?.(option);
      }}
    />
  );
}

export function PatientField({
  apiFetch,
  label,
  value,
  onChange,
  onSelect,
}: {
  apiFetch: ApiFetch;
  label: string;
  value: string;
  onChange: (id: string) => void;
  onSelect?: (option: PickerOption | null) => void;
}) {
  const setPatient = useShellStore((state) => state.setPatient);
  return (
    <EntityField
      apiFetch={apiFetch}
      kind="patients"
      label={label}
      value={value}
      onChange={onChange}
      onSelectOption={(option) => {
        if (option) {
          setPatient({
            id: option.id,
            name: option.label,
            mrn: option.subtitle?.replace(/^MRN\s+/i, '') ?? '',
          });
        } else if (useShellStore.getState().activePatient?.id === value) {
          setPatient(null);
        }
        onSelect?.(option);
      }}
    />
  );
}

export function PatientContextBanner() {
  const active = usePatientContextCarry();
  if (!active) return null;
  return (
    <ContentPanel>
      <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap', fontSize: 13 }}>
        <strong>Active patient:</strong>
        <span>{active.name}</span>
        {active.mrn ? <Badge variant="neutral">{active.mrn}</Badge> : null}
        <span style={{ color: 'var(--sq-fg-muted)', fontSize: 12 }}>{active.id}</span>
      </div>
    </ContentPanel>
  );
}
