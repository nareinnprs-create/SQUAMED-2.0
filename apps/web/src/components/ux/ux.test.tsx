import { act } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { SmartForm, validateSmartForm, type SmartFormField } from './smart-form';
import { WizardStepper } from './wizard-stepper';
import { EntityPicker } from './entity-picker';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

describe('SmartForm', () => {
  const fields: SmartFormField[] = [
    { key: 'name', label: 'Name', required: true },
    { key: 'age', label: 'Age', type: 'number', min: 18 },
  ];

  it('validates required, number and date bounds', () => {
    expect(validateSmartForm(fields, { name: '', age: '' })).toMatchObject({ name: 'Name is required.' });
    expect(validateSmartForm(fields, { name: 'Asha', age: '12' })).toMatchObject({ age: 'Age must be at least 18.' });
    expect(validateSmartForm(fields, { name: 'Asha', age: '30' })).toEqual({});
    expect(
      validateSmartForm([{ key: 'd', label: 'Date', type: 'date', minDate: '2026-01-01' }], { d: '2025-12-31' }),
    ).toMatchObject({ d: 'Date must be on or after 2026-01-01.' });
  });

  it('shows an error summary and blocks invalid submit', async () => {
    const onSubmit = vi.fn();
    const mounted = mount(<SmartForm fields={fields} onSubmit={onSubmit} submitLabel="Save" />);
    await clickButton(mounted.container, 'Save');
    await flush();
    expect(textIncludes(mounted.container, 'Please fix the following:')).toBe(true);
    expect(onSubmit).not.toHaveBeenCalled();

    await typeInto(mounted.container, 'Name', 'Asha');
    await typeInto(mounted.container, 'Age', '30');
    await clickButton(mounted.container, 'Save');
    await flush();
    expect(onSubmit).toHaveBeenCalledWith({ name: 'Asha', age: '30' });
    mounted.unmount();
  });
});

describe('WizardStepper', () => {
  it('gates next on step validation and completes with all values', async () => {
    const onComplete = vi.fn();
    const mounted = mount(
      <WizardStepper
        steps={[
          { key: 'one', title: 'One', fields: [{ key: 'a', label: 'A', required: true }] },
          { key: 'two', title: 'Two', fields: [{ key: 'b', label: 'B', required: true }] },
        ]}
        onComplete={onComplete}
      />,
    );
    await clickButton(mounted.container, 'Next');
    await flush();
    expect(textIncludes(mounted.container, 'A is required.')).toBe(true);
    expect(textIncludes(mounted.container, 'Step 1 of 2')).toBe(true);

    await typeInto(mounted.container, 'A', 'alpha');
    await clickButton(mounted.container, 'Next');
    await flush();
    expect(textIncludes(mounted.container, 'Step 2 of 2')).toBe(true);

    await clickButton(mounted.container, 'Complete wizard');
    await flush();
    expect(textIncludes(mounted.container, 'B is required.')).toBe(true);
    expect(onComplete).not.toHaveBeenCalled();

    await typeInto(mounted.container, 'B', 'beta');
    await clickButton(mounted.container, 'Complete wizard');
    await flush();
    expect(onComplete).toHaveBeenCalledWith({ a: 'alpha', b: 'beta' });
    mounted.unmount();
  });
});

describe('EntityPicker', () => {
  it('loads async options and selects one', async () => {
    const fixture = fixtureApi((path) => {
      if (path.startsWith('/worklists/pickers/doctors')) {
        return [{ id: 'doc-1', label: 'Dr Rao', subtitle: 'Cardiology' }];
      }
      return [];
    });
    const onChange = vi.fn();
    const mounted = mount(
      <EntityPicker apiFetch={fixture.apiFetch} kind="doctors" value={null} onChange={onChange} debounceMs={0} />,
    );
    await typeInto(mounted.container, 'Doctor', 'Rao');
    await flush();
    await new Promise((resolve) => setTimeout(resolve, 20));
    await flush();
    const option = mounted.container.querySelector('[role="option"]');
    expect(option?.textContent).toContain('Dr Rao');
    await act(async () => {
      (option as HTMLButtonElement | null)?.click();
    });
    await flush();
    expect(onChange).toHaveBeenCalledWith({ id: 'doc-1', label: 'Dr Rao', subtitle: 'Cardiology' });
    mounted.unmount();
  });
});
