'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { ProgramOpsWorkspace } from './workspace';

export default function ProgramOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('National Program Follow-up & Immunization')}
          description={t('Immunization, national program follow-up tasks, NTEP, NCD screening, Tele-MANAS and sickle/thalassemia follow-up.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading national program follow-up..." />
        </ContentPanel>
      </div>
    );
  }

  return <ProgramOpsWorkspace apiFetch={apiFetch} />;
}
