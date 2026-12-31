'use client';

import { useEffect } from 'react';
import { ErrorState } from '@squamed/ui';

export default function AppError({ error, reset }: { error: Error & { digest?: string }; reset: () => void }) {
  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <div style={{ padding: 24, maxWidth: 640, margin: '0 auto' }}>
      <ErrorState
        title="This page could not be loaded"
        description="Something went wrong while loading this workspace. Retry, or reload if the problem continues."
        onRetry={reset}
      />
    </div>
  );
}
