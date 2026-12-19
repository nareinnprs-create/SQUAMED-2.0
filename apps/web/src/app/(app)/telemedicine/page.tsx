'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { TelemedicineWorkspace } from './workspace';
import { ConsultRequestsPanel } from './consult-requests';

export default function Page() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Telemedicine')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return (
    <div>
      <TelemedicineWorkspace apiFetch={apiFetch} />
      <div style={{ padding: '0 24px 24px' }}>
        <ConsultRequestsPanel apiFetch={apiFetch} />
      </div>
    </div>
  );
}
