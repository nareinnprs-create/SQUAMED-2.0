// Shared helpers for the HR India panels (organogram, consultants, statutory, coverage, wellness).
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export type HrRow = Record<string, any>;
export type HrApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

export const asArray = (value: unknown): HrRow[] => (Array.isArray(value) ? (value as HrRow[]) : []);

export function localDate(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

export function dayOffset(days: number): string {
  const now = new Date();
  return localDate(new Date(now.getFullYear(), now.getMonth(), now.getDate() + days));
}

export function downloadText(fileName: string, content: string, mime = 'text/csv;charset=utf-8') {
  if (typeof window === 'undefined') return;
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = fileName;
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  URL.revokeObjectURL(url);
}

export function staffOptions(employees: HrRow[]) {
  return employees.map((employee) => ({
    value: String(employee.id ?? ''),
    label: String(employee.name ?? employee.code ?? employee.id ?? ''),
    hint: [employee.code, employee.department, employee.designation].filter(Boolean).join(' / '),
  }));
}

export function cleanBody(form: Record<string, string | boolean | number | undefined>): Record<string, unknown> {
  const body: Record<string, unknown> = {};
  for (const [key, value] of Object.entries(form)) {
    if (value === undefined || value === '') continue;
    if (typeof value === 'string' && value.trim() === '') continue;
    body[key] = typeof value === 'string' ? value.trim() : value;
  }
  return body;
}
