'use client';

import {
  Badge,
  Button,
  ContentPanel,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';

export interface LabFlowRound {
  id: string;
  ward: string | null;
  collectorId: string | null;
  roundDate: string;
  status: string;
  startedAt: string | null;
  completedAt: string | null;
}

export interface LabFlowTask {
  id: string;
  roundId: string | null;
  patientId: string | null;
  orderRef: string | null;
  sampleType: string | null;
  barcode: string | null;
  status: string;
  collectedAt: string | null;
}

export interface LabFlowAccession {
  id: string;
  patientId: string | null;
  barcode: string;
  sampleType: string | null;
  status: string;
  accessionedAt: string | null;
}

export interface LabFlowResult {
  id: string;
  accessionId: string | null;
  patientId: string | null;
  testName: string;
  resultValue: string | null;
  unit: string | null;
  flag: string | null;
  status: string;
  enteredBy: string | null;
  enteredAt: string | null;
}

export interface LabFlowCallback {
  id: string;
  resultId: string | null;
  patientId: string | null;
  calledTo: string | null;
  readBackBy: string | null;
  status: string;
  calledAt: string | null;
}

export interface LabFlowReport {
  id: string;
  accessionId: string | null;
  patientId: string | null;
  reportRef: string | null;
  status: string;
  releasedBy: string | null;
  releasedAt: string | null;
}

export function labFlowStatusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'COLLECTED', 'RECEIVED', 'VERIFIED', 'CLOSED', 'RELEASED'].includes(upper)) return 'success';
  if (['MISSED', 'REJECTED', 'AMENDED'].includes(upper)) return 'critical';
  if (['PENDING', 'PLANNED', 'DRAFT'].includes(upper)) return 'warning';
  if (['IN_PROGRESS', 'ACCESSIONED', 'CALLED'].includes(upper)) return 'information';
  return 'neutral';
}

export interface LabWorklistBoardProps {
  rounds?: LabFlowRound[];
  tasks?: LabFlowTask[];
  accessions?: LabFlowAccession[];
  results?: LabFlowResult[];
  callbacks?: LabFlowCallback[];
  reports?: LabFlowReport[];
  busy?: string | null;
  onRoundStatus?: (id: string, status: string) => void;
  onTaskStatus?: (id: string, status: string) => void;
  onAccessionStatus?: (id: string, status: string) => void;
  onResultStatus?: (id: string, status: string) => void;
  onCallbackStatus?: (id: string, status: string) => void;
  onReportStatus?: (id: string, status: string) => void;
}

