import { act } from 'react';
import { inputByLabel } from '@/test-support/react-dom-test';

/** Types a query into an EntityPicker and clicks the matching option. */
export async function selectPickerOption(
  container: HTMLElement,
  label: string,
  query: string,
  optionText: string,
): Promise<void> {
  const input = inputByLabel(container, label);
  await act(async () => {
    const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value')?.set;
    setter?.call(input, query);
    input.dispatchEvent(new Event('input', { bubbles: true }));
  });
  await act(async () => {
    await new Promise((resolve) => setTimeout(resolve, 300));
  });
  const listId = input.getAttribute('aria-controls');
  const listbox = listId ? container.querySelector(`[id="${listId}"]`) : null;
  const option = Array.from((listbox ?? container).querySelectorAll('[role="option"]')).find((el) =>
    el.textContent?.includes(optionText),
  );
  if (!option) throw new Error(`No picker option containing "${optionText}" for "${label}"`);
  await act(async () => {
    option.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
  });
}
