'use client';

import { useEffect } from 'react';
import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useAuth, usePermission } from '@squamed/auth';
import { useApi } from '@/lib/use-api';
import { useShellStore } from '@/lib/shell-store';
import { hospitalIdFromToken } from '@/components/shell/hospital-selector';
import { MarketplaceWorkspace } from './workspace';

interface HospitalOption {
  id: string;
  name: string;
  code?: string;
}

export default function MarketplacePage() {
  const { apiFetch, isReady } = useApi();
  const { accessToken } = useAuth();
  const canReadDevelopers = usePermission('developer:read:app');
  const storeHospitalId = useShellStore((state) => state.hospitalId);
  const setHospitalId = useShellStore((state) => state.setHospitalId);
  const pinnedHospitalId = hospitalIdFromToken(accessToken);
  const hospitalId = pinnedHospitalId ?? storeHospitalId ?? '';

  // A platform admin has no hospital claim; pick the first hospital and persist it in the shell
  // store so installs, upgrades and the rest of the shell agree on one tenant.
  useEffect(() => {
    if (!isReady || hospitalId) return;
    let cancelled = false;
    apiFetch<HospitalOption[]>('/hospital-config/hospitals')
      .then((hospitals) => {
        if (!cancelled && Array.isArray(hospitals) && hospitals.length > 0) {
          const preferred = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
          setHospitalId(preferred.id);
        }
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, [apiFetch, hospitalId, isReady, setHospitalId]);

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Marketplace')}
          description={t('Certified listings a hospital can install: agents, connectors, packs.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the marketplace..." />
        </ContentPanel>
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Marketplace')}
        description={t('Certified listings a hospital can install: agents, connectors, packs.')}
      />
      <MarketplaceWorkspace apiFetch={apiFetch} hospitalId={hospitalId} canReadDevelopers={canReadDevelopers} />
    </div>
  );
}
