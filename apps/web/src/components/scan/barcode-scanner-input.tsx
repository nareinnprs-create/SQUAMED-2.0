'use client';

import { useRef, useState } from 'react';
import { Badge, Button, Input, t } from '@squamed/ui';

export interface BarcodeScannerInputProps {
  onScan: (code: string) => void;
  label?: string;
  placeholder?: string;
  busy?: boolean;
}

/**
 * Keyboard-wedge capture: USB/Bluetooth scanners type the code then send Enter.
 * Camera capture is a stub until a device-side decoder is wired.
 */
export function BarcodeScannerInput({
  onScan,
  label = 'Keyboard-wedge scan',
  placeholder = 'Scan or type barcode and press Enter',
  busy = false,
}: BarcodeScannerInputProps) {
  const [buffer, setBuffer] = useState('');
  const [cameraNotice, setCameraNotice] = useState<string | null>(null);
  const inputRef = useRef<HTMLInputElement | null>(null);

  function submit() {
    const code = buffer.trim();
    if (!code) return;
    onScan(code);
    setBuffer('');
    inputRef.current?.focus();
  }

  return (
    <div style={{ display: 'grid', gap: 6 }}>
      <Input
        ref={inputRef}
        label={label}
        placeholder={placeholder}
        value={buffer}
        disabled={busy}
        onChange={(e) => setBuffer(e.target.value)}
        onKeyDown={(e) => {
          if (e.key === 'Enter') {
            e.preventDefault();
            submit();
          }
        }}
      />
      <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
        <Button type="button" size="sm" variant="outline" onClick={() => setCameraNotice(t('Camera scan is not available on this device. Use a keyboard-wedge scanner.'))}>
          {t('Scan with camera')}
        </Button>
        {cameraNotice ? <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{cameraNotice}</span> : null}
      </div>
    </div>
  );
}

export function ScanResultBadge({ result }: { result: string }) {
  const upper = result.toUpperCase();
  const tone = upper === 'MATCH' ? 'success' : upper === 'MISMATCH' ? 'critical' : upper === 'UNKNOWN' ? 'warning' : 'neutral';
  return <Badge variant={tone}>{result}</Badge>;
}

export interface PrintLabelPreviewProps {
  title: string;
  labelType: string;
  lines: Array<{ label: string; value: string }>;
  format?: string;
}

export function PrintLabelPreview({ title, labelType, lines, format = 'ZPL' }: PrintLabelPreviewProps) {
  return (
    <div
      aria-label="Print label preview"
      style={{
        border: '1px dashed var(--sq-border)',
        borderRadius: 8,
        padding: 12,
        background: '#fff',
        color: '#111',
        maxWidth: 360,
      }}
    >
      <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
        <strong style={{ fontSize: 13 }}>{title}</strong>
        <Badge variant="neutral">{labelType}</Badge>
      </div>
      <div style={{ display: 'grid', gap: 4, marginTop: 8, fontSize: 12 }}>
        {lines.map((line) => (
          <div key={line.label} style={{ display: 'flex', justifyContent: 'space-between', gap: 12 }}>
            <span style={{ color: '#555' }}>{line.label}</span>
            <span style={{ fontFamily: 'monospace', textAlign: 'right' }}>{line.value || '-'}</span>
          </div>
        ))}
      </div>
      <div style={{ marginTop: 8, fontSize: 11, color: '#555' }}>{format}</div>
    </div>
  );
}
