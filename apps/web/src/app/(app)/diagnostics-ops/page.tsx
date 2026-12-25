'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { DiagnosticsOpsWorkspace } from './workspace';

export default function DiagnosticsOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Diagnostics Operations')}
          description={t('NABL/EQAS, home collection, outsourced lab, analyzer AMC, traceability and critical result closure.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading diagnostics operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <DiagnosticsOpsWorkspace apiFetch={apiFetch} />;
}
