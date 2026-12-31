'use client';

import { statusLabel } from '@/lib/labels';

import { useEffect, useState, type ReactNode } from 'react';
import QRCode from 'qrcode';
import { Button, Modal } from '@squamed/ui';
import { formatIndianDate, formatIndianDateTime, formatInr } from '@/lib/format-inr';

export interface PrintableHospitalView {
  id?: string | null;
  name: string;
  code?: string | null;
  legalName?: string | null;
  addressLine1?: string | null;
  addressLine2?: string | null;
  city?: string | null;
  region?: string | null;
  country?: string | null;
  postalCode?: string | null;
  phone?: string | null;
  email?: string | null;
  licenseNumber?: string | null;
}

export interface PrintablePatientView {
  id?: string | null;
  mrn?: string | null;
  name: string;
  firstName?: string | null;
  lastName?: string | null;
  dateOfBirth?: string | null;
  ageYears?: number | null;
  gender?: string | null;
  phone?: string | null;
  address?: string | null;
  city?: string | null;
  qid?: string | null;
  bloodGroup?: string | null;
  fatherName?: string | null;
  spouseName?: string | null;
  identifiers?: string[];
}

export interface PrintableDoctorView {
  id?: string | null;
  name: string;
  registrationNumber?: string | null;
  qualification?: string | null;
  departmentName?: string | null;
}

export interface PrintableVisitView {
  id?: string | null;
  visitNumber: string;
  visitType: string;
  caseType: string;
  status: string;
  priority: string;
  reason?: string | null;
  registeredAt?: string | null;
  createdAt?: string | null;
  feeWaived?: boolean;
  consultationFeeInr?: number | string;
  casePaperFeeInr?: number | string;
  totalFeeInr?: number | string;
}

export interface PrintableQueueView {
  tokenNumber: string;
  queueType: string;
  queueDate?: string | null;
  status?: string | null;
  qrPayload?: string | null;
}

export interface PrintableReceiptView {
  receiptNumber: string;
  amountInr: number | string;
  mode: string;
  status: string;
  issuedAt?: string | null;
}

export interface PrintableCasePaperView {
  chiefComplaint?: string | null;
  history?: string | null;
  examination?: string | null;
  diagnosis?: string | null;
  advice?: string | null;
  investigations?: string | null;
  followUpDate?: string | null;
  followUpInstructions?: string | null;
}

export interface PrintableDiagnosisView {
  code: string;
  system: string;
  name: string;
  type: string;
  notes?: string | null;
}

export interface PrintablePrescriptionView {
  drugName: string;
  strength?: string | null;
  form?: string | null;
  dose?: string | null;
  frequency?: string | null;
  frequencyCode?: string | null;
  route?: string | null;
  duration?: string | null;
  instructions?: string | null;
  quantity?: number | null;
  isPrn?: boolean;
  status?: string;
}

export interface PrintableInvestigationView {
  orderType: string;
  orderCode?: string | null;
  orderName: string;
  status: string;
  priority: string;
  instructions?: string | null;
  orderedAt?: string | null;
}

export interface ExternalReferralDocView {
  referralNumber: string;
  referralDate: string;
  referringDoctorName: string;
  referringDoctorRegistration?: string | null;
  referringHospital?: string | null;
  referringPhone?: string | null;
  referringEmail?: string | null;
  referredToDepartmentName?: string | null;
  referredToDoctorName?: string | null;
  referredToFacility?: string | null;
  diagnosis?: string | null;
  reason?: string | null;
  referralLetter?: string | null;
  status: string;
  trackingNotes?: string | null;
}

export interface PrintableDocumentView {
  documentType: string;
  title: string;
  hospital?: PrintableHospitalView | null;
  patient: PrintablePatientView;
  doctor?: PrintableDoctorView | null;
  visit?: PrintableVisitView | null;
  queue?: PrintableQueueView | null;
  receipt?: PrintableReceiptView | null;
  casePaper?: PrintableCasePaperView | null;
  diagnoses?: PrintableDiagnosisView[];
  prescriptions?: PrintablePrescriptionView[];
  investigations?: PrintableInvestigationView[];
  advice?: string | null;
  followUpDate?: string | null;
  followUpInstructions?: string | null;
  referral?: ExternalReferralDocView | null;
  barcodeValue: string;
  qrPayload: string;
  printedAt: string;
}

export const PRINT_DOCUMENT_CSS = `
@media print {
  body * { visibility: hidden; }
  #print-document-root, #print-document-root * { visibility: visible; }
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
  #print-document-root {
    position: static !important;
    width: 100%;
    padding: 10mm 12mm;
    color: #000;
    background: #fff;
    font-family: Arial, Helvetica, sans-serif;
  }
  #print-document-root table { width: 100%; border-collapse: collapse; }
  #print-document-root th, #print-document-root td { border: 1px solid #333; padding: 4px 6px; text-align: left; }
}
`;

