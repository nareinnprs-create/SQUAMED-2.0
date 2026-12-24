'use client';

import { HrConsultantPanel } from './HrConsultantPanel';
import { HrCoveragePanel } from './HrCoveragePanel';
import { HrCredentialingPanel } from './HrCredentialingPanel';
import { HrIndiaStatutoryPayrollPanel } from './HrIndiaStatutoryPayrollPanel';
import { HrOrganogramPanel } from './HrOrganogramPanel';
import { HrStatutoryPanel } from './HrStatutoryPanel';
import { HrWellnessPanel } from './HrWellnessPanel';
import type { HrApiFetch, HrRow } from './HrShared';

export function HrIndiaPanel({
  apiFetch,
  tab,
  employees,
}: {
  apiFetch: HrApiFetch;
  tab: string;
  employees: HrRow[];
}) {
  if (tab === 'organogram') return <HrOrganogramPanel apiFetch={apiFetch} employees={employees} />;
  if (tab === 'consultants') return <HrConsultantPanel apiFetch={apiFetch} employees={employees} />;
  if (tab === 'credentialing') return <HrCredentialingPanel apiFetch={apiFetch} employees={employees} />;
  if (tab === 'statutory') return <HrStatutoryPanel apiFetch={apiFetch} employees={employees} />;
  if (tab === 'statutory-payroll') return <HrIndiaStatutoryPayrollPanel apiFetch={apiFetch} employees={employees} />;
  if (tab === 'coverage') return <HrCoveragePanel apiFetch={apiFetch} employees={employees} />;
  if (tab === 'wellness') return <HrWellnessPanel apiFetch={apiFetch} employees={employees} />;
  return null;
}
