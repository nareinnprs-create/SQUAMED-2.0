'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { AiClinicalWorkspace } from './workspace';

export default function AiClinicalPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('AI Clinical Copilot')}
          description={t('Deterministic clinical drafts with PHI redaction, human approval, evaluation and audit.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading AI clinical copilot...')} />
        </ContentPanel>
      </div>
    );
  }

  return <AiClinicalWorkspace apiFetch={apiFetch} />;
}
