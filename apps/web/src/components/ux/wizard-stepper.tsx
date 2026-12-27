'use client';

import { useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { Button, Input, Select, Stack, StatusIndicator, Textarea, t } from '@squamed/ui';
import {
  clearAutosaveDraft,
  readAutosaveDraft,
  useUnsavedChangesGuard,
  validateSmartForm,
  type SmartFormField,
  type SmartFormValues,
} from './smart-form';

export interface WizardStep {
  key: string;
  title: string;
  fields?: readonly SmartFormField[];
  content?: ReactNode;
  validate?: (values: SmartFormValues) => Record<string, string>;
}

export interface WizardStepperProps {
  steps: readonly WizardStep[];
  initialValues?: SmartFormValues;
  onComplete: (values: SmartFormValues) => void | Promise<void>;
  onSaveDraft?: (values: SmartFormValues) => void | Promise<void>;
  draftKey?: string;
  completeLabel?: string;
  disabled?: boolean;
  onStepChange?: (stepIndex: number) => void;
}

export function WizardStepper({
  steps,
  initialValues,
  onComplete,
  onSaveDraft,
  draftKey,
  completeLabel = 'Complete wizard',
  disabled = false,
  onStepChange,
}: WizardStepperProps) {
  const baseline = useMemo<SmartFormValues>(() => {
    const base: SmartFormValues = {};
    for (const step of steps) {
      for (const field of step.fields ?? []) base[field.key] = initialValues?.[field.key] ?? '';
    }
    return base;
  }, [steps, initialValues]);

  const [stepIndex, setStepIndex] = useState(0);
  const [values, setValues] = useState<SmartFormValues>(() => {
    const saved = draftKey ? readAutosaveDraft<SmartFormValues>(draftKey) : null;
    return saved && typeof saved === 'object' ? { ...baseline, ...saved } : baseline;
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const step = steps[stepIndex];
  const isFirst = stepIndex === 0;
  const isLast = stepIndex === steps.length - 1;
  const dirty = useMemo(() => Object.keys(baseline).some((key) => (values[key] ?? '') !== (baseline[key] ?? '')), [values, baseline]);
  useUnsavedChangesGuard(dirty && !submitting);

  if (!step) {
    return <StatusIndicator tone="warning" label={t('No wizard steps configured.')} />;
  }

  function validateStep(index: number): Record<string, string> {
    const current = steps[index];
    if (!current) return {};
    const fieldErrors = validateSmartForm(current.fields ?? [], values);
    const customErrors = current.validate?.(values) ?? {};
    return { ...fieldErrors, ...customErrors };
  }

  function goNext() {
    setNotice(null);
    const nextErrors = validateStep(stepIndex);
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;
    const nextIndex = Math.min(stepIndex + 1, steps.length - 1);
    setStepIndex(nextIndex);
    onStepChange?.(nextIndex);
  }

  function goBack() {
    setErrors({});
    setNotice(null);
    const nextIndex = Math.max(stepIndex - 1, 0);
    setStepIndex(nextIndex);
    onStepChange?.(nextIndex);
  }

  async function saveDraft() {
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

  async function complete() {
    if (submitting || disabled) return;
    setSubmitError(null);
    setNotice(null);
    // Validate every step so a later step cannot be skipped with missing fields.
    const allErrors: Record<string, string> = {};
    for (let index = 0; index < steps.length; index += 1) {
      const stepErrors = validateStep(index);
      if (Object.keys(stepErrors).length > 0) {
        setStepIndex(index);
        onStepChange?.(index);
        Object.assign(allErrors, stepErrors);
        break;
      }
    }
    setErrors(allErrors);
    if (Object.keys(allErrors).length > 0) return;
    setSubmitting(true);
    try {
      await onComplete(values);
      clearAutosaveDraft(draftKey);
      setNotice(t('Wizard completed.'));
    } catch (e) {
      setSubmitError(e instanceof Error ? e.message : t('Could not complete wizard'));
    } finally {
      setSubmitting(false);
    }
  }

  const errorList = Object.entries(errors);

  return (
    <Stack gap={12}>
      <div>
        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, color: 'var(--sq-fg-muted)' }}>
          <span>{`${t('Step')} ${stepIndex + 1} ${t('of')} ${steps.length}: ${step.title}`}</span>
          <span>{`${Math.round(((stepIndex + 1) / steps.length) * 100)}%`}</span>
        </div>
        <div
          role="progressbar"
          aria-label={t('Wizard progress')}
          aria-valuemin={1}
          aria-valuemax={steps.length}
          aria-valuenow={stepIndex + 1}
          style={{ height: 6, borderRadius: 999, backgroundColor: 'var(--sq-border)', overflow: 'hidden', marginTop: 6 }}
        >
          <div
            style={{
              width: `${((stepIndex + 1) / steps.length) * 100}%`,
              height: '100%',
              backgroundColor: 'var(--sq-primary)',
              transition: 'width 150ms ease',
            }}
          />
        </div>
      </div>

      {errorList.length > 0 ? (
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
            {errorList.map(([key, message]) => (
              <li key={key}>{message}</li>
            ))}
          </ul>
        </div>
      ) : null}
      {submitError ? <StatusIndicator tone="critical" label={submitError} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {step.fields && step.fields.length > 0 ? (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
          {step.fields.map((field) => {
            const value = values[field.key] ?? '';
            const error = errors[field.key];
            const update = (next: string) => {
              setValues((prev) => ({ ...prev, [field.key]: next }));
              setErrors((prev) => {
                if (!prev[field.key]) return prev;
                const copy = { ...prev };
                delete copy[field.key];
                return copy;
              });
            };
            if (field.type === 'textarea') {
              return (
                <Textarea
                  key={field.key}
                  label={field.label}
                  rows={field.rows ?? 3}
                  value={value}
                  required={field.required}
                  placeholder={field.placeholder}
                  hint={field.hint}
                  error={error}
                  onChange={(e) => update(e.target.value)}
                />
              );
            }
            if (field.type === 'select') {
              return (
                <Select
                  key={field.key}
                  label={field.label}
                  value={value}
                  required={field.required}
                  hint={field.hint}
                  error={error}
                  onChange={(e) => update(e.target.value)}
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
                key={field.key}
                label={field.label}
                type={field.type ?? 'text'}
                value={value}
                required={field.required}
                placeholder={field.placeholder}
                hint={field.hint}
                error={error}
                onChange={(e) => update(e.target.value)}
              />
            );
          })}
        </div>
      ) : null}
      {step.content}

      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        <Button type="button" variant="outline" disabled={isFirst || submitting} onClick={goBack}>
          {t('Back')}
        </Button>
        {!isLast ? (
          <Button type="button" disabled={disabled || submitting} onClick={goNext}>
            {t('Next')}
          </Button>
        ) : (
          <Button type="button" loading={submitting} disabled={disabled || submitting} onClick={() => void complete()}>
            {completeLabel}
          </Button>
        )}
        {onSaveDraft || draftKey ? (
          <Button type="button" variant="outline" disabled={disabled || submitting} onClick={() => void saveDraft()}>
            {t('Save draft')}
          </Button>
        ) : null}
      </div>
    </Stack>
  );
}
