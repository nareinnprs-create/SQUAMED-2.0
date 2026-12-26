'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import { Button } from '@squamed/ui';

export interface DicomViewerImage {
  id: string;
  label?: string;
  imageUrl?: string | null;
  thumbnailUrl?: string | null;
}

export interface DicomViewerAnnotation {
  id?: string;
  annotationType: string;
  coordinates?: string | null;
  note?: string | null;
}

export interface DicomViewerLayout {
  rows: number;
  cols: number;
}

const CANVAS_WIDTH = 640;
const CANVAS_HEIGHT = 420;

function parsePoints(coordinates?: string | null): number[][] {
  if (!coordinates) return [];
  return coordinates
    .split(/[;\s]+/)
    .map((pair) => pair.split(',').map((n) => Number(n.trim())))
    .filter((pair) => pair.length >= 2 && pair.every((n) => Number.isFinite(n)));
}

export function DicomCanvasViewer({
  images,
  annotations = [],
  layout = { rows: 1, cols: 1 },
  title = 'DICOM canvas viewer',
}: {
  images: DicomViewerImage[];
  annotations?: DicomViewerAnnotation[];
  layout?: DicomViewerLayout;
  title?: string;
}) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const imageRef = useRef<HTMLImageElement | null>(null);
  const [index, setIndex] = useState(0);
  const [zoom, setZoom] = useState(1);
  const [windowWidth, setWindowWidth] = useState(400);
  const [windowLevel, setWindowLevel] = useState(40);
  const [imageVersion, setImageVersion] = useState(0);

  const rows = Math.max(1, layout.rows || 1);
  const cols = Math.max(1, layout.cols || 1);
  const active = images[Math.min(index, Math.max(0, images.length - 1))] ?? null;
  const activeUrl = active?.imageUrl ?? null;
  const activeLabel = active?.label ?? null;

  useEffect(() => {
    if (index > Math.max(0, images.length - 1)) setIndex(Math.max(0, images.length - 1));
  }, [images.length, index]);

  useEffect(() => {
    if (!activeUrl) {
      imageRef.current = null;
      setImageVersion((v) => v + 1);
      return;
    }
    const img = new Image();
    img.onload = () => {
      imageRef.current = img;
      setImageVersion((v) => v + 1);
    };
    img.onerror = () => {
      imageRef.current = null;
      setImageVersion((v) => v + 1);
    };
    img.src = activeUrl;
    return () => {
      img.onload = null;
      img.onerror = null;
    };
  }, [activeUrl]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    let ctx: CanvasRenderingContext2D | null = null;
    try {
      ctx = canvas.getContext('2d');
    } catch {
      ctx = null;
    }
    if (!ctx) return;

    ctx.save();
    ctx.fillStyle = '#000';
    ctx.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

    const cellW = CANVAS_WIDTH / cols;
    const cellH = CANVAS_HEIGHT / rows;
    const brightness = Math.min(2.2, Math.max(0.4, 1 + (windowWidth - 400) / 800));
    const contrast = Math.min(2, Math.max(0.5, 1 + (windowLevel - 40) / 200));

    const img = imageRef.current;
    if (img && img.complete && img.naturalWidth > 0) {
      ctx.filter = `brightness(${brightness.toFixed(2)}) contrast(${contrast.toFixed(2)})`;
      const scale = Math.min((cellW * zoom) / img.naturalWidth, (cellH * zoom) / img.naturalHeight);
      const w = img.naturalWidth * scale;
      const h = img.naturalHeight * scale;
      ctx.drawImage(img, (cellW - w) / 2, (cellH - h) / 2, w, h);
      ctx.filter = 'none';
    } else {
      ctx.fillStyle = '#111827';
      ctx.fillRect(8, 8, cellW - 16, cellH - 16);
      ctx.fillStyle = '#9ca3af';
      ctx.font = '14px sans-serif';
      ctx.fillText(activeLabel ?? activeUrl ?? 'No image loaded', 20, 32);
    }

    if (rows > 1 || cols > 1) {
      ctx.strokeStyle = '#374151';
      ctx.lineWidth = 1;
      for (let r = 0; r < rows; r += 1) {
        for (let c = 0; c < cols; c += 1) {
          ctx.strokeRect(c * cellW, r * cellH, cellW, cellH);
        }
      }
    }

    annotations.forEach((ann) => {
      const points = parsePoints(ann.coordinates);
      const type = ann.annotationType.toUpperCase();
      ctx.strokeStyle = '#f59e0b';
      ctx.fillStyle = '#f59e0b';
      ctx.lineWidth = 2;
      ctx.font = '13px sans-serif';
      if (type === 'CIRCLE' && points.length > 0) {
        const [cx, cy, radius] = points[0];
        ctx.beginPath();
        ctx.arc(cx, cy, Math.max(4, radius || 24), 0, Math.PI * 2);
        ctx.stroke();
      } else if (type === 'ARROW' && points.length >= 2) {
        const [x1, y1] = points[0];
        const [x2, y2] = points[1];
        ctx.beginPath();
        ctx.moveTo(x1, y1);
        ctx.lineTo(x2, y2);
        ctx.stroke();
        const angle = Math.atan2(y2 - y1, x2 - x1);
        ctx.beginPath();
        ctx.moveTo(x2, y2);
        ctx.lineTo(x2 - 12 * Math.cos(angle - 0.4), y2 - 12 * Math.sin(angle - 0.4));
        ctx.lineTo(x2 - 12 * Math.cos(angle + 0.4), y2 - 12 * Math.sin(angle + 0.4));
        ctx.closePath();
        ctx.fill();
      } else if (type === 'MEASUREMENT' && points.length >= 2) {
        const [x1, y1] = points[0];
        const [x2, y2] = points[1];
        ctx.setLineDash([6, 4]);
        ctx.beginPath();
        ctx.moveTo(x1, y1);
        ctx.lineTo(x2, y2);
        ctx.stroke();
        ctx.setLineDash([]);
        ctx.fillText(ann.note ?? `${Math.round(Math.hypot(x2 - x1, y2 - y1))} px`, (x1 + x2) / 2, (y1 + y2) / 2 - 6);
      } else if (type === 'TEXT') {
        const [x, y] = points[0] ?? [24, 24];
        ctx.fillText(ann.note ?? 'Annotation', x, y);
      }
    });
    ctx.restore();
  }, [activeLabel, activeUrl, annotations, cols, imageVersion, rows, windowLevel, windowWidth, zoom]);

  const layoutLabel = useMemo(() => `${rows}x${cols}`, [rows, cols]);

  return (
    <div data-testid="dicom-canvas-viewer" style={{ display: 'grid', gap: 10 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
        <strong style={{ fontSize: 14 }}>{title}</strong>
        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Layout {layoutLabel}</span>
      </div>

      <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start', flexWrap: 'wrap' }}>
        {images.length > 0 ? (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 6, maxHeight: CANVAS_HEIGHT, overflowY: 'auto' }} aria-label="Series thumbnails">
            {images.map((img, i) => (
              <button
                key={img.id}
                type="button"
                aria-label={`Thumbnail ${i + 1}`}
                onClick={() => setIndex(i)}
                style={{
                  padding: 2,
                  border: i === index ? '2px solid var(--sq-accent, #2563eb)' : '1px solid var(--sq-border, #d1d5db)',
                  background: '#000',
                  cursor: 'pointer',
                  width: 64,
                  height: 64,
                }}
              >
                {img.thumbnailUrl ? (
                  // eslint-disable-next-line @next/next/no-img-element
                  <img src={img.thumbnailUrl} alt={img.label ?? `Thumbnail ${i + 1}`} style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
                ) : (
                  <span style={{ color: '#fff', fontSize: 11 }}>{i + 1}</span>
                )}
              </button>
            ))}
          </div>
        ) : null}

        <canvas
          ref={canvasRef}
          width={CANVAS_WIDTH}
          height={CANVAS_HEIGHT}
          aria-label="DICOM image canvas"
          style={{ width: '100%', maxWidth: CANVAS_WIDTH, height: 'auto', background: '#000', borderRadius: 6 }}
        />
      </div>

      <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
        <Button size="sm" variant="outline" onClick={() => setZoom((z) => Math.min(4, Number((z + 0.25).toFixed(2))))}>
          Zoom in
        </Button>
        <Button size="sm" variant="outline" onClick={() => setZoom((z) => Math.max(0.25, Number((z - 0.25).toFixed(2))))}>
          Zoom out
        </Button>
        <span style={{ fontSize: 12 }}>Zoom {Math.round(zoom * 100)}%</span>
        <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12 }}>
          Window width
          <input
            type="range"
            aria-label="Window width"
            min={50}
            max={2000}
            value={windowWidth}
            onChange={(e) => setWindowWidth(Number(e.target.value))}
          />
          <span>{windowWidth}</span>
        </label>
        <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12 }}>
          Window level
          <input
            type="range"
            aria-label="Window level"
            min={-1000}
            max={1000}
            value={windowLevel}
            onChange={(e) => setWindowLevel(Number(e.target.value))}
          />
          <span>{windowLevel}</span>
        </label>
      </div>
    </div>
  );
}
