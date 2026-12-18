'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { PharmacyWorkspace } from './workspace';

export default function PharmacyPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Pharmacy')} description={t('Batch and expiry stock control, dispensing and registers.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading pharmacy..." />
        </ContentPanel>
      </div>
    );
  }

  return <PharmacyWorkspace apiFetch={apiFetch} />;
}
