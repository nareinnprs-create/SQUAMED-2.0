'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { SetupWizardWorkspace } from './workspace';

export default function SetupWizardPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Hospital Setup Wizard')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <SetupWizardWorkspace apiFetch={apiFetch} />;
}
