'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { NursingWorkspace } from './workspace';

export default function NursingPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Nursing')} description={t('Medication round, observations and handover.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the nursing workspace..." />
        </ContentPanel>
      </div>
    );
  }

  return <NursingWorkspace apiFetch={apiFetch} />;
}
