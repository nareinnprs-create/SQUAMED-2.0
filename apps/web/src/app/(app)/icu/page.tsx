'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { IcuWorkspace } from './workspace';

export default function IcuPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('ICU')} description={t('Flowsheet, charting and critical alerts.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the ICU..." />
        </ContentPanel>
      </div>
    );
  }

  return <IcuWorkspace apiFetch={apiFetch} />;
}
