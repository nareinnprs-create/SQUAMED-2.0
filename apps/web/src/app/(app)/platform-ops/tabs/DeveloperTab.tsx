'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, RowActions, SelectField, TextField, errorMessage, formatDate, type ApiFetch } from '../shared';

interface DevApiKey {
  id: string;
  developerName: string;
  keyName: string;
  keyPrefix: string;
  scopes: string[];
  environment: string;
  status: string;
  expiresAt: string | null;
  createdAt: string | null;
}

interface IssuedKey {
  key: DevApiKey;
  secret: string;
}

interface ApiVersion {
  id: string;
  version: string;
  status: string;
  releasedAt: string;
  sunsetAt: string | null;
}

interface ListingVersion {
  id: string;
  listingCode: string;
  version: string;
  status: string;
  securityGatePassed: boolean;
  sandboxKeyPrefix: string | null;
  releasedAt: string | null;
}

interface ApiDocsMetadata {
  service: string;
  version: string;
  openapiUrl: string;
  swaggerUrl: string;
  fhirBase: string;
  currentVersion: string | null;
  supportedVersions: ApiVersion[];
  rateLimitPolicy: string;
  authMethods: string[];
  scopes: string[];
  documents: string[];
}

export function DeveloperTab({ apiFetch }: { apiFetch: ApiFetch }) {
  const [keys, setKeys] = useState<DevApiKey[]>([]);
  const [versions, setVersions] = useState<ApiVersion[]>([]);
  const [listings, setListings] = useState<ListingVersion[]>([]);
  const [docs, setDocs] = useState<ApiDocsMetadata | null>(null);
  const [issued, setIssued] = useState<IssuedKey | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [keyForm, setKeyForm] = useState({
    developerName: '',
    keyName: '',
    scopes: 'patient:read:patient,encounter:read:encounter',
    environment: 'SANDBOX',
  });
  const [versionForm, setVersionForm] = useState({ version: 'v1', status: 'CURRENT' });
  const [listingForm, setListingForm] = useState({ listingCode: '', version: '1.0.0', changelog: '', securityGatePassed: true });

  const load = useCallback(async () => {
    try {
      const [keyData, versionData, listingData, docData] = await Promise.all([
        apiFetch<DevApiKey[]>('/platform-ops/developer/api-keys'),
        apiFetch<ApiVersion[]>('/platform-ops/developer/api-versions'),
        apiFetch<ListingVersion[]>('/platform-ops/developer/listing-versions'),
        apiFetch<ApiDocsMetadata>('/platform-ops/developer/api-docs/metadata'),
      ]);
      setKeys(keyData);
      setVersions(versionData);
      setListings(listingData);
      setDocs(docData);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load developer platform data'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<void>, success: string, failure: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(success);
      await load();
    } catch (e) {
      setError(errorMessage(e, failure));
    } finally {
      setBusy(false);
    }
  }

  async function issueKey() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const scopes = keyForm.scopes
        .split(/[,\s]+/)
        .map((scope) => scope.trim())
        .filter(Boolean);
      const result = await apiFetch<IssuedKey>('/platform-ops/developer/api-keys', {
        method: 'POST',
        body: JSON.stringify({
          developerName: keyForm.developerName,
          keyName: keyForm.keyName,
          scopes,
          environment: keyForm.environment,
        }),
      });
      setIssued(result);
      setNotice('API key issued. Copy the secret now; it will not be shown again.');
      setKeyForm({ ...keyForm, developerName: '', keyName: '' });
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to issue API key'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={16}>
      <Notice error={error} notice={notice} />

      {issued ? (
        <Panel title="New API key secret" description="Returned once; only a SHA-256 hash is stored by the backend.">
          <div style={{ fontSize: 13 }}>
            Prefix: <strong>{issued.key.keyPrefix}</strong> · Environment: <strong>{issued.key.environment}</strong>
          </div>
          <code style={{ display: 'block', padding: 8, border: '1px solid var(--sq-border)', borderRadius: 8, wordBreak: 'break-all' }}>
            {issued.secret}
          </code>
        </Panel>
      ) : null}

      <Panel title="Scoped developer API keys" description="Sandbox and production keys scoped to explicit permissions.">
        <DataTable
          headers={['Developer', 'Key name', 'Prefix', 'Scopes', 'Environment', 'Status', 'Created', 'Actions']}
          rows={keys.map((row) => [
            row.developerName,
            row.keyName,
            row.keyPrefix,
            row.scopes.join(', '),
            row.environment,
            <Badge key={row.id} variant={row.status === 'ACTIVE' ? 'success' : 'critical'}>
              {row.status}
            </Badge>,
            formatDate(row.createdAt),
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:developer">
              {row.status === 'ACTIVE' ? (
                <Button
                  size="sm"
                  variant="danger"
                  loading={busy}
                  onClick={() =>
                    void run(
                      async () => {
                        await apiFetch(`/platform-ops/developer/api-keys/${row.id}/revoke`, { method: 'POST', body: '{}' });
                      },
                      'API key revoked.',
                      'Failed to revoke API key',
                    )
                  }
                >
                  Revoke
                </Button>
              ) : null}
            </Can>,
          ])}
          empty="No developer API keys issued."
        />
        <Can anyOf="platform-ops:manage:developer">
          <FormRow>
            <TextField label="Developer name" value={keyForm.developerName} onChange={(value) => setKeyForm({ ...keyForm, developerName: value })} />
            <TextField label="Key name" value={keyForm.keyName} onChange={(value) => setKeyForm({ ...keyForm, keyName: value })} />
            <TextField label="Scopes (comma separated)" value={keyForm.scopes} onChange={(value) => setKeyForm({ ...keyForm, scopes: value })} />
            <SelectField
              label="Environment"
              value={keyForm.environment}
              onChange={(value) => setKeyForm({ ...keyForm, environment: value })}
              options={[
                { value: 'SANDBOX', label: 'Sandbox' },
                { value: 'PRODUCTION', label: 'Production' },
              ]}
            />
          </FormRow>
          <Button loading={busy} disabled={!keyForm.developerName.trim() || !keyForm.keyName.trim() || !keyForm.scopes.trim()} onClick={() => void issueKey()}>
            Issue API key
          </Button>
        </Can>
      </Panel>

      <Panel title="API versioning" description="Supported API versions and deprecation/sunset windows.">
        <DataTable
          headers={['Version', 'Status', 'Released', 'Sunset']}
          rows={versions.map((row) => [row.version, row.status, formatDate(row.releasedAt), formatDate(row.sunsetAt)])}
          empty="No API versions registered."
        />
        <Can anyOf="platform-ops:manage:developer">
          <FormRow>
            <TextField label="Version" value={versionForm.version} onChange={(value) => setVersionForm({ ...versionForm, version: value })} />
            <SelectField
              label="Status"
              value={versionForm.status}
              onChange={(value) => setVersionForm({ ...versionForm, status: value })}
              options={[
                { value: 'CURRENT', label: 'Current' },
                { value: 'DEPRECATED', label: 'Deprecated' },
                { value: 'SUNSET', label: 'Sunset' },
              ]}
            />
          </FormRow>
          <Button
            loading={busy}
            disabled={!versionForm.version.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/developer/api-versions', {
                    method: 'POST',
                    body: JSON.stringify({ version: versionForm.version, status: versionForm.status }),
                  });
                },
                'API version saved.',
                'Failed to save API version',
              )
            }
          >
            Save API version
          </Button>
        </Can>
      </Panel>

      <Panel title="Marketplace listing versions" description="Versioned listings with security gate and sandbox key metadata.">
        <DataTable
          headers={['Listing', 'Version', 'Status', 'Security gate', 'Sandbox key', 'Released', 'Actions']}
          rows={listings.map((row) => [
            row.listingCode,
            row.version,
            row.status,
            row.securityGatePassed ? 'Passed' : 'Pending',
            row.sandboxKeyPrefix ?? '-',
            formatDate(row.releasedAt),
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:developer">
              <RowActions>
                {row.status !== 'PUBLISHED' ? (
                  <Button
                    size="sm"
                    loading={busy}
                    disabled={!row.securityGatePassed}
                    onClick={() =>
                      void run(
                        async () => {
                          await apiFetch(`/platform-ops/developer/listing-versions/${row.id}/status`, {
                            method: 'PATCH',
                            body: JSON.stringify({ status: 'PUBLISHED' }),
                          });
                        },
                        'Listing version published.',
                        'Failed to publish listing version',
                      )
                    }
                  >
                    Publish
                  </Button>
                ) : (
                  <Button
                    size="sm"
                    variant="outline"
                    loading={busy}
                    onClick={() =>
                      void run(
                        async () => {
                          await apiFetch(`/platform-ops/developer/listing-versions/${row.id}/status`, {
                            method: 'PATCH',
                            body: JSON.stringify({ status: 'DEPRECATED' }),
                          });
                        },
                        'Listing version deprecated.',
                        'Failed to deprecate listing version',
                      )
                    }
                  >
                    Deprecate
                  </Button>
                )}
              </RowActions>
            </Can>,
          ])}
          empty="No listing versions yet."
        />
        <Can anyOf="platform-ops:manage:developer">
          <FormRow>
            <TextField label="Listing code" value={listingForm.listingCode} onChange={(value) => setListingForm({ ...listingForm, listingCode: value })} />
            <TextField label="Version" value={listingForm.version} onChange={(value) => setListingForm({ ...listingForm, version: value })} />
            <TextField label="Changelog" value={listingForm.changelog} onChange={(value) => setListingForm({ ...listingForm, changelog: value })} />
            <SelectField
              label="Security gate"
              value={listingForm.securityGatePassed ? 'true' : 'false'}
              onChange={(value) => setListingForm({ ...listingForm, securityGatePassed: value === 'true' })}
              options={[
                { value: 'true', label: 'Passed' },
                { value: 'false', label: 'Pending' },
              ]}
            />
          </FormRow>
          <Button
            loading={busy}
            disabled={!listingForm.listingCode.trim() || !listingForm.version.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/developer/listing-versions', {
                    method: 'POST',
                    body: JSON.stringify({
                      listingCode: listingForm.listingCode,
                      version: listingForm.version,
                      changelog: listingForm.changelog || undefined,
                      securityGatePassed: listingForm.securityGatePassed,
                    }),
                  });
                  setListingForm({ ...listingForm, listingCode: '', changelog: '' });
                },
                'Listing version created.',
                'Failed to create listing version',
              )
            }
          >
            Create listing version
          </Button>
        </Can>
      </Panel>

      <Panel title="API docs metadata" description="OpenAPI, Swagger, FHIR endpoints, auth methods, scopes and rate-limit policy.">
        {docs ? (
          <Stack gap={8}>
            <div style={{ fontSize: 13 }}>
              <strong>{docs.service}</strong> · version {docs.version} · OpenAPI {docs.openapiUrl} · Swagger {docs.swaggerUrl} · FHIR {docs.fhirBase}
            </div>
            <div style={{ fontSize: 13 }}>{docs.rateLimitPolicy}</div>
            <div style={{ fontSize: 13 }}>Auth: {docs.authMethods.join(' · ')}</div>
            <div style={{ fontSize: 13 }}>Scopes: {docs.scopes.join(', ')}</div>
            <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{docs.documents.join(' | ')}</div>
          </Stack>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Loading API docs metadata...</div>
        )}
      </Panel>
    </Stack>
  );
}
