'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { HrWorkspace } from './workspace';

export default function HrPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('HR & workforce')} description={t('Rosters, attendance, leave and credentials.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading workforce data..." />
        </ContentPanel>
      </div>
    );
  }

  return <HrWorkspace apiFetch={apiFetch} />;
}
