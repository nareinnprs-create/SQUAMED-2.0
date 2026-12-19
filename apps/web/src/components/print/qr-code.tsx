'use client';

import { useEffect, useState } from 'react';
import { toDataURL } from 'qrcode';

interface QrCodeProps {
  value: string;
  size?: number;
  alt: string;
}

/** Client-side QR renderer used by printable attendant passes and gate scanners. */
export function QrCode({ value, size = 180, alt }: QrCodeProps) {
  const [src, setSrc] = useState<string | null>(null);
  const [error, setError] = useState(false);

  useEffect(() => {
    let cancelled = false;
    if (!value) {
      setSrc(null);
      return;
    }
    void toDataURL(value, { margin: 1, width: size, errorCorrectionLevel: 'M' })
      .then((url) => {
        if (!cancelled) {
          setSrc(url);
          setError(false);
        }
      })
      .catch(() => {
        if (!cancelled) setError(true);
      });
    return () => {
      cancelled = true;
    };
  }, [value, size]);

  if (!value) return null;
  if (error) {
    return (
      <div role="img" aria-label={alt} style={{ padding: 8, border: '1px solid var(--sq-border)', fontSize: 12 }}>
        QR unavailable - use pass number
      </div>
    );
  }
  if (!src) {
    return (
      <div role="img" aria-label={alt} style={{ width: size, height: size, display: 'grid', placeItems: 'center', fontSize: 12 }}>
        Generating QR...
      </div>
    );
  }
  return <img src={src} width={size} height={size} alt={alt} style={{ display: 'block', background: '#fff' }} />;
}
