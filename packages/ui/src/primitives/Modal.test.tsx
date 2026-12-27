import { fireEvent, render, screen } from '@testing-library/react';
import '@testing-library/jest-dom/vitest';
import { describe, expect, it, vi } from 'vitest';
import { Modal } from './Modal';
import { Drawer } from './Drawer';

describe('Modal accessibility', () => {
  it('exposes dialog semantics and focuses the close button first', () => {
    render(
      <Modal open onClose={() => {}} title="Edit patient" description="Update demographics">
        <button type="button">Save</button>
      </Modal>,
    );
    const dialog = screen.getByRole('dialog', { name: 'Edit patient' });
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(dialog).toHaveAccessibleDescription('Update demographics');
    expect(screen.getByRole('button', { name: 'Close dialog' })).toHaveFocus();
  });

  it('closes on Escape', () => {
    const onClose = vi.fn();
    render(
      <Modal open onClose={onClose} title="Edit patient">
        <button type="button">Save</button>
      </Modal>,
    );
    fireEvent.keyDown(document, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('traps Tab focus inside the dialog and restores focus on close', () => {
    const trigger = document.createElement('button');
    trigger.textContent = 'Open';
    document.body.appendChild(trigger);
    trigger.focus();

    const { rerender } = render(
      <Modal open onClose={() => {}} title="Edit patient">
        <button type="button">Save</button>
      </Modal>,
    );
    const close = screen.getByRole('button', { name: 'Close dialog' });
    const save = screen.getByRole('button', { name: 'Save' });
    expect(close).toHaveFocus();

    save.focus();
    fireEvent.keyDown(save, { key: 'Tab' });
    expect(close).toHaveFocus();

    rerender(
      <Modal open={false} onClose={() => {}} title="Edit patient">
        <button type="button">Save</button>
      </Modal>,
    );
    expect(trigger).toHaveFocus();
    trigger.remove();
  });
});

describe('Drawer accessibility', () => {
  it('exposes dialog semantics, closes on Escape and focuses first control', () => {
    const onClose = vi.fn();
    render(
      <Drawer open onClose={onClose} title="Patient summary">
        <button type="button">Action</button>
      </Drawer>,
    );
    const dialog = screen.getByRole('dialog', { name: 'Patient summary' });
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(screen.getByRole('button', { name: 'Close panel' })).toHaveFocus();
    fireEvent.keyDown(document, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
  });
});
