'use client';

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Button, Input, Select, Stack, StatusIndicator, Textarea, t } from '@squamed/ui';

export type SmartFormValues = Record<string, string>;

export interface SmartFormField {
  key: string;
  label: string;
  type?: 'text' | 'number' | 'date' | 'textarea' | 'select';
  required?: boolean;
  pattern?: RegExp;
  patternMessage?: string;
  min?: number;
  max?: number;
  minDate?: string;
  maxDate?: string;
  options?: { value: string; label: string }[];
  placeholder?: string;
  hint?: string;
  rows?: number;
  validate?: (value: string, values: SmartFormValues) => string | null;
}

export function validateSmartForm(fields: readonly SmartFormField[], values: SmartFormValues): Record<string, string> {
  const errors: Record<string, string> = {};
  for (const field of fields) {
    const raw = values[field.key] ?? '';
    const value = raw.trim();
    if (field.required && value === '') {
      errors[field.key] = `${field.label} is required.`;
      continue;
    }
    if (value === '') continue;
    if (field.pattern && !field.pattern.test(value)) {
      errors[field.key] = field.patternMessage ?? `${field.label} is not in the expected format.`;
      continue;
    }
    if (field.type === 'number' || field.min !== undefined || field.max !== undefined) {
      const numeric = Number(value);
      if (Number.isNaN(numeric)) {
        errors[field.key] = `${field.label} must be a number.`;
        continue;
      }
      if (field.min !== undefined && numeric < field.min) {
        errors[field.key] = `${field.label} must be at least ${field.min}.`;
        continue;
      }
      if (field.max !== undefined && numeric > field.max) {
        errors[field.key] = `${field.label} must be at most ${field.max}.`;
        continue;
      }
    }
    if (field.type === 'date') {
      if (field.minDate && value < field.minDate) {
        errors[field.key] = `${field.label} must be on or after ${field.minDate}.`;
        continue;
      }
      if (field.maxDate && value > field.maxDate) {
        errors[field.key] = `${field.label} must be on or before ${field.maxDate}.`;
        continue;
      }
    }
    const custom = field.validate?.(value, values);
    if (custom) {
      errors[field.key] = custom;
    }
  }
  return errors;
}

export function clearAutosaveDraft(key: string | null | undefined): void {
  if (!key || typeof window === 'undefined') return;
  try {
    window.localStorage.removeItem(key);
  } catch {
    // Storage may be unavailable (private mode); autosave is best-effort.
  }
}

export function readAutosaveDraft<T>(key: string | null | undefined): T | null {
  if (!key || typeof window === 'undefined') return null;
  try {
    const raw = window.localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : null;
  } catch {
    return null;
  }
}

export interface AutosaveState {
  savedAt: number | null;
  saving: boolean;
  error: string | null;
}

