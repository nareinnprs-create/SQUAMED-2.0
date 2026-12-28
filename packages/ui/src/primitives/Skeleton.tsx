import type { CSSProperties } from 'react';
import { cn } from '../lib/cn';

let skeletonStylesInjected = false;

function injectSkeletonStyles(): void {
  if (skeletonStylesInjected || typeof document === 'undefined') return;
  skeletonStylesInjected = true;
  const styleEl = document.createElement('style');
  styleEl.textContent = [
    '@keyframes sq-skeleton-shimmer{0%{background-position:200% 0}100%{background-position:-200% 0}}',
    '@media (prefers-reduced-motion: reduce){.sq-skeleton{animation:none!important}}',
  ].join('\n');
  document.head.appendChild(styleEl);
}

injectSkeletonStyles();

export interface SkeletonProps {
  width?: number | string;
  height?: number | string;
  radius?: number | string;
  className?: string;
  style?: CSSProperties;
}

export function Skeleton({
  width = '100%',
  height = 14,
  radius = 6,
  className,
  style,
}: SkeletonProps) {
  return (
    <div
      aria-hidden="true"
      className={cn('sq-skeleton', className)}
      style={{
        width,
        height,
        borderRadius: radius,
        backgroundColor: 'var(--sq-secondary)',
        backgroundImage:
          'linear-gradient(90deg, var(--sq-secondary) 25%, color-mix(in srgb, var(--sq-fg) 8%, var(--sq-secondary)) 50%, var(--sq-secondary) 75%)',
        backgroundSize: '200% 100%',
        animation: 'sq-skeleton-shimmer var(--sq-duration-slow, 1.6s) var(--sq-ease-standard, linear) infinite',
        flexShrink: 0,
        ...style,
      }}
    />
  );
}

export interface TextSkeletonProps {
  lines?: number;
  width?: number | string;
  className?: string;
  style?: CSSProperties;
}

export function TextSkeleton({ lines = 1, width, className, style }: TextSkeletonProps) {
  const renderedLines = Array.from({ length: Math.max(1, lines) }, (_, index) => {
    const isLast = index === lines - 1;
    const isShortened = isLast && lines > 1 && width === undefined;
    return (
      <Skeleton
        key={index}
        height={12}
        width={isShortened ? '60%' : (width ?? '100%')}
        radius={4}
      />
    );
  });

  return (
    <div
      aria-hidden="true"
      className={cn(className)}
      style={{ display: 'flex', flexDirection: 'column', gap: 8, width: '100%', ...style }}
    >
      {renderedLines}
    </div>
  );
}

export interface CircleSkeletonProps {
  size?: number | string;
  className?: string;
  style?: CSSProperties;
}

export function CircleSkeleton({ size = 40, className, style }: CircleSkeletonProps) {
  return <Skeleton width={size} height={size} radius="50%" className={className} style={style} />;
}