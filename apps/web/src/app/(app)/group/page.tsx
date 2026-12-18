'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { GroupWorkspace } from './workspace';

export default function Page() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Group')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <GroupWorkspace apiFetch={apiFetch} />;
}
