'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { TherapyWorkspace } from './workspace';

export default function TherapyPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Therapy')} description={t('Allied health referrals, sessions and outcome.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <TherapyWorkspace apiFetch={apiFetch} />;
}
