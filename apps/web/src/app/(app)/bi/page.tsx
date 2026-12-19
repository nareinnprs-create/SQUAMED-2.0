'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { usePermission } from '@squamed/auth';
import { useApi } from '../../../lib/use-api';
import { BiWorkspace } from './workspace';

export default function Page() {
  const { apiFetch, apiFetchRaw, isReady } = useApi();
  const canManageExport = usePermission('bi:manage:export');
  const canWriteForecast = usePermission('twin:write:forecast');
  const canReadTwin = usePermission('twin:read:twin');
  const canReadReport = usePermission('report:read:report');

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Executive view')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return (
    <BiWorkspace
      apiFetch={apiFetch}
      apiFetchRaw={apiFetchRaw}
      canManageExport={canManageExport}
      canWriteForecast={canWriteForecast}
      canReadTwin={canReadTwin}
      canReadReport={canReadReport}
    />
  );
}
