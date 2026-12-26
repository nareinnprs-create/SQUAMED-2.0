'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const WAF_ACTIONS = ['BLOCK', 'ALLOW', 'LOG'];

interface SiemAlert {
  id: string;
  source: string;
  severity: string;
  alertType: string;
  status: string;
  occurredAt: string | null;
}
interface SocTicket {
  id: string;
  title: string;
  severity: string;
  assignedTo: string | null;
  status: string;
  openedAt: string | null;
  closedAt: string | null;
}
interface WafPolicy {
  id: string;
  policyName: string;
  ruleExpression: string | null;
  action: string;
  status: string;
}
interface DdosEvent {
  id: string;
  sourceIp: string | null;
  peakRps: number | null;
  mitigation: string | null;
  status: string;
  occurredAt: string | null;
}
interface PamApproval {
  id: string;
  userId: string | null;
  resourceName: string;
  reason: string | null;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}
interface BreakGlassReview {
  id: string;
  breakGlassRef: string;
  reviewer: string | null;
  status: string;
  reviewedAt: string | null;
  findings: string | null;
}
interface SbomScan {
  id: string;
  componentCount: number;
  vulnerabilityCount: number;
  status: string;
  scannedAt: string | null;
}
interface VulnerabilityScan {
  id: string;
  scanType: string;
  criticalCount: number;
  highCount: number;
  status: string;
  scannedAt: string | null;
  reportRef: string | null;
}
interface RedTeamFinding {
  id: string;
  title: string;
  severity: string;
  status: string;
  remediation: string | null;
}
interface ForensicsCase {
  id: string;
  caseName: string;
  evidenceRef: string | null;
  status: string;
  openedAt: string | null;
  closedAt: string | null;
}
interface KeyRotation {
  id: string;
  keyAlias: string;
  rotationDue: string | null;
  status: string;
  rotatedAt: string | null;
}
interface TenantCheck {
  id: string;
  checkName: string;
  result: string;
  details: string | null;
  checkedAt: string | null;
}
interface Summary {
  openSiemAlerts: number;
  criticalSiemAlerts: number;
  openSocTickets: number;
  activeWafPolicies: number;
  ongoingDdosEvents: number;
  pendingPamApprovals: number;
  pendingBreakGlassReviews: number;
  vulnerableSbomScans: number;
  criticalVulnerabilities: number;
  openRedTeamFindings: number;
  openForensicsCases: number;
  keysDueRotation: number;
  failedTenantChecks: number;
}

const initialForms: Record<string, Record<string, string>> = {
  siem: { source: '', severity: 'HIGH', alertType: '' },
  soc: { title: '', severity: 'HIGH' },
  waf: { policyName: '', action: 'BLOCK', ruleExpression: '' },
  ddos: { sourceIp: '', peakRps: '', mitigation: '' },
  pam: { userId: '', resourceName: '', reason: '' },
  breakglass: { breakGlassRef: '', reviewer: '', findings: '' },
  sbom: { componentCount: '', vulnerabilityCount: '' },
  vapt: { scanType: '', criticalCount: '', highCount: '', reportRef: '' },
  redteam: { title: '', severity: 'HIGH', remediation: '' },
  forensics: { caseName: '', evidenceRef: '' },
  keys: { keyAlias: '', rotationDue: '' },
  tenant: { checkName: '', result: 'PASS', details: '' },
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['CLOSED', 'MITIGATED', 'APPROVED', 'REVIEWED', 'CLEAN', 'PATCHED', 'COMPLETED', 'ROTATED', 'PASS', 'ACTIVE', 'TRIAGED', 'CONTAINED'].includes(upper)) {
    return 'success';
  }
  if (['CRITICAL', 'FAIL', 'REJECTED', 'EXPIRED', 'ESCALATED', 'VULNERABLE', 'FAILED', 'REVOKED', 'ONGOING'].includes(upper)) return 'critical';
  if (['OPEN', 'PENDING', 'PAUSED'].includes(upper)) return 'warning';
  if (['INVESTIGATING', 'IN_REMEDIATION'].includes(upper)) return 'information';
  return 'neutral';
}

