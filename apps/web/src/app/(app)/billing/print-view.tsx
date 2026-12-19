'use client';

import { useRef } from 'react';
import { Button, Modal, Select, Stack, t } from '@squamed/ui';

interface PrintViewProps {
  open: boolean;
  title: string;
  html: string;
  thermalText?: string | null;
  format?: 'a4' | 'thermal';
  onFormatChange?: (format: 'a4' | 'thermal') => void;
  onClose: () => void;
}

export function PrintViewModal({ open, title, html, thermalText, format, onFormatChange, onClose }: PrintViewProps) {
  const frameRef = useRef<HTMLIFrameElement | null>(null);

  function print() {
    const frame = frameRef.current;
    if (frame?.contentWindow) {
      frame.contentWindow.focus();
      frame.contentWindow.print();
      return;
    }
    if (typeof window !== 'undefined' && typeof window.print === 'function') window.print();
  }

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={title}
      size="lg"
      footer={
        <Stack direction="row" gap={8} align="center">
          {onFormatChange && format ? (
            <div style={{ width: 150 }}>
              <Select label={t('Print format')} value={format} onChange={(e) => onFormatChange(e.target.value as 'a4' | 'thermal')}>
                <option value="a4">A4</option>
                <option value="thermal">Thermal 80mm</option>
              </Select>
            </div>
          ) : null}
          <Button variant="outline" onClick={onClose}>
            {t('Close')}
          </Button>
          <Button onClick={print}>{t('Print')}</Button>
        </Stack>
      }
    >
      <Stack gap={10}>
        {html ? (
          <iframe
            ref={frameRef}
            title={title}
            srcDoc={html}
            style={{ width: '100%', height: 520, border: '1px solid var(--sq-border)', borderRadius: 8, background: '#fff' }}
          />
        ) : null}
        {thermalText ? (
          <pre style={{ fontSize: 12, overflow: 'auto', maxHeight: 200, padding: 10, border: '1px solid var(--sq-border)', borderRadius: 8 }}>
            {thermalText}
          </pre>
        ) : null}
      </Stack>
    </Modal>
  );
}
