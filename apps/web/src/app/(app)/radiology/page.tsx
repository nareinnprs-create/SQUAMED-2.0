'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { RadiologyWorkspace } from './workspace';

export default function RadiologyPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Radiology')} description={t('Modality worklist, structured reporting and critical findings.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading radiology..." />
        </ContentPanel>
      </div>
    );
  }

  return <RadiologyWorkspace apiFetch={apiFetch} />;
}
