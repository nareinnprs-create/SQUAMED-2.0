'use client';

import { useApi } from '@/lib/use-api';
import { MobileAppWorkspace } from './workspace';

export default function MobileAppPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <main style={{ minHeight: '100vh', padding: 24, fontFamily: 'system-ui, sans-serif', background: '#f5f7f8', color: '#102a2a' }}>
        <h1 style={{ margin: 0, fontSize: 24 }}>Squamed Mobile</h1>
        <p style={{ marginTop: 8, color: '#4b5f5f' }}>Loading mobile app shell...</p>
      </main>
    );
  }

  return <MobileAppWorkspace apiFetch={apiFetch} />;
}
