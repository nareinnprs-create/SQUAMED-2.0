'use client';

import { useEffect, useState } from 'react';
import QRCode from 'qrcode';
import { Button, Modal, StatusIndicator } from '@squamed/ui';
import { formatIndianDate, formatIndianDateTime } from '@/lib/format-inr';
import { formatCardIdentifier, formatGender } from './patient-display';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface PatientCardView {
  patientId: string;
  mrn: string;
  name: string;
  firstName: string;
  lastName: string;
  dateOfBirth?: string | null;
  ageYears?: number | null;
  gender?: string | null;
  bloodGroup?: string | null;
  phone?: string | null;
  address?: string | null;
  city?: string | null;
  fatherName?: string | null;
  spouseName?: string | null;
  identifiers?: string[];
  hospital?: {
    name: string;
    code?: string | null;
    addressLine1?: string | null;
    addressLine2?: string | null;
    city?: string | null;
    phone?: string | null;
    email?: string | null;
    licenseNumber?: string | null;
  } | null;
  barcodeValue: string;
  qrPayload: string;
  issuedAt: string;
}

const CARD_PRINT_CSS = `
@media print {
  body * { visibility: hidden; }
  #patient-card-print, #patient-card-print * { visibility: visible; }
  .print-document-modal { position: static !important; padding: 0 !important; display: block !important; }
  .print-document-modal > div[aria-hidden="true"] { display: none !important; }
  .print-document-modal [role="dialog"] {
    position: static !important;
    width: 100% !important;
    max-width: none !important;
    max-height: none !important;
    overflow: visible !important;
    border: none !important;
    box-shadow: none !important;
    background: #fff !important;
  }
  .print-document-modal [role="dialog"] > div { overflow: visible !important; padding: 0 !important; }
  .print-document-modal [role="dialog"] > header,
  .print-document-modal [role="dialog"] > footer,
  .print-document-modal [role="dialog"] > p { display: none !important; }
  #patient-card-print {
    position: static !important;
    width: 90mm;
    padding: 5mm;
    color: #000;
    background: #fff;
    font-family: Arial, Helvetica, sans-serif;
  }
}
`;

function Barcode({ value, height = 40 }: { value: string; height?: number }) {
  const safe = value || 'SQUAMED';
  let x = 0;
  const bars: Array<{ x: number; w: number }> = [];
  for (let i = 0; i < safe.length; i += 1) {
    const code = safe.charCodeAt(i);
    for (let bit = 0; bit < 6; bit += 1) {
      const w = (code >> bit) & 1 ? 3 : 1;
      bars.push({ x, w });
      x += w + 1;
    }
  }
  return (
    <svg viewBox={`0 0 ${x} ${height}`} width="100%" height={height} preserveAspectRatio="none" role="img" aria-label={`Barcode ${safe}`}>
      {bars.map((bar, idx) => (
        <rect key={`${bar.x}-${idx}`} x={bar.x} y={0} width={bar.w} height={height} fill="#000" />
      ))}
    </svg>
  );
}

export function PatientCardModal({
  apiFetch,
  patientId,
  onClose,
}: {
  apiFetch: ApiFetch;
  patientId: string | null;
  onClose: () => void;
}) {
  const [card, setCard] = useState<PatientCardView | null>(null);
  const [qrUrl, setQrUrl] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!patientId) {
      setCard(null);
      setError(null);
      return;
    }
    let cancelled = false;
    setLoading(true);
    setError(null);
    apiFetch<PatientCardView>(`/patients/${patientId}/card`)
      .then((data) => {
        if (!cancelled) setCard(data);
      })
      .catch((e) => {
        if (!cancelled) {
          setCard(null);
          setError(e instanceof Error ? e.message : 'Failed to load patient card');
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, patientId]);

  useEffect(() => {
    if (!card?.qrPayload) {
      setQrUrl(null);
      return;
    }
    let cancelled = false;
    QRCode.toDataURL(card.qrPayload, { width: 180, margin: 1 })
      .then((url) => {
        if (!cancelled) setQrUrl(url);
      })
      .catch(() => {
        if (!cancelled) setQrUrl(null);
      });
    return () => {
      cancelled = true;
    };
  }, [card?.qrPayload]);

  if (!patientId) return null;

  return (
    <Modal
      open
      onClose={onClose}
      className="print-document-modal"
      title="Patient card"
      description="Hospital patient identity card with barcode and QR code."
      footer={
        <>
          <Button variant="outline" onClick={onClose}>
            Close
          </Button>
          <Button disabled={!card} onClick={() => window.print()}>
            Print card
          </Button>
        </>
      }
    >
      <style>{CARD_PRINT_CSS}</style>
      {loading ? <StatusIndicator tone="neutral" label="Loading patient card..." /> : null}
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {card ? (
        <div id="patient-card-print" style={{ background: '#fff', color: '#000', padding: 16, border: '1px solid #111', borderRadius: 8, maxWidth: 420 }}>
          <div style={{ borderBottom: '2px solid #111', paddingBottom: 6 }}>
            <div style={{ fontSize: 17, fontWeight: 800 }}>{card.hospital?.name ?? 'Hospital'}</div>
            <div style={{ fontSize: 11 }}>
              {[card.hospital?.addressLine1, card.hospital?.addressLine2, card.hospital?.city].filter(Boolean).join(', ')}
            </div>
            <div style={{ fontSize: 11 }}>
              {[card.hospital?.phone ? `Ph: ${card.hospital.phone}` : null, card.hospital?.licenseNumber ? `Reg. No: ${card.hospital.licenseNumber}` : null]
                .filter(Boolean)
                .join(' · ')}
            </div>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, marginTop: 10 }}>
            <div style={{ fontSize: 12 }}>
              <div style={{ fontSize: 11, textTransform: 'uppercase', color: '#444' }}>Patient card</div>
              <div style={{ fontSize: 18, fontWeight: 800, margin: '4px 0' }}>{card.name}</div>
              <div><strong>MRN:</strong> {card.mrn}</div>
              <div><strong>Age / Sex:</strong> {[card.ageYears != null ? `${card.ageYears} yrs` : null, formatGender(card.gender)].filter(Boolean).join(' / ') || '-'}</div>
              <div><strong>DOB:</strong> {card.dateOfBirth ? formatIndianDate(card.dateOfBirth) : '-'}</div>
              <div><strong>Blood group:</strong> {card.bloodGroup ?? '-'}</div>
              <div><strong>Phone:</strong> {card.phone ?? '-'}</div>
              <div><strong>Address:</strong> {card.address ?? '-'}</div>
              <div><strong>ABHA / ID:</strong> {(card.identifiers ?? []).map(formatCardIdentifier).join(', ') || '-'}</div>
            </div>
            <div style={{ textAlign: 'center', flexShrink: 0 }}>
              {qrUrl ? (
                // eslint-disable-next-line @next/next/no-img-element
                <img src={qrUrl} alt={`QR code ${card.mrn}`} width={96} height={96} />
              ) : null}
            </div>
          </div>
          <div style={{ marginTop: 10 }}>
            <Barcode value={card.barcodeValue} />
            <div style={{ fontSize: 10, textAlign: 'center' }}>{card.barcodeValue}</div>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 10, marginTop: 8, borderTop: '1px solid #333', paddingTop: 4 }}>
            <span>Issued: {formatIndianDateTime(card.issuedAt)}</span>
            <span>Authorised signature</span>
          </div>
        </div>
      ) : null}
    </Modal>
  );
}
