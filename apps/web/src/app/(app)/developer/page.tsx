'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { DeveloperWorkspace } from './workspace';

export default function DeveloperPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Developer platform')}
          description={t('Third-party apps, their API keys and the scopes they are allowed to use.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the developer platform..." />
        </ContentPanel>
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Developer platform')}
        description={t('Third-party apps, their API keys and the scopes they are allowed to use.')}
      />
      <DeveloperWorkspace apiFetch={apiFetch} />
    </div>
  );
}
