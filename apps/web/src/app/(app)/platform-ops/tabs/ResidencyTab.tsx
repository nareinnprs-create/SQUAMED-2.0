'use client';

import { IndiaResidencyPanel } from '../../integrations/india-hub-panels';
import type { ApiFetch } from '../shared';

export function ResidencyTab({ apiFetch }: { apiFetch: ApiFetch }) {
  return <IndiaResidencyPanel apiFetch={apiFetch} />;
}
