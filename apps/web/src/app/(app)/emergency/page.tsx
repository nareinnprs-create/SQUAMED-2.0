'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { EmergencyWorkspace } from './workspace';

export default function EmergencyPage() {
  const { apiFetch, apiFetchRaw, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Emergency')} description={t('Arrivals, triage and the ED board.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the emergency board..." />
        </ContentPanel>
      </div>
    );
  }

  return <EmergencyWorkspace apiFetch={apiFetch} apiFetchRaw={apiFetchRaw} />;
}
