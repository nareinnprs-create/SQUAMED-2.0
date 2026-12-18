import { describe, expect, it } from 'vitest';
import { CodingWorkspace, parseCodes } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/him/coding-queue') return [{ encounterId: 'e1', patientId: 'p1', diagnosisCount: 2, assigned: false }];
  if (path === '/him/coding-assignments') {
    return [
      {
        id: 'a1',
        encounterId: 'e2',
        icdCodes: ['J18.9'],
        snomedCodes: ['267036007'],
        coderId: 'coder-1',
        codedAt: '2026-12-01T10:00:00Z',
      },
    ];
  }
  if (path === '/him/queries') {
    return [
      { id: 'q1', encounterId: 'e1', question: 'Confirm diagnosis', status: 'open', answer: null },
      { id: 'q2', encounterId: 'e1', question: 'Prior imaging?', status: 'ANSWERED', answer: 'None' },
    ];
  }
  return {};
}

function dialog(title: string): HTMLElement {
  const found = Array.from(document.querySelectorAll<HTMLElement>('[role="dialog"]')).find((element) =>
    element.textContent?.includes(title),
  );
  if (!found) throw new Error(`No dialog titled "${title}"`);
  return found;
}

describe('parseCodes', () => {
  it('splits, trims and deduplicates codes', () => {
    expect(parseCodes(' R05, J18.9; R05  A00 ')).toEqual(['R05', 'J18.9', 'A00']);
  });
});

describe('CodingWorkspace', () => {
  it('shows the queue, assignment detail, and queries with human-readable statuses', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CodingWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Confirm diagnosis')).toBe(true);
    expect(textIncludes(mounted.container, 'e1')).toBe(true);
    expect(textIncludes(mounted.container, 'J18.9')).toBe(true);
    expect(textIncludes(mounted.container, '267036007')).toBe(true);
    expect(textIncludes(mounted.container, 'Open')).toBe(true);
    expect(textIncludes(mounted.container, 'Answered')).toBe(true);
    mounted.unmount();
  });

  it('assigns ICD-10 and SNOMED codes to the picked encounter', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CodingWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Assign coding');
    await flush();
    const assignDialog = dialog('Assign coding');
    await chooseOption(assignDialog, 'Encounter', 'e1');
    await typeInto(assignDialog, 'ICD-10 codes', 'R05, J18.9');
    await typeInto(assignDialog, 'SNOMED codes', '267036007');
    await clickButton(assignDialog, 'Save assignment');
    await flush();
    await flush();

    const post = fixture.calls.find((call) => call.path === '/him/encounters/e1/coding' && call.options?.method === 'POST');
    expect(post).toBeDefined();
    expect(JSON.parse(String(post?.options?.body))).toEqual({
      icdCodes: ['R05', 'J18.9'],
      snomedCodes: ['267036007'],
    });
    expect(textIncludes(mounted.container, 'Coding assignment saved')).toBe(true);
    mounted.unmount();
  });

  it('shows the assignment error inside the assign modal', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/him/encounters/e1/coding' && options?.method === 'POST') {
        throw new Error('CODING_ALREADY_ASSIGNED');
      }
      return fixtures(path);
    });
    const mounted = mount(<CodingWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Assign coding');
    await flush();
    const assignDialog = dialog('Assign coding');
    await chooseOption(assignDialog, 'Encounter', 'e1');
    await typeInto(assignDialog, 'ICD-10 codes', 'R05');
    await clickButton(assignDialog, 'Save assignment');
    await flush();

    expect(textIncludes(assignDialog, 'CODING_ALREADY_ASSIGNED')).toBe(true);
    mounted.unmount();
  });

  it('raises a coder query and answers an open one', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/him/queries' && options?.method === 'POST') return { id: 'q3', status: 'OPEN' };
      if (path === '/him/queries/q1/answer' && options?.method === 'POST') return { id: 'q1', status: 'ANSWERED' };
      return fixtures(path);
    });
    const mounted = mount(<CodingWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Raise query');
    await flush();
    const queryDialog = dialog('Raise coder query');
    await chooseOption(queryDialog, 'Encounter', 'e1');
    await typeInto(queryDialog, 'Question', 'Was the chest X-ray abnormal?');
    await clickButton(queryDialog, 'Send query');
    await flush();
    await flush();
    const raised = fixture.calls.find((call) => call.path === '/him/queries' && call.options?.method === 'POST');
    expect(JSON.parse(String(raised?.options?.body))).toEqual({
      encounterId: 'e1',
      question: 'Was the chest X-ray abnormal?',
    });

    await clickButton(mounted.container, 'Answer');
    await flush();
    const answerDialog = dialog('Answer query');
    await typeInto(answerDialog, 'Answer', 'Yes, right lower lobe consolidation');
    await clickButton(answerDialog, 'Answer');
    await flush();
    await flush();
    const answered = fixture.calls.find((call) => call.path === '/him/queries/q1/answer');
    expect(JSON.parse(String(answered?.options?.body))).toEqual({
      answer: 'Yes, right lower lobe consolidation',
    });
    mounted.unmount();
  });
});
