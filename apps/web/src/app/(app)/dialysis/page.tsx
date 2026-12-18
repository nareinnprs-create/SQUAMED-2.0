'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { DialysisWorkspace } from './workspace';

export default function DialysisPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Dialysis')} description={t('Patient assessment, session scheduling, vitals and prescriptions.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading dialysis data..." />
        </ContentPanel>
      </div>
    );
  }

  return <DialysisWorkspace apiFetch={apiFetch} />;
}
