'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { ProcurementWorkspace } from './workspace';

export default function ProcurementPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Procurement')} description={t('Vendors, requisitions, purchase orders, goods receipt and payments.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading procurement..." />
        </ContentPanel>
      </div>
    );
  }

  return <ProcurementWorkspace apiFetch={apiFetch} />;
}