export function SecurityConsoleWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('siem');
  const [siem, setSiem] = useState<SiemAlert[]>([]);
  const [soc, setSoc] = useState<SocTicket[]>([]);
  const [waf, setWaf] = useState<WafPolicy[]>([]);
  const [ddos, setDdos] = useState<DdosEvent[]>([]);
  const [pam, setPam] = useState<PamApproval[]>([]);
  const [breakGlass, setBreakGlass] = useState<BreakGlassReview[]>([]);
  const [sbom, setSbom] = useState<SbomScan[]>([]);
  const [vapt, setVapt] = useState<VulnerabilityScan[]>([]);
  const [redTeam, setRedTeam] = useState<RedTeamFinding[]>([]);
  const [forensics, setForensics] = useState<ForensicsCase[]>([]);
  const [keys, setKeys] = useState<KeyRotation[]>([]);
  const [tenantChecks, setTenantChecks] = useState<TenantCheck[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [forms, setForms] = useState(initialForms);

  const load = useCallback(async () => {
    try {
      const [si, so, wa, dd, pa, bg, sb, va, rt, fo, ke, te, su] = await Promise.all([
        apiFetch<SiemAlert[]>('/security-console/siem-alerts').catch(() => [] as SiemAlert[]),
        apiFetch<SocTicket[]>('/security-console/soc-tickets').catch(() => [] as SocTicket[]),
        apiFetch<WafPolicy[]>('/security-console/waf-policies').catch(() => [] as WafPolicy[]),
        apiFetch<DdosEvent[]>('/security-console/ddos-events').catch(() => [] as DdosEvent[]),
        apiFetch<PamApproval[]>('/security-console/pam-approvals').catch(() => [] as PamApproval[]),
        apiFetch<BreakGlassReview[]>('/security-console/break-glass-reviews').catch(() => [] as BreakGlassReview[]),
        apiFetch<SbomScan[]>('/security-console/sbom-scans').catch(() => [] as SbomScan[]),
        apiFetch<VulnerabilityScan[]>('/security-console/vulnerability-scans').catch(() => [] as VulnerabilityScan[]),
        apiFetch<RedTeamFinding[]>('/security-console/red-team').catch(() => [] as RedTeamFinding[]),
        apiFetch<ForensicsCase[]>('/security-console/forensics').catch(() => [] as ForensicsCase[]),
        apiFetch<KeyRotation[]>('/security-console/key-rotations').catch(() => [] as KeyRotation[]),
        apiFetch<TenantCheck[]>('/security-console/tenant-checks').catch(() => [] as TenantCheck[]),
        apiFetch<Summary>('/security-console/summary').catch(() => null),
      ]);
      setSiem(Array.isArray(si) ? si : []);
      setSoc(Array.isArray(so) ? so : []);
      setWaf(Array.isArray(wa) ? wa : []);
      setDdos(Array.isArray(dd) ? dd : []);
      setPam(Array.isArray(pa) ? pa : []);
      setBreakGlass(Array.isArray(bg) ? bg : []);
      setSbom(Array.isArray(sb) ? sb : []);
      setVapt(Array.isArray(va) ? va : []);
      setRedTeam(Array.isArray(rt) ? rt : []);
      setForensics(Array.isArray(fo) ? fo : []);
      setKeys(Array.isArray(ke) ? ke : []);
      setTenantChecks(Array.isArray(te) ? te : []);
      setSummary(su);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load security console');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['secconsole'], load);

  function setField(section: string, key: string, value: string) {
    setForms((prev) => ({ ...prev, [section]: { ...prev[section], [key]: value } }));
  }

  async function act(path: string, key: string, body: Record<string, unknown>, method = 'POST', done?: string) {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      if (done) setNotice(done);
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createSection(section: string, path: string, body: Record<string, unknown>, done: string) {
    const ok = await act(path, section, body, 'POST', done);
    if (ok) setForms((prev) => ({ ...prev, [section]: initialForms[section] }));
  }

  const cards = summary
    ? [
        { label: 'Open SIEM alerts', value: String(summary.openSiemAlerts ?? 0) },
        { label: 'Critical SIEM alerts', value: String(summary.criticalSiemAlerts ?? 0) },
        { label: 'Open SOC tickets', value: String(summary.openSocTickets ?? 0) },
        { label: 'Active WAF policies', value: String(summary.activeWafPolicies ?? 0) },
        { label: 'Ongoing DDoS events', value: String(summary.ongoingDdosEvents ?? 0) },
        { label: 'Pending PAM approvals', value: String(summary.pendingPamApprovals ?? 0) },
        { label: 'Pending break-glass reviews', value: String(summary.pendingBreakGlassReviews ?? 0) },
        { label: 'Vulnerable SBOM scans', value: String(summary.vulnerableSbomScans ?? 0) },
        { label: 'Critical vulnerabilities', value: String(summary.criticalVulnerabilities ?? 0) },
        { label: 'Open red-team findings', value: String(summary.openRedTeamFindings ?? 0) },
        { label: 'Open forensics cases', value: String(summary.openForensicsCases ?? 0) },
        { label: 'Keys due rotation', value: String(summary.keysDueRotation ?? 0) },
        { label: 'Failed tenant checks', value: String(summary.failedTenantChecks ?? 0) },
      ]
    : [];

  const f = (section: string, key: string) => forms[section]?.[key] ?? '';

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Security Console')}
        description="SIEM, SOC, WAF, DDoS, PAM, break-glass, SBOM, VAPT, red team, forensics, key rotation and tenant isolation checks."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
            {cards.map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="siem">SIEM</TabsTrigger>
            <TabsTrigger value="soc">SOC</TabsTrigger>
            <TabsTrigger value="waf">WAF</TabsTrigger>
            <TabsTrigger value="ddos">DDoS</TabsTrigger>
            <TabsTrigger value="pam">PAM</TabsTrigger>
            <TabsTrigger value="breakglass">Break-glass</TabsTrigger>
            <TabsTrigger value="sbom">SBOM</TabsTrigger>
            <TabsTrigger value="vapt">VAPT</TabsTrigger>
            <TabsTrigger value="redteam">Red team</TabsTrigger>
            <TabsTrigger value="forensics">Forensics</TabsTrigger>
            <TabsTrigger value="keys">Key rotation</TabsTrigger>
            <TabsTrigger value="tenant">Tenant checks</TabsTrigger>
          </TabsList>

          <TabsContent value="siem">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Source</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Occurred at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {siem.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No SIEM alerts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {siem.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.source}</TableCell>
                        <TableCell>{row.alertType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.severity)}>{row.severity}</Badge>
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.occurredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="secconsole:write:security">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `siem-${row.id}`}
                                  onClick={() => void act(`/security-console/siem-alerts/${row.id}/status`, `siem-${row.id}`, { status: 'TRIAGED' }, 'PATCH')}
                                >
                                  Triage
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `siem-${row.id}`}
                                  onClick={() => void act(`/security-console/siem-alerts/${row.id}/status`, `siem-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                >
                                  Close
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record SIEM alert</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="SIEM source" value={f('siem', 'source')} onChange={(e) => setField('siem', 'source', e.target.value)} />
                      <Select label="SIEM severity" value={f('siem', 'severity')} onChange={(e) => setField('siem', 'severity', e.target.value)}>
                        {SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Input label="SIEM alert type" value={f('siem', 'alertType')} onChange={(e) => setField('siem', 'alertType', e.target.value)} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'siem' || !f('siem', 'source').trim() || !f('siem', 'alertType').trim()}
                        onClick={() =>
                          void createSection(
                            'siem',
                            '/security-console/siem-alerts',
                            { source: f('siem', 'source'), severity: f('siem', 'severity'), alertType: f('siem', 'alertType') },
                            'SIEM alert recorded.',
                          )
                        }
                      >
                        Create alert
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="soc">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Title</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Assigned to</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Opened at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {soc.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No SOC tickets.</TableCell>
                      </TableRow>
                    ) : null}
                    {soc.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.severity)}>{row.severity}</Badge>
                        </TableCell>
                        <TableCell>{row.assignedTo ? row.assignedTo.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.openedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="secconsole:manage:incident">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `soc-${row.id}`}
                                  onClick={() => void act(`/security-console/soc-tickets/${row.id}/status`, `soc-${row.id}`, { status: 'INVESTIGATING' }, 'PATCH')}
                                >
                                  Investigate
                                </Button>
                              ) : null}
                              {['OPEN', 'INVESTIGATING'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `soc-${row.id}`}
                                  onClick={() => void act(`/security-console/soc-tickets/${row.id}/status`, `soc-${row.id}`, { status: 'CONTAINED' }, 'PATCH')}
                                >
                                  Contain
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `soc-${row.id}`}
                                  onClick={() => void act(`/security-console/soc-tickets/${row.id}/status`, `soc-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                >
                                  Close ticket
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:manage:incident">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open SOC ticket</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="SOC title" value={f('soc', 'title')} onChange={(e) => setField('soc', 'title', e.target.value)} />
                      <Select label="SOC severity" value={f('soc', 'severity')} onChange={(e) => setField('soc', 'severity', e.target.value)}>
                        {SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'soc' || !f('soc', 'title').trim()}
                        onClick={() =>
                          void createSection('soc', '/security-console/soc-tickets', { title: f('soc', 'title'), severity: f('soc', 'severity') }, 'SOC ticket opened.')
                        }
                      >
                        Create ticket
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="waf">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Policy</TableHead>
                      <TableHead>Action</TableHead>
                      <TableHead>Rule</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {waf.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No WAF policies.</TableCell>
                      </TableRow>
                    ) : null}
                    {waf.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.policyName}</TableCell>
                        <TableCell>{row.action}</TableCell>
                        <TableCell>{row.ruleExpression ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="secconsole:write:security">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `waf-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/security-console/waf-policies/${row.id}/status`,
                                  `waf-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Pause' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New WAF policy</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="WAF policy name" value={f('waf', 'policyName')} onChange={(e) => setField('waf', 'policyName', e.target.value)} />
                      <Select label="WAF action" value={f('waf', 'action')} onChange={(e) => setField('waf', 'action', e.target.value)}>
                        {WAF_ACTIONS.map((a) => (
                          <option key={a} value={a}>
                            {a}
                          </option>
                        ))}
                      </Select>
                      <Input label="WAF rule expression" value={f('waf', 'ruleExpression')} onChange={(e) => setField('waf', 'ruleExpression', e.target.value)} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'waf' || !f('waf', 'policyName').trim()}
                        onClick={() =>
                          void createSection(
                            'waf',
                            '/security-console/waf-policies',
                            { policyName: f('waf', 'policyName'), action: f('waf', 'action'), ruleExpression: f('waf', 'ruleExpression') || null },
                            'WAF policy saved.',
                          )
                        }
                      >
                        Create policy
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ddos">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Source IP</TableHead>
                      <TableHead>Peak RPS</TableHead>
                      <TableHead>Mitigation</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Occurred at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {ddos.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No DDoS events.</TableCell>
                      </TableRow>
                    ) : null}
                    {ddos.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.sourceIp ?? '-'}</TableCell>
                        <TableCell>{row.peakRps ?? '-'}</TableCell>
                        <TableCell>{row.mitigation ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.occurredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="secconsole:write:security">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `ddos-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/security-console/ddos-events/${row.id}/status`,
                                  `ddos-${row.id}`,
                                  { status: row.status === 'MITIGATED' ? 'ONGOING' : 'MITIGATED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'MITIGATED' ? 'Mark ongoing' : 'Mark mitigated'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log DDoS event</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="DDoS source IP" value={f('ddos', 'sourceIp')} onChange={(e) => setField('ddos', 'sourceIp', e.target.value)} />
                      <Input label="DDoS peak RPS" type="number" value={f('ddos', 'peakRps')} onChange={(e) => setField('ddos', 'peakRps', e.target.value)} />
                      <Input label="DDoS mitigation" value={f('ddos', 'mitigation')} onChange={(e) => setField('ddos', 'mitigation', e.target.value)} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'ddos'}
                        onClick={() =>
                          void createSection(
                            'ddos',
                            '/security-console/ddos-events',
                            {
                              sourceIp: f('ddos', 'sourceIp') || null,
                              peakRps: f('ddos', 'peakRps') ? Number(f('ddos', 'peakRps')) : null,
                              mitigation: f('ddos', 'mitigation') || null,
                            },
                            'DDoS event logged.',
                          )
                        }
                      >
                        Log event
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="pam">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Resource</TableHead>
                      <TableHead>User</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Approved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pam.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No PAM approvals.</TableCell>
                      </TableRow>
                    ) : null}
                    {pam.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.resourceName}</TableCell>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.approvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="secconsole:write:security">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `pam-${row.id}`}
                                    onClick={() => void act(`/security-console/pam-approvals/${row.id}/status`, `pam-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `pam-${row.id}`}
                                    onClick={() => void act(`/security-console/pam-approvals/${row.id}/status`, `pam-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `pam-${row.id}`}
                                  onClick={() => void act(`/security-console/pam-approvals/${row.id}/status`, `pam-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                >
                                  Expire
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request PAM approval</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="PAM user ID" value={f('pam', 'userId')} onChange={(e) => setField('pam', 'userId', e.target.value)} />
                      <Input label="PAM resource" value={f('pam', 'resourceName')} onChange={(e) => setField('pam', 'resourceName', e.target.value)} />
                      <Input label="PAM reason" value={f('pam', 'reason')} onChange={(e) => setField('pam', 'reason', e.target.value)} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'pam' || !f('pam', 'resourceName').trim()}
                        onClick={() =>
                          void createSection(
                            'pam',
                            '/security-console/pam-approvals',
                            { userId: f('pam', 'userId') || null, resourceName: f('pam', 'resourceName'), reason: f('pam', 'reason') || null },
                            'PAM approval requested.',
                          )
                        }
                      >
                        Request approval
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="breakglass">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Break-glass ref</TableHead>
                      <TableHead>Reviewer</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reviewed at</TableHead>
                      <TableHead>Findings</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {breakGlass.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No break-glass reviews.</TableCell>
                      </TableRow>
                    ) : null}
                    {breakGlass.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.breakGlassRef}</TableCell>
                        <TableCell>{row.reviewer ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reviewedAt ?? '-'}</TableCell>
                        <TableCell>{row.findings ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="secconsole:manage:incident">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'REVIEWED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `bg-${row.id}`}
                                  onClick={() => void act(`/security-console/break-glass-reviews/${row.id}/status`, `bg-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                                >
                                  Mark reviewed
                                </Button>
                              ) : null}
                              {row.status !== 'ESCALATED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `bg-${row.id}`}
                                  onClick={() => void act(`/security-console/break-glass-reviews/${row.id}/status`, `bg-${row.id}`, { status: 'ESCALATED' }, 'PATCH')}
                                >
                                  Escalate
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log break-glass review</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Break-glass reference" value={f('breakglass', 'breakGlassRef')} onChange={(e) => setField('breakglass', 'breakGlassRef', e.target.value)} />
                      <Input label="Break-glass reviewer" value={f('breakglass', 'reviewer')} onChange={(e) => setField('breakglass', 'reviewer', e.target.value)} />
                    </div>
                    <Textarea
                      aria-label="Break-glass findings"
                      rows={2}
                      value={f('breakglass', 'findings')}
                      onChange={(e) => setField('breakglass', 'findings', e.target.value)}
                    />
                    <div>
                      <Button
                        disabled={busy === 'breakglass' || !f('breakglass', 'breakGlassRef').trim()}
                        onClick={() =>
                          void createSection(
                            'breakglass',
                            '/security-console/break-glass-reviews',
                            {
                              breakGlassRef: f('breakglass', 'breakGlassRef'),
                              reviewer: f('breakglass', 'reviewer') || null,
                              findings: f('breakglass', 'findings') || null,
                            },
                            'Break-glass review logged.',
                          )
                        }
                      >
                        Log review
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sbom">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Components</TableHead>
                      <TableHead>Vulnerabilities</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Scanned at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sbom.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No SBOM scans.</TableCell>
                      </TableRow>
                    ) : null}
                    {sbom.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.componentCount}</TableCell>
                        <TableCell>{row.vulnerabilityCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.scannedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record SBOM scan</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="SBOM components" type="number" value={f('sbom', 'componentCount')} onChange={(e) => setField('sbom', 'componentCount', e.target.value)} />
                      <Input label="SBOM vulnerabilities" type="number" value={f('sbom', 'vulnerabilityCount')} onChange={(e) => setField('sbom', 'vulnerabilityCount', e.target.value)} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'sbom'}
                        onClick={() =>
                          void createSection(
                            'sbom',
                            '/security-console/sbom-scans',
                            {
                              componentCount: f('sbom', 'componentCount') ? Number(f('sbom', 'componentCount')) : 0,
                              vulnerabilityCount: f('sbom', 'vulnerabilityCount') ? Number(f('sbom', 'vulnerabilityCount')) : 0,
                            },
                            'SBOM scan recorded.',
                          )
                        }
                      >
                        Record scan
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="vapt">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Scan type</TableHead>
                      <TableHead>Critical</TableHead>
                      <TableHead>High</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Report ref</TableHead>
                      <TableHead>Scanned at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {vapt.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No vulnerability scans.</TableCell>
                      </TableRow>
                    ) : null}
                    {vapt.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.scanType}</TableCell>
                        <TableCell>{row.criticalCount}</TableCell>
                        <TableCell>{row.highCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reportRef ?? '-'}</TableCell>
                        <TableCell>{row.scannedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record vulnerability scan</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="VAPT scan type" value={f('vapt', 'scanType')} onChange={(e) => setField('vapt', 'scanType', e.target.value)} />
                      <Input label="VAPT critical count" type="number" value={f('vapt', 'criticalCount')} onChange={(e) => setField('vapt', 'criticalCount', e.target.value)} />
                      <Input label="VAPT high count" type="number" value={f('vapt', 'highCount')} onChange={(e) => setField('vapt', 'highCount', e.target.value)} />
                      <Input label="VAPT report ref" value={f('vapt', 'reportRef')} onChange={(e) => setField('vapt', 'reportRef', e.target.value)} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'vapt' || !f('vapt', 'scanType').trim()}
                        onClick={() =>
                          void createSection(
                            'vapt',
                            '/security-console/vulnerability-scans',
                            {
                              scanType: f('vapt', 'scanType'),
                              criticalCount: f('vapt', 'criticalCount') ? Number(f('vapt', 'criticalCount')) : 0,
                              highCount: f('vapt', 'highCount') ? Number(f('vapt', 'highCount')) : 0,
                              reportRef: f('vapt', 'reportRef') || null,
                            },
                            'Vulnerability scan recorded.',
                          )
                        }
                      >
                        Record vulnerability scan
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="redteam">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Title</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Remediation</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {redTeam.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No red-team findings.</TableCell>
                      </TableRow>
                    ) : null}
                    {redTeam.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.severity)}>{row.severity}</Badge>
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.remediation ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="secconsole:manage:incident">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rt-${row.id}`}
                                  onClick={() => void act(`/security-console/red-team/${row.id}/status`, `rt-${row.id}`, { status: 'IN_REMEDIATION' }, 'PATCH')}
                                >
                                  Start remediation
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rt-${row.id}`}
                                  onClick={() => void act(`/security-console/red-team/${row.id}/status`, `rt-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                >
                                  Close finding
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log red-team finding</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Red team title" value={f('redteam', 'title')} onChange={(e) => setField('redteam', 'title', e.target.value)} />
                      <Select label="Red team severity" value={f('redteam', 'severity')} onChange={(e) => setField('redteam', 'severity', e.target.value)}>
                        {SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Red team remediation"
                      rows={2}
                      value={f('redteam', 'remediation')}
                      onChange={(e) => setField('redteam', 'remediation', e.target.value)}
                    />
                    <div>
                      <Button
                        disabled={busy === 'redteam' || !f('redteam', 'title').trim()}
                        onClick={() =>
                          void createSection(
                            'redteam',
                            '/security-console/red-team',
                            { title: f('redteam', 'title'), severity: f('redteam', 'severity'), remediation: f('redteam', 'remediation') || null },
                            'Red-team finding logged.',
                          )
                        }
                      >
                        Log finding
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="forensics">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Evidence ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Opened at</TableHead>
                      <TableHead>Closed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {forensics.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No forensics cases.</TableCell>
                      </TableRow>
                    ) : null}
                    {forensics.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseName}</TableCell>
                        <TableCell>{row.evidenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.openedAt ?? '-'}</TableCell>
                        <TableCell>{row.closedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="secconsole:manage:incident">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `fo-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/security-console/forensics/${row.id}/status`,
                                  `fo-${row.id}`,
                                  { status: row.status === 'OPEN' ? 'CLOSED' : 'OPEN' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'OPEN' ? 'Close case' : 'Reopen case'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:manage:incident">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open forensics case</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Forensics case name" value={f('forensics', 'caseName')} onChange={(e) => setField('forensics', 'caseName', e.target.value)} />
                      <Input label="Forensics evidence ref" value={f('forensics', 'evidenceRef')} onChange={(e) => setField('forensics', 'evidenceRef', e.target.value)} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'forensics' || !f('forensics', 'caseName').trim()}
                        onClick={() =>
                          void createSection(
                            'forensics',
                            '/security-console/forensics',
                            { caseName: f('forensics', 'caseName'), evidenceRef: f('forensics', 'evidenceRef') || null },
                            'Forensics case opened.',
                          )
                        }
                      >
                        Open case
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="keys">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Key alias</TableHead>
                      <TableHead>Rotation due</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Rotated at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {keys.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No key rotation records.</TableCell>
                      </TableRow>
                    ) : null}
                    {keys.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.keyAlias}</TableCell>
                        <TableCell>{row.rotationDue ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.rotatedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="secconsole:write:security">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ROTATED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `key-${row.id}`}
                                  onClick={() => void act(`/security-console/key-rotations/${row.id}/status`, `key-${row.id}`, { status: 'ROTATED' }, 'PATCH')}
                                >
                                  Mark rotated
                                </Button>
                              ) : null}
                              {row.status !== 'REVOKED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `key-${row.id}`}
                                  onClick={() => void act(`/security-console/key-rotations/${row.id}/status`, `key-${row.id}`, { status: 'REVOKED' }, 'PATCH')}
                                >
                                  Revoke
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add key rotation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Key alias" value={f('keys', 'keyAlias')} onChange={(e) => setField('keys', 'keyAlias', e.target.value)} />
                      <Input label="Key rotation due" type="date" value={f('keys', 'rotationDue')} onChange={(e) => setField('keys', 'rotationDue', e.target.value)} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'keys' || !f('keys', 'keyAlias').trim()}
                        onClick={() =>
                          void createSection(
                            'keys',
                            '/security-console/key-rotations',
                            { keyAlias: f('keys', 'keyAlias'), rotationDue: f('keys', 'rotationDue') || null },
                            'Key rotation recorded.',
                          )
                        }
                      >
                        Add key
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tenant">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Check</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Details</TableHead>
                      <TableHead>Checked at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tenantChecks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No tenant isolation checks.</TableCell>
                      </TableRow>
                    ) : null}
                    {tenantChecks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.checkName}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>{row.details ?? '-'}</TableCell>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="secconsole:write:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record tenant isolation check</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Tenant check name" value={f('tenant', 'checkName')} onChange={(e) => setField('tenant', 'checkName', e.target.value)} />
                      <Select label="Tenant check result" value={f('tenant', 'result')} onChange={(e) => setField('tenant', 'result', e.target.value)}>
                        <option value="PASS">PASS</option>
                        <option value="FAIL">FAIL</option>
                      </Select>
                      <Input label="Tenant check details" value={f('tenant', 'details')} onChange={(e) => setField('tenant', 'details', e.target.value)} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'tenant' || !f('tenant', 'checkName').trim()}
                        onClick={() =>
                          void createSection(
                            'tenant',
                            '/security-console/tenant-checks',
                            { checkName: f('tenant', 'checkName'), result: f('tenant', 'result'), details: f('tenant', 'details') || null },
                            'Tenant check recorded.',
                          )
                        }
                      >
                        Record check
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
