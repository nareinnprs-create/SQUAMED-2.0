'use client';

import { ContentPanel, PageHeader, Skeleton, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { HomeWorkspace } from './workspace';

export default function HomePage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Home')} description={t('Loading...')} />
        <ContentPanel>
          <Skeleton height={80} />
        </ContentPanel>
      </div>
    );
  }

  return <HomeWorkspace apiFetch={apiFetch} />;
}
