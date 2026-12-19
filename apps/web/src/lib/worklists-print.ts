import { formatInr } from './format-inr';
import type { WorklistItem } from './worklists';

export interface ThermalReceiptLine {
  label: string;
  value: string;
  bold?: boolean;
}

export interface ThermalReceipt {
  title: string;
  subtitle?: string | null;
  meta?: string[];
  lines: ThermalReceiptLine[];
  footer?: string | null;
  widthMm?: 58 | 80;
}

function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

const BASE_STYLE =
  'html,body{margin:0;padding:0;background:#fff;color:#000;}' +
  'body{font-family:"Courier New",Courier,monospace;font-size:11px;line-height:1.35;}' +
  '.receipt{box-sizing:border-box;padding:6px 8px 10px;}' +
  '.center{text-align:center;}' +
  '.title{font-size:14px;font-weight:700;letter-spacing:.04em;}' +
  '.subtitle{font-size:11px;margin-top:2px;}' +
  '.meta{font-size:10px;margin-top:4px;}' +
  '.rule{border-top:1px dashed #000;margin:6px 0;}' +
  '.line{display:flex;justify-content:space-between;gap:8px;}' +
  '.line span:last-child{text-align:right;white-space:nowrap;}' +
  '.line.bold{font-weight:700;}' +
  '.footer{font-size:10px;margin-top:6px;text-align:center;}' +
  '.sheet{font-family:Arial,Helvetica,sans-serif;padding:12px;}' +
  '.sheet table{width:100%;border-collapse:collapse;font-size:11px;}' +
  '.sheet th,.sheet td{border:1px solid #444;padding:4px 6px;text-align:left;vertical-align:top;}' +
  '.sheet th{background:#eee;}';

/** Standalone HTML for a 58/80 mm thermal receipt (Indian counter printers). */
export function buildThermalReceiptHtml(receipt: ThermalReceipt): string {
  const width = receipt.widthMm ?? 80;
  const meta = (receipt.meta ?? []).map((line) => `<div>${escapeHtml(line)}</div>`).join('');
  const lines = receipt.lines
    .map(
      (line) =>
        `<div class="line${line.bold ? ' bold' : ''}"><span>${escapeHtml(line.label)}</span><span>${escapeHtml(
          line.value,
        )}</span></div>`,
    )
    .join('');
  return (
    `<!doctype html><html><head><meta charset="utf-8"><title>${escapeHtml(receipt.title)}</title>` +
    `<style>@page{size:${width}mm auto;margin:0;}${BASE_STYLE}.receipt{width:${width}mm;}</style></head>` +
    `<body><div class="receipt"><div class="center"><div class="title">${escapeHtml(receipt.title)}</div>` +
    (receipt.subtitle ? `<div class="subtitle">${escapeHtml(receipt.subtitle)}</div>` : '') +
    (meta ? `<div class="meta">${meta}</div>` : '') +
    `</div><div class="rule"></div>${lines}` +
    (receipt.footer ? `<div class="rule"></div><div class="footer">${escapeHtml(receipt.footer)}</div>` : '') +
    `</div></body></html>`
  );
}

/** Standalone HTML for printing the current worklist as a compact handover sheet. */
export function buildWorklistPrintHtml(title: string, items: readonly WorklistItem[]): string {
  const rows = items
    .map((item) => {
      const amount =
        item.amountDueInr != null
          ? formatInr(item.amountDueInr)
          : item.amountInr != null
            ? formatInr(item.amountInr)
            : '';
      return (
        `<tr><td>${escapeHtml(item.patientName ?? item.title)}</td>` +
        `<td>${escapeHtml([item.mrn, item.reference, item.token].filter(Boolean).join(' | '))}</td>` +
        `<td>${escapeHtml([item.subtitle, item.detail].filter(Boolean).join(' | '))}</td>` +
        `<td>${escapeHtml(item.status ?? '')}</td>` +
        `<td>${escapeHtml(amount)}</td></tr>`
      );
    })
    .join('');
  return (
    `<!doctype html><html><head><meta charset="utf-8"><title>${escapeHtml(title)}</title>` +
    `<style>${BASE_STYLE}</style></head><body><div class="sheet">` +
    `<h2 style="margin:0 0 4px;font-size:16px;">${escapeHtml(title)}</h2>` +
    `<div style="font-size:11px;margin-bottom:8px;">Printed ${escapeHtml(new Date().toLocaleString('en-IN'))}</div>` +
    `<table><thead><tr><th>Patient</th><th>Reference</th><th>Details</th><th>Status</th><th>Amount</th></tr></thead>` +
    `<tbody>${rows || '<tr><td colspan="5">No rows.</td></tr>'}</tbody></table></div></body></html>`
  );
}

/** Prints a self-contained document through a hidden iframe, leaving the app screen untouched. */
export function printHtmlDocument(html: string): boolean {
  if (typeof document === 'undefined') return false;
  const frame = document.createElement('iframe');
  frame.setAttribute('aria-hidden', 'true');
  frame.style.position = 'fixed';
  frame.style.right = '0';
  frame.style.bottom = '0';
  frame.style.width = '0';
  frame.style.height = '0';
  frame.style.border = '0';
  document.body.appendChild(frame);
  const frameWindow = frame.contentWindow;
  const frameDocument = frame.contentDocument ?? frameWindow?.document;
  if (!frameWindow || !frameDocument) {
    frame.remove();
    return false;
  }
  frameDocument.open();
  frameDocument.write(html);
  frameDocument.close();
  const cleanup = () => {
    setTimeout(() => frame.remove(), 1000);
  };
  try {
    frameWindow.focus();
    frameWindow.print();
    cleanup();
    return true;
  } catch {
    frame.remove();
    return false;
  }
}

export function printThermalReceipt(receipt: ThermalReceipt): boolean {
  return printHtmlDocument(buildThermalReceiptHtml(receipt));
}

export function printWorklistSheet(title: string, items: readonly WorklistItem[]): boolean {
  return printHtmlDocument(buildWorklistPrintHtml(title, items));
}

/** Receipt payload for a recorded invoice payment. */
export function buildPaymentReceipt(input: {
  invoiceNumber: string;
  patientName?: string | null;
  mrn?: string | null;
  amountInr: number | string;
  method: string;
  reference?: string | null;
  receivedAt?: string | null;
  hospitalName?: string | null;
}): ThermalReceipt {
  return {
    title: input.hospitalName || 'SQUAMED HOSPITAL',
    subtitle: 'Payment receipt',
    meta: [input.receivedAt ? new Date(input.receivedAt).toLocaleString('en-IN') : new Date().toLocaleString('en-IN')],
    lines: [
      { label: 'Invoice', value: input.invoiceNumber },
      ...(input.patientName ? [{ label: 'Patient', value: input.patientName }] : []),
      ...(input.mrn ? [{ label: 'MRN', value: input.mrn }] : []),
      { label: 'Method', value: input.method.toUpperCase() },
      ...(input.reference ? [{ label: 'Reference', value: input.reference }] : []),
      { label: 'Amount paid', value: formatInr(input.amountInr), bold: true },
    ],
    footer: 'Thank you. Retain this receipt for your records.',
    widthMm: 80,
  };
}
