'use client';

import type { ReactNode } from 'react';
import { Button, ContentPanel } from '@squamed/ui';

/** In-page printable HR document. The @media print rule hides the rest of the workspace. */
export function HrPrintSheet({
  title,
  children,
  onClose,
}: {
  title: string;
  children: ReactNode;
  onClose: () => void;
}) {
  return (
    <div id="hr-print-sheet" style={{ marginTop: 16 }}>
      <style>{`
        @media print {
          body * { visibility: hidden !important; }
          #hr-print-sheet, #hr-print-sheet * { visibility: visible !important; }
          #hr-print-sheet { position: absolute; inset: 0; margin: 0; padding: 16px; background: #fff; color: #000; }
          .hr-no-print { display: none !important; }
        }
      `}</style>
      <ContentPanel>
        <div className="hr-no-print" style={{ display: 'flex', justifyContent: 'space-between', gap: 8, marginBottom: 12 }}>
          <strong>{title}</strong>
          <div style={{ display: 'flex', gap: 8 }}>
            <Button size="sm" onClick={() => window.print()}>
              Print
            </Button>
            <Button size="sm" variant="outline" onClick={onClose}>
              Close
            </Button>
          </div>
        </div>
        <div style={{ fontSize: 13, lineHeight: 1.5 }}>{children}</div>
      </ContentPanel>
    </div>
  );
}
