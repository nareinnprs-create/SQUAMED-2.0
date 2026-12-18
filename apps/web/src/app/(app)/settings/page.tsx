'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { SettingsWorkspace } from './workspace';

export default function SettingsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Settings')} description={t('Your account, security and notification history.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading settings..." />
        </ContentPanel>
      </div>
    );
  }

  return <SettingsWorkspace apiFetch={apiFetch} />;
}
