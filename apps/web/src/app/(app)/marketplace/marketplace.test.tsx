import { describe, expect, it } from 'vitest';
import { MarketplaceWorkspace, buildListingPayload, canInstall, listingBadge, type InstallDto, type ListingDto } from './workspace';
import { clickButton, chooseOption, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const listing: ListingDto = {
  id: 'l-1',
  code: 'WARD-AGENT',
  name: 'Ward agent',
  listingType: 'AI_AGENT',
  version: '1.0.0',
  status: 'PUBLISHED',
  securityGate: 'PASSED',
  certifiedAt: '2026-11-01T00:00:00Z',
  publishedAt: '2026-11-02T00:00:00Z',
  listingFee: 500,
  feeCurrency: 'USD',
};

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

  it('installs a published listing for the hospital', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/marketplace/listings') return [listing];
      if (path.startsWith('/marketplace/installs')) return [];
      if (path === '/developer/accounts') return [];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();
    await clickButton(view.container, 'Install');
    await flush();

    const post = calls.find((call) => call.path === '/marketplace/listings/l-1/install');
    expect(post?.options?.method).toBe('POST');
    expect(JSON.parse(String(post?.options?.body))).toEqual({ hospitalId: 'h-1' });
    view.unmount();
  });

  it('shows the fee charged and upgrades an active install', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/marketplace/listings') return [listing];
      if (path.startsWith('/marketplace/installs')) return [install];
      if (path === '/developer/accounts') return [];
      return null;
    });
    const view = mount(<MarketplaceWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();
    expect(textIncludes(view.container, 'Installed')).toBe(true);
    expect(textIncludes(view.container, '500 USD')).toBe(true);

    await clickButton(view.container, 'Upgrade');
    await flush();
    expect(calls.some((call) => call.path === '/marketplace/installs/i-1/upgrade')).toBe(true);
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
});
