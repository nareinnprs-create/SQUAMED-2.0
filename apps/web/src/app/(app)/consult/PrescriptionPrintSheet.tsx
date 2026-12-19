'use client';

import { Button, ContentPanel } from '@squamed/ui';

export interface PrescriptionPrintHospital {
  name: string;
  legalName: string | null;
  addressLine1: string | null;
  addressLine2: string | null;
  city: string | null;
  region: string | null;
  postalCode: string | null;
  phone: string | null;
  email: string | null;
  licenseNumber: string | null;
}

export interface PrescriptionPrintPatient {
  patientId: string;
  mrn: string;
  name: string;
  ageYears: number | null;
  dateOfBirth: string | null;
  dobEstimated: boolean;
  gender: string | null;
  phone: string | null;
}

export interface PrescriptionPrintDoctor {
  doctorId: string | null;
  name: string | null;
  registrationNumber: string | null;
  qualification: string | null;
}

export interface PrescriptionPrintItem {
  id: string | null;
  drugName: string;
  genericName: string | null;
  brandName: string | null;
  strength: string | null;
  form: string | null;
  dose: string | null;
  frequency: string | null;
  frequencyCode: string | null;
  route: string | null;
  duration: string | null;
  quantity: number | null;
  instructions: string | null;
  isPrn: boolean;
  scheduleClass: string | null;
  scheduleNotation: string | null;
  highAlert: boolean;
  chemo: boolean;
  secondCheckerName: string | null;
}

export interface PrescriptionPrint {
  encounterId: string;
  hospital: PrescriptionPrintHospital;
  patient: PrescriptionPrintPatient;
  doctor: PrescriptionPrintDoctor;
  encounterDate: string | null;
  diagnosisSummary: string | null;
  items: PrescriptionPrintItem[];
  scheduleHNotation: string | null;
  followUpDate: string | null;
  followUpAdvice: string | null;
  signatureLabel: string;
  printedAt: string;
}

function formatDate(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString('en-IN');
}

