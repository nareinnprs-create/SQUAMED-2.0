import { act, fireEvent, render, screen } from '@testing-library/react';
import '@testing-library/jest-dom/vitest';
import { describe, expect, it } from 'vitest';
import { Tabs, TabsContent, TabsList, TabsTrigger } from './Tabs';

function renderTabs() {
  return render(
    <Tabs defaultValue="overview">
      <TabsList>
        <TabsTrigger value="overview">Overview</TabsTrigger>
        <TabsTrigger value="labs">Labs</TabsTrigger>
        <TabsTrigger value="orders">Orders</TabsTrigger>
      </TabsList>
      <TabsContent value="overview">Overview panel</TabsContent>
      <TabsContent value="labs">Labs panel</TabsContent>
      <TabsContent value="orders">Orders panel</TabsContent>
    </Tabs>,
  );
}

describe('Tabs accessibility', () => {
  it('wires tablist, tabs and tabpanels with aria-selected and aria-controls', () => {
    renderTabs();
    expect(screen.getByRole('tablist')).toBeInTheDocument();
    const overview = screen.getByRole('tab', { name: 'Overview' });
    const labs = screen.getByRole('tab', { name: 'Labs' });
    expect(overview).toHaveAttribute('aria-selected', 'true');
    expect(labs).toHaveAttribute('aria-selected', 'false');
    expect(overview).toHaveAttribute('aria-controls', screen.getByRole('tabpanel', { name: 'Overview' }).id);
    expect(screen.getByRole('tabpanel', { name: 'Overview' })).toBeVisible();
    expect(screen.queryByRole('tabpanel', { name: 'Labs' })).not.toBeInTheDocument();
  });

  it('supports ArrowRight/ArrowLeft keyboard navigation', () => {
    renderTabs();
    const overview = screen.getByRole('tab', { name: 'Overview' });
    const labs = screen.getByRole('tab', { name: 'Labs' });
    const orders = screen.getByRole('tab', { name: 'Orders' });

    act(() => overview.focus());
    fireEvent.keyDown(overview, { key: 'ArrowRight' });
    expect(labs).toHaveFocus();
    expect(labs).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByRole('tabpanel', { name: 'Labs' })).toHaveTextContent('Labs panel');

    fireEvent.keyDown(labs, { key: 'ArrowRight' });
    expect(orders).toHaveFocus();
    expect(orders).toHaveAttribute('aria-selected', 'true');

    fireEvent.keyDown(orders, { key: 'ArrowLeft' });
    expect(labs).toHaveFocus();
    expect(labs).toHaveAttribute('aria-selected', 'true');
  });
});
