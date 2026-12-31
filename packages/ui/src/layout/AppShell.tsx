import { useEffect, useState, type ReactNode } from 'react';
import { cn } from '../lib/cn';
import { Topbar } from '../primitives/Topbar';
import { Sidebar, type SidebarItem } from '../primitives/Sidebar';

export interface AppShellProps {
  children: ReactNode;
  navItems?: SidebarItem[];
  activeNavId?: string;
  onNavChange?: (id: string) => void;
  topbar?: {
    title?: ReactNode;
    leftSlot?: ReactNode;
    centerSlot?: ReactNode;
    rightSlot?: ReactNode;
    onMenuClick?: () => void;
  };
  sidebarContent?: ReactNode;
  rightPanel?: ReactNode;
  sidebarCollapsed?: boolean;
  defaultSidebarCollapsed?: boolean;
  onSidebarCollapsedChange?: (collapsed: boolean) => void;
  className?: string;
}

export function AppShell({
  children,
  navItems,
  activeNavId,
  onNavChange,
  topbar,
  sidebarContent,
  rightPanel,
  sidebarCollapsed,
  defaultSidebarCollapsed = false,
  onSidebarCollapsedChange,
  className,
}: AppShellProps) {
  const [internalCollapsed, setInternalCollapsed] = useState(defaultSidebarCollapsed);
  const [mobileOpen, setMobileOpen] = useState(false);
  const collapsed = sidebarCollapsed ?? internalCollapsed;
  const setCollapsed = (next: boolean) => {
    setInternalCollapsed(next);
    onSidebarCollapsedChange?.(next);
  };

  useEffect(() => {
    if (!mobileOpen) return;
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setMobileOpen(false);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [mobileOpen]);

  const handleMenuClick =
    topbar?.onMenuClick ??
    (() => {
      // Below 1024px the sidebar is an off-canvas drawer; the menu button opens it instead of
      // collapsing to the icon rail.
      if (typeof window !== 'undefined' && window.matchMedia?.('(max-width: 1024px)').matches) {
        setMobileOpen((open) => !open);
      } else {
        setCollapsed(!collapsed);
      }
    });

  return (
    <div
      className={cn('sq-app-shell', mobileOpen && 'sq-sidebar-open', className)}
      style={{ display: 'flex', flexDirection: 'column', height: '100vh', background: 'var(--sq-bg)', color: 'var(--sq-fg)' }}
    >
      <Topbar
        title={topbar?.title}
        leftSlot={topbar?.leftSlot}
        centerSlot={topbar?.centerSlot}
        rightSlot={topbar?.rightSlot}
        onMenuClick={handleMenuClick}
      />
      <div style={{ display: 'flex', flex: 1, minHeight: 0 }}>
        <div className="sq-app-shell-sidebar"
          style={{
            width: collapsed ? 56 : 240,
            transition: 'width 200ms cubic-bezier(0.4, 0, 0.2, 1)',
            flexShrink: 0,
            background: 'var(--sq-surface)',
            borderInlineEnd: '1px solid var(--sq-border)',
            overflow: 'hidden',
          }}
        >
          {sidebarContent ?? (
            <Sidebar
              items={navItems ?? []}
              activeId={activeNavId}
              onActiveChange={(id) => {
                setMobileOpen(false);
                onNavChange?.(id);
              }}
              collapsed={mobileOpen ? false : collapsed}
              onCollapsedChange={setCollapsed}
            />
          )}
        </div>
        {mobileOpen ? (
          <div
            aria-hidden="true"
            className="sq-sidebar-backdrop"
            onClick={() => setMobileOpen(false)}
          />
        ) : null}
        <main className="sq-app-shell-main" style={{ flex: 1, minWidth: 0, overflow: 'auto' }}>{children}</main>
        {rightPanel ? (
          <div style={{ width: 320, flexShrink: 0, overflow: 'auto' }}>{rightPanel}</div>
        ) : null}
      </div>
    </div>
  );
}