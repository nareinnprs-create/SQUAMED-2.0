'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { PaediatricsWorkspace } from './workspace';

export default function PaediatricsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Paediatrics')} description={t('Paediatric OPD, growth, immunisation, admissions and newborn follow-up.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading paediatric records..." />
        </ContentPanel>
      </div>
    );
  }

  return <PaediatricsWorkspace apiFetch={apiFetch} />;
}