function Barcode({ value, height = 44 }: { value: string; height?: number }) {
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
    <svg
      viewBox={`0 0 ${x} ${height}`}
      width="100%"
      height={height}
      preserveAspectRatio="none"
      role="img"
      aria-label={`Barcode ${safe}`}
    >
      {bars.map((bar, idx) => (
        <rect key={`${bar.x}-${idx}`} x={bar.x} y={0} width={bar.w} height={height} fill="#000" />
      ))}
    </svg>
  );
}

function Field({ label, value }: { label: string; value?: string | number | null }) {
  if (value === null || value === undefined || value === '') return null;
  return (
    <div style={{ fontSize: 12, marginBottom: 4 }}>
      <span style={{ color: '#444', fontWeight: 600 }}>{label}: </span>
      <span>{value}</span>
    </div>
  );
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div style={{ marginTop: 12 }}>
      <div style={{ fontSize: 12, fontWeight: 700, textTransform: 'uppercase', borderBottom: '1px solid #333', paddingBottom: 2, marginBottom: 6 }}>
        {title}
      </div>
      <div style={{ fontSize: 12, whiteSpace: 'pre-wrap' }}>{children}</div>
    </div>
  );
}

export function PrintableDocumentModal({
  doc,
  onClose,
}: {
  doc: PrintableDocumentView | null;
  onClose: () => void;
}) {
  const [qrUrl, setQrUrl] = useState<string | null>(null);

  useEffect(() => {
    if (!doc?.qrPayload) {
      setQrUrl(null);
      return;
    }
    let cancelled = false;
    QRCode.toDataURL(doc.qrPayload, { width: 180, margin: 1 })
      .then((url) => {
        if (!cancelled) setQrUrl(url);
      })
      .catch(() => {
        if (!cancelled) setQrUrl(null);
      });
    return () => {
      cancelled = true;
    };
  }, [doc?.qrPayload]);

  if (!doc) return null;
  const hospital = doc.hospital;
  const patient = doc.patient;
  const doctor = doc.doctor;
  const visit = doc.visit;
  const queue = doc.queue;
  const receipt = doc.receipt;
  const paper = doc.casePaper;
  const referral = doc.referral;
  const showClinical =
    doc.documentType === 'case-paper' ||
    doc.documentType === 'case-sheet' ||
    doc.documentType === 'prescription-slip' ||
    doc.documentType === 'investigation-slip';
  const showQueue = doc.documentType === 'opd-slip' || doc.documentType === 'registration-slip';
  const showReceipt = doc.documentType === 'consultation-receipt';
  const showReferral = doc.documentType === 'referral-letter';
  const showVisit = Boolean(visit) && !showReferral;

  return (
    <Modal
      open
      onClose={onClose}
      className="print-document-modal"
      title={doc.title}
      description="Print-ready Indian hospital document."
      footer={
        <>
          <Button variant="outline" onClick={onClose}>
            Close
          </Button>
          <Button onClick={() => window.print()}>Print</Button>
        </>
      }
    >
      <style>{PRINT_DOCUMENT_CSS}</style>
      <div id="print-document-root" style={{ background: '#fff', color: '#000', padding: 16 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 16, borderBottom: '2px solid #111', paddingBottom: 8 }}>
          <div>
            <div style={{ fontSize: 20, fontWeight: 800 }}>{hospital?.name ?? 'Hospital'}</div>
            {hospital?.legalName ? <div style={{ fontSize: 12 }}>{hospital.legalName}</div> : null}
            <div style={{ fontSize: 11 }}>
              {[hospital?.addressLine1, hospital?.addressLine2, hospital?.city, hospital?.region, hospital?.postalCode]
                .filter(Boolean)
                .join(', ')}
            </div>
            <div style={{ fontSize: 11 }}>
              {[hospital?.phone ? `Ph: ${hospital.phone}` : null, hospital?.email, hospital?.licenseNumber ? `Reg. No: ${hospital.licenseNumber}` : null]
                .filter(Boolean)
                .join(' · ')}
            </div>
          </div>
          <div style={{ textAlign: 'right' }}>
            <div style={{ fontSize: 14, fontWeight: 700 }}>{doc.title}</div>
            <div style={{ fontSize: 11 }}>Printed: {formatIndianDateTime(doc.printedAt)}</div>
          </div>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12, marginTop: 10 }}>
          <div>
            <div style={{ fontSize: 12, fontWeight: 700, marginBottom: 4 }}>Patient</div>
            <Field label="Name" value={patient.name} />
            <Field label="MRN" value={patient.mrn} />
            <Field label="Age / Sex" value={[patient.ageYears != null ? `${patient.ageYears} yrs` : null, patient.gender].filter(Boolean).join(' / ')} />
            <Field label="Date of birth" value={patient.dateOfBirth ? formatIndianDate(patient.dateOfBirth) : null} />
            <Field label="Phone" value={patient.phone} />
            <Field label="Address" value={patient.address} />
            <Field label="ABHA / ID" value={(patient.identifiers ?? []).join(', ')} />
          </div>
          <div>
            {showVisit && visit ? (
              <>
                <div style={{ fontSize: 12, fontWeight: 700, marginBottom: 4 }}>Visit</div>
                <Field label="Visit no." value={visit.visitNumber} />
                <Field label="Visit type" value={visit.visitType} />
                <Field label="Case" value={visit.caseType?.replace('_', ' ')} />
                <Field label="Registered" value={visit.registeredAt ? formatIndianDateTime(visit.registeredAt) : visit.createdAt ? formatIndianDateTime(visit.createdAt) : null} />
                <Field label="Reason" value={visit.reason} />
              </>
            ) : null}
            {showReferral && referral ? (
              <>
                <div style={{ fontSize: 12, fontWeight: 700, marginBottom: 4 }}>Referral</div>
                <Field label="Referral no." value={referral.referralNumber} />
                <Field label="Referral date" value={formatIndianDate(referral.referralDate)} />
                <Field label="Status" value={statusLabel(referral.status)} />
              </>
            ) : null}
            {doctor ? (
              <>
                <div style={{ fontSize: 12, fontWeight: 700, margin: '8px 0 4px' }}>Doctor</div>
                <Field label="Name" value={doctor.name} />
                <Field label="Registration" value={doctor.registrationNumber} />
                <Field label="Qualification" value={doctor.qualification} />
                <Field label="Department" value={doctor.departmentName} />
              </>
            ) : null}
          </div>
        </div>

        {showQueue && queue ? (
          <div style={{ marginTop: 12, border: '1px solid #333', padding: 8, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div>
              <div style={{ fontSize: 11, textTransform: 'uppercase' }}>Queue token</div>
              <div style={{ fontSize: 30, fontWeight: 800 }}>{queue.tokenNumber}</div>
              <div style={{ fontSize: 12 }}>{queue.queueType} · {queue.queueDate ?? ''} · {queue.status ?? ''}</div>
            </div>
            <div style={{ textAlign: 'right' }}>
              <div style={{ fontSize: 12 }}>OPD slip / registration slip</div>
              <Field label="Fee" value={visit ? (visit.feeWaived ? 'Waived (follow-up)' : formatInr(visit.totalFeeInr)) : null} />
            </div>
          </div>
        ) : null}

        {showReceipt && receipt ? (
          <Section title="Consultation receipt">
            <div>Receipt number: <strong>{receipt.receiptNumber}</strong></div>
            <div>Amount: <strong>{formatInr(receipt.amountInr)}</strong> ({receipt.mode})</div>
            <div>Status: {statusLabel(receipt.status)}</div>
            <div>Issued at: {receipt.issuedAt ? formatIndianDateTime(receipt.issuedAt) : '-'}</div>
            {visit ? (
              <div style={{ marginTop: 6 }}>
                Consultation: {formatInr(visit.consultationFeeInr)} · Case paper: {formatInr(visit.casePaperFeeInr)} · Total: {formatInr(visit.totalFeeInr)}
              </div>
            ) : null}
          </Section>
        ) : null}

        {showClinical ? (
          <>
            {paper?.chiefComplaint ? <Section title="Chief complaint">{paper.chiefComplaint}</Section> : null}
            {paper?.history ? <Section title="History">{paper.history}</Section> : null}
            {paper?.examination ? <Section title="Examination">{paper.examination}</Section> : null}
            {paper?.diagnosis ? <Section title="Diagnosis">{paper.diagnosis}</Section> : null}
            {(doc.diagnoses ?? []).length > 0 ? (
              <Section title="Clinical diagnoses">
                <ul style={{ margin: 0, paddingLeft: 18 }}>
                  {(doc.diagnoses ?? []).map((d, idx) => (
                    <li key={`${d.code}-${idx}`}>{d.code} — {d.name} ({d.system}, {d.type}){d.notes ? ` · ${d.notes}` : ''}</li>
                  ))}
                </ul>
              </Section>
            ) : null}
            {paper?.investigations ? <Section title="Investigations advised">{paper.investigations}</Section> : null}
            {(doc.investigations ?? []).length > 0 ? (
              <Section title="Investigation orders">
                <table>
                  <thead>
                    <tr><th>Type</th><th>Investigation</th><th>Priority</th><th>Status</th></tr>
                  </thead>
                  <tbody>
                    {(doc.investigations ?? []).map((inv, idx) => (
                      <tr key={`${inv.orderName}-${idx}`}>
                        <td>{inv.orderType}</td>
                        <td>{inv.orderName}{inv.orderCode ? ` (${inv.orderCode})` : ''}{inv.instructions ? ` · ${inv.instructions}` : ''}</td>
                        <td>{statusLabel(inv.priority)}</td>
                        <td>{statusLabel(inv.status)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </Section>
            ) : null}
            {(doc.prescriptions ?? []).length > 0 ? (
              <Section title="Prescription">
                <table>
                  <thead>
                    <tr><th>Drug</th><th>Dose / frequency</th><th>Duration</th><th>Instructions</th></tr>
                  </thead>
                  <tbody>
                    {(doc.prescriptions ?? []).map((rx, idx) => (
                      <tr key={`${rx.drugName}-${idx}`}>
                        <td>{rx.drugName}{rx.strength ? ` ${rx.strength}` : ''}{rx.form ? ` (${rx.form})` : ''}</td>
                        <td>{[rx.dose, rx.frequencyCode ?? rx.frequency, rx.route].filter(Boolean).join(' · ')}</td>
                        <td>{rx.duration ?? '-'}</td>
                        <td>{rx.instructions ?? '-'}{rx.isPrn ? ' (PRN)' : ''}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </Section>
            ) : null}
            {paper?.advice || doc.advice ? <Section title="Advice">{paper?.advice ?? doc.advice}</Section> : null}
            {paper?.followUpDate || doc.followUpDate || paper?.followUpInstructions || doc.followUpInstructions ? (
              <Section title="Follow-up">
                {paper?.followUpDate || doc.followUpDate ? <div>Follow-up date: <strong>{formatIndianDate(paper?.followUpDate ?? doc.followUpDate)}</strong></div> : null}
                {paper?.followUpInstructions || doc.followUpInstructions ? <div>{paper?.followUpInstructions ?? doc.followUpInstructions}</div> : null}
              </Section>
            ) : null}
            {!paper &&
            (doc.diagnoses ?? []).length === 0 &&
            (doc.prescriptions ?? []).length === 0 &&
            (doc.investigations ?? []).length === 0 &&
            !doc.advice &&
            !doc.followUpDate &&
            !doc.followUpInstructions ? (
              <div style={{ fontSize: 12, marginTop: 12 }}>No clinical details recorded yet.</div>
            ) : null}
          </>
        ) : null}

        {showReferral && referral ? (
          <>
            <Section title="Referring doctor">
              <div>Name: <strong>{referral.referringDoctorName}</strong></div>
              <Field label="Registration" value={referral.referringDoctorRegistration} />
              <Field label="Hospital / clinic" value={referral.referringHospital} />
              <Field label="Phone" value={referral.referringPhone} />
              <Field label="Email" value={referral.referringEmail} />
            </Section>
            <Section title="Referred to">
              <Field label="Department" value={referral.referredToDepartmentName} />
              <Field label="Doctor" value={referral.referredToDoctorName} />
              <Field label="Facility" value={referral.referredToFacility} />
            </Section>
            {referral.diagnosis ? <Section title="Diagnosis">{referral.diagnosis}</Section> : null}
            {referral.reason ? <Section title="Reason for referral">{referral.reason}</Section> : null}
            {referral.referralLetter ? <Section title="Referral letter">{referral.referralLetter}</Section> : null}
            {referral.trackingNotes ? <Section title="Tracking notes">{referral.trackingNotes}</Section> : null}
          </>
        ) : null}

        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end', gap: 16, marginTop: 20, borderTop: '1px solid #333', paddingTop: 10 }}>
          <div style={{ flex: 1, maxWidth: 260 }}>
            <Barcode value={doc.barcodeValue} />
            <div style={{ fontSize: 10, textAlign: 'center', marginTop: 2 }}>{doc.barcodeValue}</div>
          </div>
          <div style={{ textAlign: 'right' }}>
            {qrUrl ? (
              // eslint-disable-next-line @next/next/no-img-element
              <img src={qrUrl} alt={`QR code ${doc.barcodeValue}`} width={92} height={92} />
            ) : null}
            <div style={{ borderTop: '1px solid #111', marginTop: 24, paddingTop: 4, fontSize: 12, minWidth: 180 }}>
              Signature of doctor
              {doctor?.name ? <div>{doctor.name}</div> : null}
              {doctor?.registrationNumber ? <div style={{ fontSize: 10 }}>Reg. No: {doctor.registrationNumber}</div> : null}
            </div>
          </div>
        </div>
      </div>
    </Modal>
  );
}
