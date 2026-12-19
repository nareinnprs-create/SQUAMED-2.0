'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, Modal, Stack, StatusIndicator } from '@squamed/ui';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface PrintLine {
  label: string;
  value: string;
}

interface PrintSection {
  heading: string;
  lines: PrintLine[];
}

interface PrintDocument {
  documentType: string;
  title: string;
  hospitalName?: string | null;
  patientName?: string | null;
  mrn?: string | null;
  admissionId: string;
  generatedAt?: string | null;
  sections: PrintSection[];
}

const PRINT_PATHS: Record<string, string> = {
  'admission-form': 'admission-form',
  'estimated-bill': 'estimated-bill',
  'discharge-summary': 'discharge-summary',
  'final-bill': 'final-bill',
  'deposit-receipt': 'deposit-receipt',
};

export function PrintDocumentModal({
  open,
  apiFetch,
  admissionId,
  documentType,
  depositId,
  onClose,
}: {
  open: boolean;
  apiFetch: ApiFetch;
  admissionId: string;
  documentType: keyof typeof PRINT_PATHS | string;
  depositId?: string;
  onClose: () => void;
}) {
  const [doc, setDoc] = useState<PrintDocument | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const load = useCallback(async () => {
    if (!open || !admissionId || !documentType) return;
    const path = PRINT_PATHS[documentType];
    if (!path) {
      setError('Unknown print document.');
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const query = documentType === 'deposit-receipt' && depositId ? `?depositId=${encodeURIComponent(depositId)}` : '';
      const data = await apiFetch<PrintDocument>(`/admissions/${admissionId}/print/${path}${query}`);
      setDoc(data ?? null);
    } catch (e) {
      setDoc(null);
      setError(e instanceof Error ? e.message : 'Failed to load the print document');
    } finally {
      setLoading(false);
    }
  }, [admissionId, apiFetch, depositId, documentType, open]);

  useEffect(() => {
    if (open) void load();
  }, [load, open]);

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={doc?.title ?? 'Print document'}
      description={doc ? `${doc.patientName ?? 'Patient'}${doc.mrn ? ` · ${doc.mrn}` : ''}` : 'Loading print preview'}
      footer={
        <>
          <Button variant="outline" onClick={onClose}>
            Close
          </Button>
          <Button disabled={!doc || loading} onClick={() => window.print()}>
            Print
          </Button>
        </>
      }
    >
      <Stack gap={12}>
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {loading ? <StatusIndicator tone="information" label="Loading print document..." /> : null}
        {doc ? (
          <div id="ward-print-document" style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 16 }}>
            <div style={{ textAlign: 'center', marginBottom: 12 }}>
              <div style={{ fontWeight: 700, fontSize: 16 }}>{doc.hospitalName ?? 'Hospital'}</div>
              <div style={{ fontSize: 15, marginTop: 4 }}>{doc.title}</div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                {doc.patientName ?? '-'} {doc.mrn ? `· ${doc.mrn}` : ''} · Admission {doc.admissionId.slice(0, 8)}
              </div>
            </div>
            {doc.sections.map((section) => (
              <div key={section.heading} style={{ marginBottom: 12 }}>
                <div style={{ fontWeight: 600, fontSize: 13, marginBottom: 4 }}>{section.heading}</div>
                <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 12 }}>
                  <tbody>
                    {section.lines.map((line) => (
                      <tr key={`${section.heading}-${line.label}`}>
                        <td style={{ width: '35%', padding: '3px 6px', verticalAlign: 'top', color: 'var(--sq-fg-muted)' }}>{line.label}</td>
                        <td style={{ padding: '3px 6px', verticalAlign: 'top', whiteSpace: 'pre-wrap' }}>{line.value}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ))}
          </div>
        ) : null}
      </Stack>
    </Modal>
  );
}
