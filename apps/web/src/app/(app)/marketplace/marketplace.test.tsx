import { describe, expect, it } from 'vitest';
import {
  MarketplaceWorkspace,
  buildListingPayload,
  canInstall,
  compareVersions,
  listingBadge,
  newerPublishedListing,
  nextVersion,
  type InstallDto,
  type ListingDto,
} from './workspace';
import { clickButton, chooseOption, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const listing: ListingDto = {
  id: 'l-1',
  code: 'WARD-AGENT',
  name: 'Ward agent',
  listingType: 'AI_AGENT',
  developerId: 'dev-1',
  version: '1.0.0',
  status: 'PUBLISHED',
  securityGate: 'PASSED',
  certifiedAt: '2026-11-01T00:00:00Z',
  publishedAt: '2026-11-02T00:00:00Z',
  listingFee: 500,
  feeCurrency: 'USD',
};

const v2: ListingDto = { ...listing, id: 'l-v2', version: '2.0.0' };
const draft: ListingDto = { ...listing, id: 'l-2', code: 'DRAFT', name: 'Draft pack', status: 'IN_REVIEW' };

const install: InstallDto = {
  id: 'i-1',
  listingId: 'l-1',
  hospitalId: 'h-1',
  status: 'ACTIVE',
  feeCharged: 500,
  feeCurrency: 'USD',
  installedVersion: '1.0.0',
  revokedAt: null,
};

function dialog(title: string): HTMLElement {
  const found = Array.from(document.querySelectorAll<HTMLElement>('[role="dialog"]')).find((element) =>
    element.textContent?.includes(title),
  );
  if (!found) throw new Error(`No dialog titled "${title}"`);
  return found;
}

describe('buildListingPayload', () => {
  it('trims, defaults the version and uppercases the currency', () => {
    expect(
      buildListingPayload({
        code: ' WARD-AGENT ',
        name: ' Ward agent ',
        listingType: 'AI_AGENT',
        developerId: 'dev-1',
        version: '  ',
        fee: '500',
        currency: 'usd',
      }),
    ).toEqual({
      code: 'WARD-AGENT',
      name: 'Ward agent',
      listingType: 'AI_AGENT',
      developerId: 'dev-1',
      version: '1.0.0',
      listingFee: 500,
      feeCurrency: 'USD',
    });
  });

  it('sends a zero fee rather than NaN for a bad number', () => {
    const payload = buildListingPayload({
      code: 'C',
      name: 'N',
      listingType: 'AI_AGENT',
      developerId: 'd',
      version: '1',
      fee: 'not a number',
      currency: 'USD',
    });
    expect(payload.listingFee).toBe(0);
  });

  it('includes a linked agent code when present', () => {
    const payload = buildListingPayload({
      code: 'C',
      name: 'N',
      listingType: 'AI_AGENT',
      developerId: 'd',
      version: '1.0.0',
      fee: '0',
      currency: 'USD',
      linkedAgentCode: ' ward-watch ',
    });
    expect(payload.linkedAgentCode).toBe('ward-watch');
  });
});

describe('version helpers', () => {
  it('compares versions segment by segment', () => {
    expect(compareVersions('2.0.0', '1.9.9')).toBeGreaterThan(0);
    expect(compareVersions('1.0.0', '1.0.0')).toBe(0);
    expect(compareVersions('1.0', '1.0.1')).toBeLessThan(0);
  });

  it('suggests the next minor version', () => {
    expect(nextVersion('1.0.0')).toBe('1.1.0');
    expect(nextVersion('2.3.4')).toBe('2.4.0');
  });

  it('finds a newer published version of the same code only', () => {
    expect(newerPublishedListing([listing, v2], install)?.id).toBe('l-v2');
    expect(newerPublishedListing([listing], install)).toBeNull();
    const draftV2 = { ...v2, status: 'IN_REVIEW' };
    expect(newerPublishedListing([listing, draftV2], install)).toBeNull();
  });
});

describe('canInstall', () => {
  it('only publishes are installable', () => {
    expect(canInstall(listing)).toBe(true);
    expect(canInstall(draft)).toBe(false);
  });
});

describe('listingBadge', () => {
  it('maps the review states', () => {
    expect(listingBadge('PUBLISHED')).toEqual({ tone: 'success', label: 'Published' });
    expect(listingBadge('CERTIFIED')).toEqual({ tone: 'information', label: 'Certified' });
    expect(listingBadge('IN_REVIEW')).toEqual({ tone: 'warning', label: 'In review' });
    expect(listingBadge('REVOKED')).toEqual({ tone: 'critical', label: 'Revoked' });
  });
});

describe('MarketplaceWorkspace', () => {
  it('lists published and in-review listings, and disables install for the latter', async () => {
    const { apiFetch } = fixtureApi((path) => {
      if (path === '/marketplace/listings') return [listing, draft];
      if (path.startsWith('/marketplace/installs')) return [];
      if (path === '/developer/accounts') return [{ id: 'dev-1', name: 'Northwind', status: 'ACTIVE' }];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();

    expect(textIncludes(view.container, 'Ward agent')).toBe(true);
    expect(textIncludes(view.container, 'Draft pack')).toBe(true);
    expect(textIncludes(view.container, '500 USD')).toBe(true);
    const buttons = Array.from(view.container.querySelectorAll('button')).filter(
      (button) => button.textContent?.trim() === 'Install',
    ) as HTMLButtonElement[];
    expect(buttons).toHaveLength(2);
    expect(buttons[0].disabled).toBe(false);
    expect(buttons[1].disabled).toBe(true);
    view.unmount();
  });

  it('skips the developer-accounts call for seats without developer access', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/marketplace/listings') return [listing];
      if (path.startsWith('/marketplace/installs')) return [];
      if (path === '/developer/accounts') return [{ id: 'dev-1', name: 'Northwind', status: 'ACTIVE' }];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" canReadDevelopers={false} />);
    await flush();

    expect(textIncludes(view.container, 'Ward agent')).toBe(true);
    expect(calls.some((call) => call.path === '/developer/accounts')).toBe(false);
    view.unmount();
  });

  it('installs a published listing for the hospital and refreshes the installed list', async () => {
    let installed: InstallDto[] = [];
    const { apiFetch, calls } = fixtureApi((path, options) => {
      if (path === '/marketplace/listings') return [listing];
      if (path === '/marketplace/listings/l-1/install' && options?.method === 'POST') {
        installed = [{ ...install, listingId: 'l-1' }];
        return install;
      }
      if (path.startsWith('/marketplace/installs')) return installed;
      if (path === '/developer/accounts') return [];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();
    await clickButton(view.container, 'Install');
    await flush();
    await flush();

    const post = calls.find((call) => call.path === '/marketplace/listings/l-1/install');
    expect(post?.options?.method).toBe('POST');
    expect(JSON.parse(String(post?.options?.body))).toEqual({ hospitalId: 'h-1' });
    expect(textIncludes(view.container, 'Active')).toBe(true);
    expect(textIncludes(view.container, 'Listing installed')).toBe(true);
    view.unmount();
  });

  it('shows the fee charged and upgrades to the newer published version', async () => {
    let current: InstallDto = { ...install };
    const { apiFetch, calls } = fixtureApi((path, options) => {
      if (path === '/marketplace/listings') return [listing, v2];
      if (path.startsWith('/marketplace/installs') && options?.method === 'POST') {
        current = { ...current, listingId: 'l-v2', installedVersion: '2.0.0' };
        return current;
      }
      if (path.startsWith('/marketplace/installs')) return [current];
      if (path === '/developer/accounts') return [];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();
    expect(textIncludes(view.container, 'Installed')).toBe(true);
    expect(textIncludes(view.container, '500 USD')).toBe(true);

    await clickButton(view.container, 'Upgrade');
    await flush();
    await flush();
    const upgrade = calls.find((call) => call.path === '/marketplace/installs/i-1/upgrade');
    expect(upgrade?.options?.method).toBe('POST');
    expect(JSON.parse(String(upgrade?.options?.body))).toEqual({ listingId: 'l-v2', hospitalId: 'h-1' });
    expect(textIncludes(view.container, '2.0.0')).toBe(true);
    expect(textIncludes(view.container, 'Upgraded to 2.0.0')).toBe(true);
    view.unmount();
  });

  it('hides upgrade when no newer published version exists', async () => {
    const { apiFetch } = fixtureApi((path) => {
      if (path === '/marketplace/listings') return [listing];
      if (path.startsWith('/marketplace/installs')) return [install];
      if (path === '/developer/accounts') return [];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();
    expect(Array.from(view.container.querySelectorAll('button')).some((button) => button.textContent?.trim() === 'Upgrade')).toBe(false);
    view.unmount();
  });

  it('shows clear guidance when no hospital is selected', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/marketplace/listings') return [listing];
      if (path === '/developer/accounts') return [];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="" />);
    await flush();
    expect(textIncludes(view.container, 'Select a hospital in the header')).toBe(true);
    expect(calls.some((call) => call.path.startsWith('/marketplace/installs'))).toBe(false);
    view.unmount();
  });

  it('submits a listing with the parsed payload', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/marketplace/listings') return [];
      if (path.startsWith('/marketplace/installs')) return [];
      if (path === '/developer/accounts') return [{ id: 'dev-1', name: 'Northwind', status: 'ACTIVE' }];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();

    await clickButton(view.container, 'Submit listing');
    await flush();
    const modal = dialog('Submit a listing');
    await typeInto(modal, 'Code', 'NEW-PACK');
    await typeInto(modal, 'Name', 'New pack');
    await chooseOption(modal, 'Developer', 'dev-1');
    await typeInto(modal, 'Listing fee', '250');
    await clickButton(modal, 'Submit');
    await flush();

    const post = calls.find((call) => call.path === '/marketplace/listings' && call.options?.method === 'POST');
    const body = JSON.parse(String(post?.options?.body));
    expect(body.code).toBe('NEW-PACK');
    expect(body.developerId).toBe('dev-1');
    expect(body.listingFee).toBe(250);
    expect(body.listingType).toBe('AI_AGENT');
    view.unmount();
  });

  it('shows a submit error inside the modal', async () => {
    const { apiFetch } = fixtureApi((path, options) => {
      if (path === '/marketplace/listings' && options?.method === 'POST') {
        throw new Error('LISTING_VERSION_EXISTS');
      }
      if (path === '/marketplace/listings') return [];
      if (path.startsWith('/marketplace/installs')) return [];
      if (path === '/developer/accounts') return [{ id: 'dev-1', name: 'Northwind', status: 'ACTIVE' }];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();

    await clickButton(view.container, 'Submit listing');
    await flush();
    const modal = dialog('Submit a listing');
    await typeInto(modal, 'Code', 'WARD-AGENT');
    await typeInto(modal, 'Name', 'Ward agent');
    await chooseOption(modal, 'Developer', 'dev-1');
    await clickButton(modal, 'Submit');
    await flush();
    expect(textIncludes(modal, 'LISTING_VERSION_EXISTS')).toBe(true);
    view.unmount();
  });

  it('runs review, certification, publish, then starts a new version', async () => {
    let status = 'IN_REVIEW';
    let securityGate = 'PENDING';
    const { apiFetch, calls } = fixtureApi((path, options) => {
      if (path === '/marketplace/listings' && options?.method === 'POST') return listing;
      if (path === '/marketplace/listings') return [{ ...listing, status, securityGate }];
      if (path.startsWith('/marketplace/installs')) return [];
      if (path === '/developer/accounts') return [{ id: 'dev-1', name: 'Northwind', status: 'ACTIVE' }];
      if (path === '/marketplace/listings/l-1/security-gate' && options?.method === 'POST') {
        securityGate = 'PASSED';
        return { ...listing, securityGate };
      }
      if (path === '/marketplace/listings/l-1/certification' && options?.method === 'POST') return { status: 'PASSED' };
      if (path === '/marketplace/listings/l-1/certify' && options?.method === 'POST') {
        status = 'CERTIFIED';
        return { ...listing, status };
      }
      if (path === '/marketplace/listings/l-1/publish' && options?.method === 'POST') {
        status = 'PUBLISHED';
        return { ...listing, status };
      }
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();

    await clickButton(view.container, 'Security gate');
    await flush();
    const gateDialog = dialog('Record security gate');
    await typeInto(gateDialog, 'Notes', 'scan clean');
    await clickButton(gateDialog, 'Save gate');
    await flush();
    await flush();
    const gateCall = calls.find((call) => call.path === '/marketplace/listings/l-1/security-gate');
    expect(JSON.parse(String(gateCall?.options?.body))).toEqual({ passed: true, notes: 'scan clean' });

    await clickButton(view.container, 'Certify');
    await flush();
    const certifyDialog = dialog('Certify listing version');
    await clickButton(certifyDialog, 'Certify');
    await flush();
    await flush();
    const certificationCall = calls.find((call) => call.path === '/marketplace/listings/l-1/certification');
    expect(JSON.parse(String(certificationCall?.options?.body)).results).toEqual({
      security_review: true,
      eval_passed: true,
      docs_complete: true,
      support_contact: true,
    });
    expect(calls.some((call) => call.path === '/marketplace/listings/l-1/certify')).toBe(true);

    await clickButton(view.container, 'Publish');
    await flush();
    await flush();
    expect(calls.some((call) => call.path === '/marketplace/listings/l-1/publish')).toBe(true);

    await clickButton(view.container, 'New version');
    await flush();
    const versionDialog = dialog('Submit a listing');
    expect((versionDialog.querySelector('input[id]') as HTMLInputElement | null) !== null).toBe(true);
    await clickButton(versionDialog, 'Submit');
    await flush();
    const submitted = calls.filter((call) => call.path === '/marketplace/listings' && call.options?.method === 'POST');
    const body = JSON.parse(String(submitted[submitted.length - 1]?.options?.body));
    expect(body.code).toBe('WARD-AGENT');
    expect(body.version).toBe('1.1.0');
    expect(body.developerId).toBe('dev-1');
    view.unmount();
  });
});
