'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { QualityWorkspace } from './workspace';

export default function QualityPage() {
  const { apiFetch, apiFetchRaw, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Quality & statutory registers')} description={t('Incidents, CAPA, audits, indicators, MLC, births, deaths, BMW, IDSP and Schedule H.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the registers..." />
        </ContentPanel>
      </div>
    );
  }

  return <QualityWorkspace apiFetch={apiFetch} apiFetchRaw={apiFetchRaw} />;
}