export function LabWorklistBoard({
  rounds,
  tasks,
  accessions,
  results,
  callbacks,
  reports,
  busy,
  onRoundStatus,
  onTaskStatus,
  onAccessionStatus,
  onResultStatus,
  onCallbackStatus,
  onReportStatus,
}: LabWorklistBoardProps) {
  return (
    <Stack gap={16}>
      {rounds !== undefined ? (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: 12 }}>
          {rounds.length === 0 ? <ContentPanel>{t('No collection rounds planned.')}</ContentPanel> : null}
          {rounds.map((round) => (
            <ContentPanel key={round.id}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                <strong>{round.ward ?? t('Unassigned ward')}</strong>
                <Badge variant={labFlowStatusTone(round.status)}>{round.status}</Badge>
              </div>
              <div style={{ marginTop: 6, fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                {round.roundDate} · {round.collectorId ? round.collectorId.slice(0, 8) : t('No collector')}
              </div>
              <Can anyOf="labflow:write:lab">
                <div style={{ display: 'flex', gap: 6, marginTop: 10 }}>
                  {round.status === 'PLANNED' ? (
                    <Button
                      size="sm"
                      disabled={busy === `round-${round.id}`}
                      onClick={() => onRoundStatus?.(round.id, 'IN_PROGRESS')}
                    >
                      {t('Start round')}
                    </Button>
                  ) : null}
                  {round.status === 'IN_PROGRESS' ? (
                    <Button
                      size="sm"
                      disabled={busy === `round-${round.id}`}
                      onClick={() => onRoundStatus?.(round.id, 'COMPLETED')}
                    >
                      {t('Complete round')}
                    </Button>
                  ) : null}
                </div>
              </Can>
            </ContentPanel>
          ))}
        </div>
      ) : null}

      {tasks !== undefined ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Order ref')}</TableHead>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Sample type')}</TableHead>
                <TableHead>{t('Barcode')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {tasks.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>{t('No collection tasks.')}</TableCell>
                </TableRow>
              ) : null}
              {tasks.map((task) => (
                <TableRow key={task.id}>
                  <TableCell>{task.orderRef ?? '-'}</TableCell>
                  <TableCell>{task.patientId ? task.patientId.slice(0, 8) : '-'}</TableCell>
                  <TableCell>{task.sampleType ?? '-'}</TableCell>
                  <TableCell>{task.barcode ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={labFlowStatusTone(task.status)}>{task.status}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="labflow:write:lab">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {task.status === 'PENDING' ? (
                          <>
                            <Button
                              size="sm"
                              disabled={busy === `task-${task.id}`}
                              onClick={() => onTaskStatus?.(task.id, 'COLLECTED')}
                            >
                              {t('Mark collected')}
                            </Button>
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `task-${task.id}`}
                              onClick={() => onTaskStatus?.(task.id, 'MISSED')}
                            >
                              {t('Missed')}
                            </Button>
                          </>
                        ) : null}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {accessions !== undefined ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Barcode')}</TableHead>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Sample type')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Accessioned at')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {accessions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>{t('No accessioned samples.')}</TableCell>
                </TableRow>
              ) : null}
              {accessions.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.barcode}</TableCell>
                  <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                  <TableCell>{row.sampleType ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={labFlowStatusTone(row.status)}>{row.status}</Badge>
                  </TableCell>
                  <TableCell>{row.accessionedAt ?? '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="labflow:write:lab">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'ACCESSIONED' ? (
                          <Button
                            size="sm"
                            disabled={busy === `accession-${row.id}`}
                            onClick={() => onAccessionStatus?.(row.id, 'RECEIVED')}
                          >
                            {t('Receive')}
                          </Button>
                        ) : null}
                        {row.status !== 'REJECTED' ? (
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy === `accession-${row.id}`}
                            onClick={() => onAccessionStatus?.(row.id, 'REJECTED')}
                          >
                            {t('Reject')}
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
      ) : null}

      {results !== undefined ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Test')}</TableHead>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Result')}</TableHead>
                <TableHead>{t('Flag')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {results.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>{t('No results entered.')}</TableCell>
                </TableRow>
              ) : null}
              {results.map((row) => {
                const critical = row.flag === 'CRITICAL';
                return (
                  <TableRow
                    key={row.id}
                    style={critical ? { background: 'var(--sq-critical-bg, rgba(220, 38, 38, 0.08))' } : undefined}
                  >
                    <TableCell>{row.testName}</TableCell>
                    <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                    <TableCell>
                      {row.resultValue ?? '-'}
                      {row.unit ? ` ${row.unit}` : ''}
                    </TableCell>
                    <TableCell>
                      {row.flag ? <Badge variant={critical ? 'critical' : labFlowStatusTone(row.flag === 'NORMAL' ? 'VERIFIED' : 'IN_PROGRESS')}>{row.flag}</Badge> : '-'}
                    </TableCell>
                    <TableCell>
                      <Badge variant={labFlowStatusTone(row.status)}>{row.status}</Badge>
                    </TableCell>
                    <TableCell>
                      <Can anyOf="labflow:write:lab">
                        <div style={{ display: 'flex', gap: 6 }}>
                          {row.status === 'DRAFT' ? (
                            <Button
                              size="sm"
                              disabled={busy === `result-${row.id}`}
                              onClick={() => onResultStatus?.(row.id, 'VERIFIED')}
                            >
                              {t('Verify')}
                            </Button>
                          ) : null}
                          {row.status === 'VERIFIED' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `result-${row.id}`}
                              onClick={() => onResultStatus?.(row.id, 'AMENDED')}
                            >
                              {t('Amend')}
                            </Button>
                          ) : null}
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {callbacks !== undefined ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Result')}</TableHead>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Called to')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Called at')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {callbacks.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>{t('No critical callbacks.')}</TableCell>
                </TableRow>
              ) : null}
              {callbacks.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.resultId ? row.resultId.slice(0, 8) : '-'}</TableCell>
                  <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                  <TableCell>{row.calledTo ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={labFlowStatusTone(row.status)}>{row.status}</Badge>
                  </TableCell>
                  <TableCell>{row.calledAt ?? '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="labflow:write:lab">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'PENDING' ? (
                          <Button
                            size="sm"
                            disabled={busy === `callback-${row.id}`}
                            onClick={() => onCallbackStatus?.(row.id, 'CALLED')}
                          >
                            {t('Mark called')}
                          </Button>
                        ) : null}
                        {row.status === 'CALLED' ? (
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy === `callback-${row.id}`}
                            onClick={() => onCallbackStatus?.(row.id, 'CLOSED')}
                          >
                            {t('Close callback')}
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
      ) : null}

      {reports !== undefined ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Report ref')}</TableHead>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Released at')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {reports.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>{t('No reports.')}</TableCell>
                </TableRow>
              ) : null}
              {reports.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.reportRef ?? '-'}</TableCell>
                  <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                  <TableCell>
                    <Badge variant={labFlowStatusTone(row.status)}>{row.status}</Badge>
                  </TableCell>
                  <TableCell>{row.releasedAt ?? '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="labflow:release:report">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'PENDING' ? (
                          <Button
                            size="sm"
                            disabled={busy === `report-${row.id}`}
                            onClick={() => onReportStatus?.(row.id, 'RELEASED')}
                          >
                            {t('Release report')}
                          </Button>
                        ) : null}
                        {row.status === 'RELEASED' ? (
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy === `report-${row.id}`}
                            onClick={() => onReportStatus?.(row.id, 'AMENDED')}
                          >
                            {t('Amend report')}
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
      ) : null}
    </Stack>
  );
}