/** Debounced localStorage autosave with optional server draft callback. */
export function useAutosaveDraft<T>(
  key: string | null | undefined,
  value: T,
  options: {
    delayMs?: number;
    enabled?: boolean;
    onSave?: (value: T) => void | Promise<void>;
  } = {},
): AutosaveState {
  const { delayMs = 600, enabled = true, onSave } = options;
  const [state, setState] = useState<AutosaveState>({ savedAt: null, saving: false, error: null });
  const onSaveRef = useRef(onSave);
  onSaveRef.current = onSave;

  useEffect(() => {
    if (!key || !enabled) return;
    let cancelled = false;
    setState((prev) => ({ ...prev, saving: true, error: null }));
    const timer = setTimeout(() => {
      try {
        window.localStorage.setItem(key, JSON.stringify(value));
      } catch {
        // Ignore storage failures; the callback below can still persist server-side.
      }
      const callback = onSaveRef.current;
      if (!callback) {
        if (!cancelled) setState({ savedAt: Date.now(), saving: false, error: null });
        return;
      }
      Promise.resolve()
        .then(() => callback(value))
        .then(() => {
          if (!cancelled) setState({ savedAt: Date.now(), saving: false, error: null });
        })
        .catch((e: unknown) => {
          if (!cancelled) {
            setState({
              savedAt: null,
              saving: false,
              error: e instanceof Error ? e.message : t('Autosave failed'),
            });
          }
        });
    }, delayMs);
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [key, value, delayMs, enabled]);

  return state;
}

/** Warns before the tab closes while the form has unsaved changes. */
export function useUnsavedChangesGuard(dirty: boolean, message = 'You have unsaved changes.'): void {
  useEffect(() => {
    if (!dirty || typeof window === 'undefined') return;
    const handler = (event: BeforeUnloadEvent) => {
      event.preventDefault();
      event.returnValue = message;
    };
    window.addEventListener('beforeunload', handler);
    return () => window.removeEventListener('beforeunload', handler);
  }, [dirty, message]);
}

function fieldControl(
  field: SmartFormField,
  value: string,
  error: string | undefined,
  onChange: (next: string) => void,
) {
  if (field.type === 'textarea') {
    return (
      <Textarea
        label={field.label}
        rows={field.rows ?? 3}
        value={value}
        required={field.required}
        placeholder={field.placeholder}
        hint={field.hint}
        error={error}
        onChange={(e) => onChange(e.target.value)}
      />
    );
  }
  if (field.type === 'select') {
    return (
      <Select
        label={field.label}
        value={value}
        required={field.required}
        hint={field.hint}
        error={error}
        onChange={(e) => onChange(e.target.value)}
      >
        <option value="">{t('Select...')}</option>
        {(field.options ?? []).map((option) => (
          <option key={option.value} value={option.value}>
            {option.label}
          </option>
        ))}
      </Select>
    );
  }
  return (
    <Input
      label={field.label}
      type={field.type ?? 'text'}
      value={value}
      required={field.required}
      placeholder={field.placeholder}
      hint={field.hint}
      error={error}
      onChange={(e) => onChange(e.target.value)}
    />
  );
}

export interface SmartFormProps {
  fields: readonly SmartFormField[];
  initialValues?: SmartFormValues;
  onSubmit: (values: SmartFormValues) => void | Promise<void>;
  onSaveDraft?: (values: SmartFormValues) => void | Promise<void>;
  draftKey?: string;
  submitLabel?: string;
  draftLabel?: string;
  disabled?: boolean;
  resetOnSubmit?: boolean;
  onDirtyChange?: (dirty: boolean) => void;
}

export function SmartForm({
  fields,
  initialValues,
  onSubmit,
  onSaveDraft,
  draftKey,
  submitLabel = 'Submit',
  draftLabel = 'Save draft',
  disabled = false,
  resetOnSubmit = true,
  onDirtyChange,
}: SmartFormProps) {
  const baseline = useMemo<SmartFormValues>(() => {
    const base: SmartFormValues = {};
    for (const field of fields) base[field.key] = initialValues?.[field.key] ?? '';
    return base;
  }, [fields, initialValues]);

  const [values, setValues] = useState<SmartFormValues>(baseline);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [showSummary, setShowSummary] = useState(false);
  const restored = useRef(false);

  useEffect(() => {
    if (restored.current) return;
    restored.current = true;
    if (!draftKey) return;
    const saved = readAutosaveDraft<SmartFormValues>(draftKey);
    if (saved && typeof saved === 'object') {
      setValues((prev) => ({ ...prev, ...saved }));
    }
  }, [draftKey]);

  const dirty = useMemo(
    () => fields.some((field) => (values[field.key] ?? '') !== (baseline[field.key] ?? '')),
    [fields, values, baseline],
  );
  useUnsavedChangesGuard(dirty && !submitting);
  useEffect(() => {
    onDirtyChange?.(dirty);
  }, [dirty, onDirtyChange]);

  const autosave = useAutosaveDraft(draftKey, values, { enabled: Boolean(draftKey) && dirty && !submitting });

  const errorList = useMemo(
    () => fields.filter((field) => errors[field.key]).map((field) => ({ key: field.key, message: errors[field.key] })),
    [fields, errors],
  );

  const updateValue = useCallback(
    (key: string, next: string) => {
      setValues((prev) => ({ ...prev, [key]: next }));
      setErrors((prev) => {
        if (!prev[key]) return prev;
        const copy = { ...prev };
        delete copy[key];
        return copy;
      });
      setNotice(null);
    },
    [],
  );

  const validateAll = useCallback((): Record<string, string> => {
    const next = validateSmartForm(fields, values);
    setErrors(next);
    setShowSummary(Object.keys(next).length > 0);
    return next;
  }, [fields, values]);

  async function handleSubmit() {
    if (submitting || disabled) return;
    setSubmitError(null);
    setNotice(null);
    const nextErrors = validateAll();
    if (Object.keys(nextErrors).length > 0) return;
    setSubmitting(true);
    try {
      await onSubmit(values);
      setTouched({});
      setShowSummary(false);
      clearAutosaveDraft(draftKey);
      if (resetOnSubmit) {
        setValues(baseline);
        setErrors({});
      }
    } catch (e) {
      setSubmitError(e instanceof Error ? e.message : t('Submit failed'));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleSaveDraft() {
    if (disabled) return;
    setSubmitError(null);
    try {
      if (draftKey) {
        try {
          window.localStorage.setItem(draftKey, JSON.stringify(values));
        } catch {
          // Storage unavailable; still forward to the callback.
        }
      }
      await onSaveDraft?.(values);
      setNotice(t('Draft saved.'));
    } catch (e) {
      setSubmitError(e instanceof Error ? e.message : t('Could not save draft'));
    }
  }

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault();
        void handleSubmit();
      }}
    >
      <Stack gap={12}>
        {showSummary && errorList.length > 0 ? (
          <div
            role="alert"
            aria-label={t('Validation errors')}
            style={{
              border: '1px solid var(--sq-critical)',
              borderRadius: 8,
              padding: '10px 12px',
              backgroundColor: 'color-mix(in srgb, var(--sq-critical) 8%, transparent)',
            }}
          >
            <strong style={{ fontSize: 13 }}>{t('Please fix the following:')}</strong>
            <ul style={{ margin: '6px 0 0', paddingLeft: 18, fontSize: 13 }}>
              {errorList.map((entry) => (
                <li key={entry.key}>{entry.message}</li>
              ))}
            </ul>
          </div>
        ) : null}
        {submitError ? <StatusIndicator tone="critical" label={submitError} /> : null}
        {notice ? <StatusIndicator tone="success" label={notice} /> : null}
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
          {fields.map((field) => (
            <div key={field.key}>
              {fieldControl(field, values[field.key] ?? '', touched[field.key] || showSummary ? errors[field.key] : undefined, (next) => {
                setTouched((prev) => ({ ...prev, [field.key]: true }));
                updateValue(field.key, next);
              })}
            </div>
          ))}
        </div>
        {autosave.saving ? (
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Saving draft...')}</span>
        ) : autosave.error ? (
          <StatusIndicator tone="warning" label={autosave.error} />
        ) : autosave.savedAt && dirty ? (
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Draft autosaved.')}</span>
        ) : null}
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <Button type="submit" loading={submitting} disabled={disabled || submitting}>
            {submitLabel}
          </Button>
          {onSaveDraft || draftKey ? (
            <Button type="button" variant="outline" disabled={disabled || submitting} onClick={() => void handleSaveDraft()}>
              {draftLabel}
            </Button>
          ) : null}
        </div>
      </Stack>
    </form>
  );
}
