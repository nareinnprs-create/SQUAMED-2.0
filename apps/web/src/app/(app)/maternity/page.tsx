'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { MaternityWorkspace } from './workspace';

export default function MaternityPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Maternity')} description={t('ANC, labour, delivery, newborn, postnatal care and NICU.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading maternity records..." />
        </ContentPanel>
      </div>
    );
  }

  return <MaternityWorkspace apiFetch={apiFetch} />;
}