export function PrescriptionPrintSheet({ printData, onClose }: { printData: PrescriptionPrint; onClose: () => void }) {
  const { hospital, patient, doctor, items } = printData;
  return (
    <div id="rx-print-sheet" style={{ marginBottom: 16 }}>
      <style>{`
        @media print {
          body * { visibility: hidden !important; }
          #rx-print-sheet, #rx-print-sheet * { visibility: visible !important; }
          #rx-print-sheet { position: absolute; inset: 0; margin: 0; padding: 16px; background: #fff; color: #000; }
          #rx-print-sheet .rx-no-print { display: none !important; }
        }
      `}</style>
      <ContentPanel>
        <div className="rx-no-print" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, marginBottom: 12 }}>
          <strong>Prescription print preview</strong>
          <div style={{ display: 'flex', gap: 8 }}>
            <Button size="sm" onClick={() => window.print()}>
              Print prescription
            </Button>
            <Button size="sm" variant="outline" onClick={onClose}>
              Close
            </Button>
          </div>
        </div>
        <div style={{ fontSize: 13, lineHeight: 1.5, color: '#000', background: '#fff' }}>
          <div style={{ textAlign: 'center', borderBottom: '2px solid #000', paddingBottom: 8 }}>
            <div style={{ fontSize: 18, fontWeight: 700 }}>{hospital.name}</div>
            {hospital.legalName ? <div>{hospital.legalName}</div> : null}
            <div>
              {[hospital.addressLine1, hospital.addressLine2, hospital.city, hospital.region, hospital.postalCode].filter(Boolean).join(', ')}
            </div>
            <div>
              {[hospital.phone ? `Phone: ${hospital.phone}` : null, hospital.email ? `Email: ${hospital.email}` : null, hospital.licenseNumber ? `License: ${hospital.licenseNumber}` : null]
                .filter(Boolean)
                .join(' | ')}
            </div>
          </div>

          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, marginTop: 8 }}>
            <div>
              <div>
                <strong>Patient:</strong> {patient.name}
              </div>
              <div>
                <strong>MRN:</strong> {patient.mrn} | <strong>Age/Sex:</strong> {patient.ageYears ?? '-'} / {patient.gender ?? '-'}
                {patient.dobEstimated ? ' (age estimated)' : ''}
              </div>
              {patient.dateOfBirth ? (
                <div>
                  <strong>DOB:</strong> {formatDate(patient.dateOfBirth)}
                </div>
              ) : null}
            </div>
            <div style={{ textAlign: 'right' }}>
              <div>
                <strong>Date:</strong> {formatDate(printData.encounterDate ?? printData.printedAt)}
              </div>
              <div>
                <strong>Dr:</strong> {doctor.name ?? '-'}
              </div>
              <div>
                <strong>Reg. No:</strong> {doctor.registrationNumber ?? '-'}
              </div>
              <div>
                <strong>Qualification:</strong> {doctor.qualification ?? '-'}
              </div>
            </div>
          </div>

          {printData.diagnosisSummary ? (
            <div style={{ marginTop: 8 }}>
              <strong>Diagnosis:</strong> {printData.diagnosisSummary}
            </div>
          ) : null}

          <table style={{ width: '100%', borderCollapse: 'collapse', marginTop: 10 }}>
            <thead>
              <tr>
                <th style={{ borderBottom: '1px solid #000', textAlign: 'left', padding: 4 }}>#</th>
                <th style={{ borderBottom: '1px solid #000', textAlign: 'left', padding: 4 }}>Drug (generic / brand)</th>
                <th style={{ borderBottom: '1px solid #000', textAlign: 'left', padding: 4 }}>Dose</th>
                <th style={{ borderBottom: '1px solid #000', textAlign: 'left', padding: 4 }}>Frequency</th>
                <th style={{ borderBottom: '1px solid #000', textAlign: 'left', padding: 4 }}>Route</th>
                <th style={{ borderBottom: '1px solid #000', textAlign: 'left', padding: 4 }}>Duration</th>
                <th style={{ borderBottom: '1px solid #000', textAlign: 'left', padding: 4 }}>Qty</th>
              </tr>
            </thead>
            <tbody>
              {items.map((item, index) => (
                <tr key={item.id ?? `${item.drugName}-${index}`}>
                  <td style={{ padding: 4, verticalAlign: 'top' }}>{index + 1}</td>
                  <td style={{ padding: 4, verticalAlign: 'top' }}>
                    <strong>{item.genericName ?? item.drugName}</strong>
                    {item.brandName ? ` (${item.brandName})` : ''} {item.strength ?? ''} {item.form ?? ''}
                    {item.scheduleClass && item.scheduleClass !== 'OTC' ? (
                      <span style={{ marginLeft: 4, fontWeight: 700 }}>[Sch {item.scheduleClass}]</span>
                    ) : null}
                    {item.highAlert || item.chemo ? <span style={{ marginLeft: 4, fontWeight: 700 }}>[HIGH ALERT{item.chemo ? '/CHEMO' : ''}]</span> : null}
                    {item.instructions ? <div style={{ fontSize: 11 }}>{item.instructions}</div> : null}
                    {item.secondCheckerName ? <div style={{ fontSize: 11 }}>Double-checked by: {item.secondCheckerName}</div> : null}
                  </td>
                  <td style={{ padding: 4, verticalAlign: 'top' }}>{item.dose ?? '-'}</td>
                  <td style={{ padding: 4, verticalAlign: 'top' }}>
                    {item.frequencyCode ? `${item.frequencyCode} ` : ''}
                    {item.frequency ?? ''}
                    {item.isPrn ? ' (PRN)' : ''}
                  </td>
                  <td style={{ padding: 4, verticalAlign: 'top' }}>{item.route ?? '-'}</td>
                  <td style={{ padding: 4, verticalAlign: 'top' }}>{item.duration ?? '-'}</td>
                  <td style={{ padding: 4, verticalAlign: 'top' }}>{item.quantity ?? '-'}</td>
                </tr>
              ))}
            </tbody>
          </table>

          {printData.scheduleHNotation ? (
            <div style={{ marginTop: 8, fontSize: 11, fontWeight: 600, whiteSpace: 'pre-line' }}>{printData.scheduleHNotation}</div>
          ) : null}

          <div style={{ marginTop: 10 }}>
            <strong>Follow-up:</strong> {printData.followUpDate ? formatDate(printData.followUpDate) : '-'}
            {printData.followUpAdvice ? ` - ${printData.followUpAdvice}` : ''}
          </div>

          <div style={{ marginTop: 28, display: 'flex', justifyContent: 'flex-end' }}>
            <div style={{ textAlign: 'center', minWidth: 220 }}>
              <div style={{ borderTop: '1px solid #000', paddingTop: 4 }}>
                {doctor.name ?? 'Registered Medical Practitioner'}
              </div>
              <div style={{ fontSize: 11 }}>
                {[doctor.qualification, doctor.registrationNumber ? `Reg. No. ${doctor.registrationNumber}` : null].filter(Boolean).join(', ')}
              </div>
              <div style={{ fontSize: 11 }}>{printData.signatureLabel}</div>
            </div>
          </div>
        </div>
      </ContentPanel>
    </div>
  );
}
