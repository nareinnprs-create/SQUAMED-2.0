'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { TherapyWorkspace } from './workspace';

export default function TherapyPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Therapy" description="Allied health referrals, sessions and outcome." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading..." />
        </ContentPanel>
      </div>
    );
  }

  return <TherapyWorkspace apiFetch={apiFetch} />;
}
