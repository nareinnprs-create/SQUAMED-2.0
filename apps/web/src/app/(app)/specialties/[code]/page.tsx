'use client';

import { useParams } from 'next/navigation';
import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../../lib/use-api';
import { SpecialtyDeepLinkWorkspace } from './workspace';

export default function SpecialtyDeepLinkPage() {
  const params = useParams<{ code: string }>();
  const { apiFetch, isReady } = useApi();
  const code = params.code ?? '';

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Specialty Clinic')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <SpecialtyDeepLinkWorkspace code={code} apiFetch={apiFetch} />;
}
