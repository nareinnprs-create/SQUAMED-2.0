'use client';

import { StatusIndicator } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { ConsentView } from './consent-view';

// A Next.js page may export nothing but its default, so the view and its query reader live beside it.
export default function ConsentPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <StatusIndicator tone="information" label="Loading the authorization request..." />
      </div>
    );
  }

  return <ConsentView apiFetch={apiFetch} />;
}