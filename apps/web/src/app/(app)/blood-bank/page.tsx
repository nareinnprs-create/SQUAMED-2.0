'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { BloodBankWorkspace } from './workspace';

export default function BloodBankPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Blood bank" description="Stock, donors, crossmatch, issue and transfusion." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the blood bank..." />
        </ContentPanel>
      </div>
    );
  }

  return <BloodBankWorkspace apiFetch={apiFetch} />;
}
