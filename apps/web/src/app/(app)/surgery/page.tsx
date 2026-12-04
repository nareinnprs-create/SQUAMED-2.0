'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { SurgeryWorkspace } from './workspace';

export default function SurgeryPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Theatre" description="Theatre list, checklist, intra-op and anaesthesia." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the theatre list..." />
        </ContentPanel>
      </div>
    );
  }

  return <SurgeryWorkspace apiFetch={apiFetch} />;
}
