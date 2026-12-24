'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { RevenueIntegrityWorkspace } from './workspace';

export default function RevenueIntegrityPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Revenue integrity & reconciliation')}
          description={t('Daily cash/bill/stock reconciliation, waiver approvals, leakage alerts and scheme deductions.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading revenue integrity..." />
        </ContentPanel>
      </div>
    );
  }

  return <RevenueIntegrityWorkspace apiFetch={apiFetch} />;
}
