/** Human-readable status for badges and labels: `IN_REVIEW` -> `In Review`, `walk_in` -> `Walk In`. */
export function statusLabel(status: string | null | undefined): string {
  if (!status) return '-';
  const words = status
    .trim()
    .toLowerCase()
    .split(/[\s_-]+/)
    .filter(Boolean);
  if (words.length === 0) return status;
  return words.map((word) => word.charAt(0).toUpperCase() + word.slice(1)).join(' ');
}

/** Alias kept for older call sites; same casing as statusLabel so badges never disagree. */
export const humanizeLabel = statusLabel;
