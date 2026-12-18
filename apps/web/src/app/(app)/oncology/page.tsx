'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { OncologyWorkspace } from './workspace';

export default function OncologyPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Oncology & Day Care')}
          description={t('Cancer diagnosis, chemotherapy orders, day-care admissions, infusions and follow-up.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading oncology data..." />
        </ContentPanel>
      </div>
    );
  }

  return <OncologyWorkspace apiFetch={apiFetch} />;
}
