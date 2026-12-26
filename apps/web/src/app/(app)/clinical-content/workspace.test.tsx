import { describe, expect, it } from 'vitest';
import { ClinicalContentWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/clinical-content/guidelines' && method === 'GET') {
    return [
      {
        id: 'gl1',
        guidelineCode: 'GL-SEPSIS-01',
        title: 'Sepsis antimicrobial guideline',
        sourceAuthority: 'WHO',
        specialty: 'Critical Care',
        languageCode: 'en',
        summary: 'Empiric therapy within one hour',
        status: 'DRAFT',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/clinical-content/guidelines' && method === 'POST') return { id: 'gl2' };
  if (path === '/clinical-content/guidelines/gl1/status') return { id: 'gl1', status: 'ACTIVE' };
  if (path === '/clinical-content/order-packs') return [];
  if (path === '/clinical-content/order-pack-items') return [];
  if (path === '/clinical-content/note-templates') return [];
  if (path === '/clinical-content/discharge-templates') return [];
  if (path === '/clinical-content/education-assets') {
    return [
      {
        id: 'ea1',
        assetCode: 'EDU-DM-01',
        title: 'Diabetes foot care',
        languageCode: 'en',
        content: 'Check feet daily',
        status: 'PUBLISHED',
      },
    ];
  }
  if (path === '/clinical-content/translations') return [];
  if (path === '/clinical-content/approvals') {
    return [
      {
        id: 'ap1',
        contentType: 'GUIDELINE',
        contentCode: 'GL-SEPSIS-01',
        version: '1',
        status: 'PENDING',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/clinical-content/approvals/ap1/status') return { id: 'ap1', status: 'APPROVED' };
  if (path === '/clinical-content/summary') {
    return {
      activeGuidelines: 1,
      activeOrderPacks: 2,
      activePackItems: 3,
      activeNoteTemplates: 1,
      activeDischargeTemplates: 1,
      publishedEducationAssets: 2,
      activeTranslations: 4,
      pendingApprovals: 1,
    };
  }
  return {};
}

describe('ClinicalContentWorkspace', () => {
  it('renders summary, guidelines and approvals tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ClinicalContentWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Clinical Content Library')).toBe(true);
    expect(textIncludes(mounted.container, 'Active guidelines')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending approvals')).toBe(true);
    expect(textIncludes(mounted.container, 'Sepsis antimicrobial guideline')).toBe(true);

    await clickButton(mounted.container, 'Approvals');
    await flush();
    expect(textIncludes(mounted.container, 'GL-SEPSIS-01')).toBe(true);
    expect(textIncludes(mounted.container, 'PENDING')).toBe(true);

    await clickButton(mounted.container, 'Approve content');
    await flush();
    const call = fixture.calls.find((c) => c.path === '/clinical-content/approvals/ap1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'APPROVED' });
    mounted.unmount();
  });

  it('creates a guideline and activates an existing one', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ClinicalContentWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Guideline code', 'GL-AKI-02');
    await typeInto(mounted.container, 'Guideline title', 'AKI fluid management');
    await typeInto(mounted.container, 'Source authority', 'KDIGO');
    await typeInto(mounted.container, 'Guideline specialty', 'Nephrology');
    await clickButton(mounted.container, 'Create guideline');
    await flush();

    const post = fixture.calls.find((c) => c.path === '/clinical-content/guidelines' && c.options?.method === 'POST');
    expect(post).toBeTruthy();
    expect(JSON.parse(String(post?.options?.body))).toMatchObject({
      guidelineCode: 'GL-AKI-02',
      title: 'AKI fluid management',
      sourceAuthority: 'KDIGO',
      specialty: 'Nephrology',
      languageCode: 'en',
    });

    await clickButton(mounted.container, 'Activate guideline');
    await flush();
    const patch = fixture.calls.find((c) => c.path === '/clinical-content/guidelines/gl1/status' && c.options?.method === 'PATCH');
    expect(patch).toBeTruthy();
    expect(JSON.parse(String(patch?.options?.body))).toMatchObject({ status: 'ACTIVE' });
    mounted.unmount();
  });
});
