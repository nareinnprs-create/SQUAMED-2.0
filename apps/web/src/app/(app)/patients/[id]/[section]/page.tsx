'use client';

import { useParams } from 'next/navigation';
import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../../../lib/use-api';
import { Patient360PlusWorkspace } from './workspace';

export default function Patient360PlusSectionPage() {
  const params = useParams<{ id: string; section: string }>();
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Patient 360')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <Patient360PlusWorkspace apiFetch={apiFetch} patientId={params.id} section={params.section} />;
}
