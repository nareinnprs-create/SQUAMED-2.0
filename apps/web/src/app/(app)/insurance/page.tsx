'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { InsuranceWorkspace } from './workspace';

export default function InsurancePage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Insurance')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <InsuranceWorkspace apiFetch={apiFetch} />;
}
