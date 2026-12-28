import { fireEvent, render, screen } from '@testing-library/react';
import '@testing-library/jest-dom/vitest';
import { describe, expect, it } from 'vitest';
import { Field } from './Field';
import { Input } from './Input';
import { Select } from './Select';
import { Textarea } from './Textarea';
import { Checkbox } from './Checkbox';
import { Radio } from './Radio';
import { RadioGroup } from './RadioGroup';
import { Button } from './Button';

describe('Field accessibility', () => {
  it('uses an explicit Field id on the label and control', () => {
    render(
      <Field label="Ward" id="ward-field" hint="Choose a ward">
        <Input />
      </Field>,
    );
    const input = screen.getByRole('textbox');
    expect(input).toHaveAttribute('id', 'ward-field');
    expect(screen.getByText('Ward')).toHaveAttribute('for', 'ward-field');
    expect(input).toHaveAttribute('aria-describedby', 'ward-field-hint');
  });

  it('does not reference a hint that is replaced by an error', () => {
    render(
      <Field label="Dose" id="dose" hint="mg" error="Too high">
        <Input />
      </Field>,
    );
    const input = screen.getByRole('textbox');
    expect(input.getAttribute('aria-describedby')).toBe('dose-error');
    expect(input).toHaveAccessibleDescription('Too high');
  });
});

describe('form control prop forwarding', () => {
  it('forwards aria attributes and id through Input', () => {
    render(
      <Input
        id="patient-name"
        aria-label="Patient name"
        aria-describedby="name-help"
        aria-invalid
        aria-required
      />,
    );
    const input = screen.getByRole('textbox', { name: 'Patient name' });
    expect(input).toHaveAttribute('id', 'patient-name');
    expect(input).toHaveAttribute('aria-describedby', 'name-help');
    expect(input).toHaveAttribute('aria-invalid', 'true');
    expect(input).toHaveAttribute('aria-required', 'true');
  });

  it('forwards aria attributes and id through Select and Textarea', () => {
    render(
      <>
        <Select id="sex" aria-label="Sex" aria-describedby="sex-help" aria-invalid aria-required>
          <option value="">Select</option>
        </Select>
        <Textarea id="notes" aria-label="Notes" aria-describedby="notes-help" aria-required />
      </>,
    );
    const select = screen.getByRole('combobox', { name: 'Sex' });
    expect(select).toHaveAttribute('id', 'sex');
    expect(select).toHaveAttribute('aria-describedby', 'sex-help');
    expect(select).toHaveAttribute('aria-invalid', 'true');
    expect(select).toHaveAttribute('aria-required', 'true');
    const textarea = screen.getByRole('textbox', { name: 'Notes' });
    expect(textarea).toHaveAttribute('id', 'notes');
    expect(textarea).toHaveAttribute('aria-describedby', 'notes-help');
    expect(textarea).toHaveAttribute('aria-required', 'true');
  });

  it('forwards id and aria attributes through Checkbox and keeps a focus-visible ring', () => {
    render(
      <Checkbox
        checked={false}
        onCheckedChange={() => {}}
        id="allergy-check"
        aria-label="No known allergies"
        aria-describedby="allergy-help"
        aria-invalid
        aria-required
        label="No known allergies"
      />,
    );
    const checkbox = screen.getByRole('checkbox', { name: 'No known allergies' });
    expect(checkbox).toHaveAttribute('id', 'allergy-check');
    expect(checkbox).toHaveAttribute('aria-describedby', 'allergy-help');
    expect(checkbox).toHaveAttribute('aria-invalid', 'true');
    expect(checkbox).toHaveAttribute('aria-required', 'true');
    fireEvent.focus(checkbox);
    const box = checkbox.parentElement?.querySelector('span[aria-hidden="true"]') as HTMLElement;
    expect(box.style.outline).toContain('2px solid');
  });

  it('forwards id and aria attributes through Radio inside RadioGroup', () => {
    render(
      <RadioGroup aria-label="Severity">
        <Radio value="low" id="sev-low" aria-describedby="sev-help" aria-required label="Low" />
        <Radio value="high" label="High" />
      </RadioGroup>,
    );
    const low = screen.getByRole('radio', { name: 'Low' });
    expect(low).toHaveAttribute('id', 'sev-low');
    expect(low).toHaveAttribute('aria-describedby', 'sev-help');
    expect(low).toHaveAttribute('aria-required', 'true');
    expect(screen.getByRole('radiogroup', { name: 'Severity' })).toBeInTheDocument();
  });
});

describe('Button accessibility', () => {
  it('defaults to type=button', () => {
    render(<Button>Save</Button>);
    expect(screen.getByRole('button', { name: 'Save' })).toHaveAttribute('type', 'button');
  });

  it('sets aria-busy and disables while loading', () => {
    render(<Button loading>Save</Button>);
    const button = screen.getByRole('button', { name: 'Save' });
    expect(button).toHaveAttribute('aria-busy', 'true');
    expect(button).toBeDisabled();
  });

  it('allows an explicit submit type', () => {
    render(<Button type="submit">Submit</Button>);
    expect(screen.getByRole('button', { name: 'Submit' })).toHaveAttribute('type', 'submit');
  });

  it('shows a pressed state while pointer is down and clears it on release', () => {
    render(<Button>Save</Button>);
    const button = screen.getByRole('button', { name: 'Save' });
    fireEvent.pointerDown(button);
    expect(button.style.transform).toBe('scale(0.98)');
    fireEvent.pointerUp(button);
    expect(button.style.transform).toBe('');
  });
});
