'use client';

import { useState } from 'react';
import { PageHeader, Stack, Tabs, TabsContent, TabsList, TabsTrigger } from '@squamed/ui';
import { Can } from '@/components/can';
import { AutomationTab } from './tabs/AutomationTab';
import { CommercialTab } from './tabs/CommercialTab';
import { DataPlatformTab } from './tabs/DataPlatformTab';
import { DeveloperTab } from './tabs/DeveloperTab';
import { ObservabilityTab } from './tabs/ObservabilityTab';
import { OnboardingTab } from './tabs/OnboardingTab';
import { ReliabilityTab } from './tabs/ReliabilityTab';
import { ResidencyTab } from './tabs/ResidencyTab';
import { SecurityTab } from './tabs/SecurityTab';
import type { ApiFetch } from './shared';

export function PlatformOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('observability');

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Platform operations"
        description="Observability, tenant lifecycle, security controls, HA/DR, commercial readiness, developer platform and data platform."
      />
      <Stack gap={16}>
        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="observability">Observability</TabsTrigger>
            <TabsTrigger value="onboarding">Onboarding</TabsTrigger>
            <TabsTrigger value="security">Security</TabsTrigger>
            <TabsTrigger value="reliability">Reliability</TabsTrigger>
            <TabsTrigger value="commercial">Commercial</TabsTrigger>
            <TabsTrigger value="developer">Developer</TabsTrigger>
            <TabsTrigger value="automation">Automation</TabsTrigger>
            <TabsTrigger value="data-platform">Data platform</TabsTrigger>
            <TabsTrigger value="residency">Residency</TabsTrigger>
          </TabsList>

          <TabsContent value="observability">
            <Can anyOf="platform-ops:read:observability">
              <ObservabilityTab apiFetch={apiFetch} />
            </Can>
          </TabsContent>
          <TabsContent value="onboarding">
            <Can anyOf="platform-ops:read:onboarding">
              <OnboardingTab apiFetch={apiFetch} />
            </Can>
          </TabsContent>
          <TabsContent value="security">
            <Can anyOf="platform-ops:read:security">
              <SecurityTab apiFetch={apiFetch} />
            </Can>
          </TabsContent>
          <TabsContent value="reliability">
            <Can anyOf="platform-ops:read:reliability">
              <ReliabilityTab apiFetch={apiFetch} />
            </Can>
          </TabsContent>
          <TabsContent value="commercial">
            <Can anyOf="platform-ops:read:commercial">
              <CommercialTab apiFetch={apiFetch} />
            </Can>
          </TabsContent>
          <TabsContent value="developer">
            <Can anyOf="platform-ops:read:developer">
              <DeveloperTab apiFetch={apiFetch} />
            </Can>
          </TabsContent>
          <TabsContent value="automation">
            <Can anyOf="platform-ops:read:automation">
              <AutomationTab apiFetch={apiFetch} />
            </Can>
          </TabsContent>
          <TabsContent value="data-platform">
            <Can
              allOf={[
                'data-platform:read:warehouse',
                'data-platform:read:quality',
                'data-platform:read:retention',
                'data-platform:read:search',
              ]}
            >
              <DataPlatformTab apiFetch={apiFetch} />
            </Can>
          </TabsContent>
          <TabsContent value="residency">
            <Can anyOf="integrationhub:read:residency">
              <ResidencyTab apiFetch={apiFetch} />
            </Can>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
