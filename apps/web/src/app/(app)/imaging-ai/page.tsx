'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useAuth } from '@squamed/auth';
import { useApi } from '../../../lib/use-api';
import { useShellStore } from '@/lib/shell-store';
import { hospitalIdFromToken } from '@/components/shell/hospital-selector';
import { ImagingAiWorkspace } from './workspace';

export default function Page() {
  const { apiFetch, isReady } = useApi();
  const { accessToken } = useAuth();
  const storeHospitalId = useShellStore((state) => state.hospitalId);
  const hospitalId = hospitalIdFromToken(accessToken) ?? storeHospitalId ?? '';

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Imaging AI')} description={t('Routes, dispatches and findings.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <ImagingAiWorkspace apiFetch={apiFetch} hospitalId={hospitalId} />;
}
