'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Card, CardContent, CardHeader, Stack, StatusIndicator } from '@squamed/ui';
import { useApi } from '@/lib/use-api';

interface AuthorizePreview {
  appName: string;
  clientId: string;
  scopes: string[];
}

interface AuthorizedCode {
  code: string;
  redirectTo: string;
  state: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

/** The browser's query string, read without next/navigation so the page stays a plain client component. */
export function readQuery(): { clientId: string; redirectUri: string; scopes: string[]; state: string | null } {
  const params = new URLSearchParams(window.location.search);
  return {
    clientId: params.get('client_id') ?? '',
    redirectUri: params.get('redirect_uri') ?? '',
    scopes: params.getAll('scope'),
    state: params.get('state'),
  };
}

// `navigate` is a seam for the test harness: jsdom cannot perform a real navigation.
export function ConsentView({
  apiFetch,
  navigate = (url: string) => window.location.assign(url),
}: {
  apiFetch: ApiFetch;
  navigate?: (url: string) => void;
}) {
  const [request, setRequest] = useState<ReturnType<typeof readQuery> | null>(null);
  const [preview, setPreview] = useState<AuthorizePreview | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    const query = readQuery();
    setRequest(query);
    if (!query.clientId || !query.redirectUri) {
      setError('This authorization request is missing its client or redirect URI.');
      return;
    }
    const params = new URLSearchParams({ clientId: query.clientId });
    query.scopes.forEach((scope) => params.append('scopes', scope));
    try {
      setPreview(await apiFetch<AuthorizePreview>(`/oauth/authorize/preview?${params.toString()}`));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not read the authorization request.');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function approve() {
    if (!request) return;
    setBusy(true);
    try {
      const result = await apiFetch<AuthorizedCode>('/oauth/authorize', {
        method: 'POST',
        body: JSON.stringify({
          clientId: request.clientId,
          redirectUri: request.redirectUri,
          scopes: request.scopes,
          state: request.state,
        }),
      });
      navigate(result.redirectTo);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not authorize the app.');
      setBusy(false);
    }
  }

  function deny() {
    if (!request) return;
    const separator = request.redirectUri.includes('?') ? '&' : '?';
    const state = request.state ? `&state=${encodeURIComponent(request.state)}` : '';
    navigate(`${request.redirectUri}${separator}error=access_denied${state}`);
  }

  return (
    <div style={{ padding: 24, maxWidth: 640 }}>
      <Card>
        <CardHeader>
          <h1 style={{ margin: 0, fontSize: 20, lineHeight: '28px', fontWeight: 600 }}>Authorize access</h1>
        </CardHeader>
        <CardContent>
          <Stack gap={16}>
            {error ? <StatusIndicator tone="critical" label={error} /> : null}
            {!preview && !error ? <StatusIndicator tone="information" label="Loading the request..." /> : null}

            {preview ? (
              <>
                <p style={{ margin: 0 }}>
                  <strong>{preview.appName}</strong> is asking to act on your behalf with these permissions:
                </p>
                <Stack gap={8} style={{ margin: 0, paddingLeft: 20 }}>
                  {preview.scopes.map((scope) => (
                    <li key={scope}>
                      <Badge variant="information">{scope}</Badge>
                    </li>
                  ))}
                </Stack>
                <p style={{ margin: 0, color: 'var(--sq-fg-muted)', fontSize: 13 }}>
                  You will be sent back to {request?.redirectUri ? new URL(request.redirectUri).host : 'the app'}.
                  Approving issues a code the app exchanges for a short-lived key; revoking the key later stops it
                  immediately.
                </p>
                <Stack direction="row" gap={12}>
                  <Button onClick={() => void approve()} disabled={busy}>
                    Approve
                  </Button>
                  <Button variant="ghost" onClick={deny} disabled={busy}>
                    Deny
                  </Button>
                </Stack>
              </>
            ) : null}
          </Stack>
        </CardContent>
      </Card>
    </div>
  );
}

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
