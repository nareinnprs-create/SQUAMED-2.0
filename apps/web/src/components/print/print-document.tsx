'use client';

import { useI18n } from '@squamed/ui';
import { QrCode } from './qr-code';

export interface PrintRow {
  label: string;
  value: string;
}

export interface PrintSection {
  key: string;
  title: string;
  paragraphs?: string[];
  rows?: PrintRow[];
  tableHeaders?: string[];
  tableRows?: string[][];
}

export interface PrintDocumentData {
  documentType: string;
  locale: string;
  title: string;
  hospitalName?: string | null;
  patientName?: string | null;
  mrn?: string | null;
  generatedAt?: string | null;
  labels?: Record<string, string>;
  sections: PrintSection[];
  meta?: Record<string, unknown>;
}

const PRINT_CSS = `
  .print-doc { background: #fff; color: #111; border: 1px solid var(--sq-border); border-radius: 8px; padding: 28px; max-width: 860px; margin: 0 auto; }
  .print-doc h1 { font-size: 22px; margin: 0 0 4px; }
  .print-doc h2 { font-size: 15px; margin: 18px 0 8px; border-bottom: 1px solid #d0d5d2; padding-bottom: 4px; }
  .print-doc table { width: 100%; border-collapse: collapse; font-size: 13px; margin-top: 6px; }
  .print-doc th, .print-doc td { border: 1px solid #cfd5d2; padding: 6px 8px; text-align: left; vertical-align: top; }
  .print-doc th { background: #f2f5f3; font-weight: 600; }
  .print-doc dl { display: grid; grid-template-columns: minmax(120px, 34%) 1fr; gap: 6px 14px; margin: 6px 0 0; font-size: 13px; }
  .print-doc dt { color: #4b555a; }
  .print-doc dd { margin: 0; overflow-wrap: anywhere; }
  .print-doc .print-footer { margin-top: 24px; border-top: 1px solid #d0d5d2; padding-top: 10px; font-size: 11px; color: #4b555a; display: flex; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
  .print-doc .print-qr { display: flex; gap: 16px; align-items: center; flex-wrap: wrap; margin-top: 10px; }
  @media print {
    @page { size: A4; margin: 14mm; }
    body { background: #fff !important; }
    body * { visibility: hidden; }
    .print-doc, .print-doc * { visibility: visible; }
    .print-doc { position: absolute; left: 0; top: 0; width: 100%; max-width: none; border: none; border-radius: 0; padding: 0; }
    .no-print { display: none !important; }
  }
`;

export function PrintButton({ label }: { label?: string }) {
  const { t } = useI18n();
  return (
    <button
      type="button"
      className="no-print"
      onClick={() => window.print()}
      style={{
        padding: '8px 14px',
        borderRadius: 8,
        border: '1px solid var(--sq-border)',
        background: 'var(--sq-primary)',
        color: '#fff',
        fontSize: 13,
        cursor: 'pointer',
        minHeight: 44,
      }}
    >
      {label ?? t('Print')}
    </button>
  );
}

export function PrintDocument({
  doc,
  showPrintButton = true,
}: {
  doc: PrintDocumentData;
  showPrintButton?: boolean;
}) {
  const { t } = useI18n();
  const qrToken = typeof doc.meta?.qrToken === 'string' ? doc.meta.qrToken : null;
  const generated = doc.generatedAt ? new Date(doc.generatedAt).toLocaleString(doc.locale || undefined) : null;
  return (
    <div>
      <style>{PRINT_CSS}</style>
      {showPrintButton ? (
        <div className="no-print" style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginBottom: 12 }}>
          <PrintButton />
        </div>
      ) : null}
      <article className="print-doc" lang={doc.locale} aria-label={doc.title}>
        <header style={{ display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap', borderBottom: '2px solid #111', paddingBottom: 10 }}>
          <div>
            <h1>{doc.title}</h1>
            <div style={{ fontSize: 13, color: '#333' }}>{doc.hospitalName ?? ''}</div>
          </div>
          <div style={{ fontSize: 12, textAlign: 'right' }}>
            {doc.patientName ? <div><strong>{doc.labels?.patient ?? 'Patient'}:</strong> {doc.patientName}</div> : null}
            {doc.mrn ? <div><strong>{doc.labels?.mrn ?? 'MRN'}:</strong> {doc.mrn}</div> : null}
            {generated ? <div>{doc.labels?.generatedOn ?? 'Generated on'}: {generated}</div> : null}
          </div>
        </header>

        {doc.sections.map((section) => (
          <section key={section.key} aria-labelledby={`print-section-${section.key}`}>
            <h2 id={`print-section-${section.key}`}>{section.title}</h2>
            {section.rows && section.rows.length > 0 ? (
              <dl>
                {section.rows.map((row, index) => (
                  <div key={`${section.key}-${index}`} style={{ display: 'contents' }}>
                    <dt>{row.label}</dt>
                    <dd>{row.value}</dd>
                  </div>
                ))}
              </dl>
            ) : null}
            {section.paragraphs?.map((paragraph, index) => (
              <p key={`${section.key}-p-${index}`} style={{ margin: '6px 0', fontSize: 13, lineHeight: 1.5 }}>
                {paragraph}
              </p>
            ))}
            {section.tableHeaders && section.tableHeaders.length > 0 ? (
              <table>
                <thead>
                  <tr>
                    {section.tableHeaders.map((header) => (
                      <th key={header} scope="col">
                        {header}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {(section.tableRows ?? []).map((row, rowIndex) => (
                    <tr key={`${section.key}-r-${rowIndex}`}>
                      {row.map((cell, cellIndex) => (
                        <td key={`${section.key}-c-${cellIndex}`}>{cell}</td>
                      ))}
                    </tr>
                  ))}
                </tbody>
              </table>
            ) : null}
          </section>
        ))}

        {qrToken ? (
          <div className="print-qr">
            <QrCode value={qrToken} alt={`${t('QR code for pass')} ${String(doc.meta?.passNumber ?? '')}`} />
            <div style={{ fontSize: 12 }}>
              <div><strong>{doc.labels?.passNumber ?? 'Pass number'}:</strong> {String(doc.meta?.passNumber ?? '-')}</div>
              <div><strong>{doc.labels?.visitorName ?? 'Visitor name'}:</strong> {String(doc.meta?.visitorName ?? '-')}</div>
              <div><strong>{doc.labels?.status ?? 'Status'}:</strong> {String(doc.meta?.status ?? '-')}</div>
            </div>
          </div>
        ) : null}

        <footer className="print-footer">
          <span>{doc.hospitalName ?? ''}</span>
          <span>{doc.labels?.signature ?? 'Authorised signature'}: ______________________</span>
        </footer>
      </article>
    </div>
  );
}
