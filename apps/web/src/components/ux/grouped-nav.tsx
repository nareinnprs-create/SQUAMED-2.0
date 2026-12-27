'use client';

import { useState } from 'react';

export interface GroupedNavItem {
  id?: string;
  moduleId: string;
  label: string;
  href: string;
}

export interface GroupedNavGroup {
  groupCode: string;
  label: string;
  items: GroupedNavItem[];
}

export interface GroupedNavFavorite {
  moduleId: string;
  label?: string;
  href: string;
}

export interface GroupedNavRecent {
  moduleId: string;
  label?: string;
  href: string;
}

export interface GroupedNavProps {
  groups: GroupedNavGroup[];
  favorites?: GroupedNavFavorite[];
  recents?: GroupedNavRecent[];
  activeHref?: string;
  favoriteModuleIds?: string[];
  onToggleFavorite?: (item: GroupedNavItem) => void;
}

function navLinkStyle(active: boolean) {
  return {
    display: 'block',
    padding: '6px 10px',
    borderRadius: 6,
    fontSize: 13,
    textDecoration: 'none',
    color: 'var(--sq-fg)',
    background: active ? 'var(--sq-primary-soft)' : 'transparent',
    fontWeight: active ? 600 : 400,
  } as const;
}

export function GroupedNav({
  groups,
  favorites = [],
  recents = [],
  activeHref,
  favoriteModuleIds = [],
  onToggleFavorite,
}: GroupedNavProps) {
  const [collapsed, setCollapsed] = useState<Record<string, boolean>>({});

  function toggle(groupCode: string) {
    setCollapsed((current) => ({ ...current, [groupCode]: !current[groupCode] }));
  }

  return (
    <nav aria-label="Grouped navigation" style={{ display: 'grid', gap: 14 }}>
      {favorites.length > 0 ? (
        <section aria-label="Favorites">
          <h3 style={{ margin: '0 0 6px', fontSize: 12, textTransform: 'uppercase', color: 'var(--sq-fg-muted)' }}>Favorites</h3>
          <ul style={{ listStyle: 'none', margin: 0, padding: 0, display: 'grid', gap: 2 }}>
            {favorites.map((item) => (
              <li key={`fav-${item.moduleId}`}>
                <a href={item.href} aria-current={activeHref === item.href ? 'page' : undefined} style={navLinkStyle(activeHref === item.href)}>
                  {item.label ?? item.moduleId}
                </a>
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {recents.length > 0 ? (
        <section aria-label="Recents">
          <h3 style={{ margin: '0 0 6px', fontSize: 12, textTransform: 'uppercase', color: 'var(--sq-fg-muted)' }}>Recents</h3>
          <ul style={{ listStyle: 'none', margin: 0, padding: 0, display: 'grid', gap: 2 }}>
            {recents.map((item) => (
              <li key={`recent-${item.moduleId}`}>
                <a href={item.href} aria-current={activeHref === item.href ? 'page' : undefined} style={navLinkStyle(activeHref === item.href)}>
                  {item.label ?? item.moduleId}
                </a>
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {groups.map((group) => {
        const isCollapsed = collapsed[group.groupCode] ?? false;
        const panelId = `ux-nav-group-${group.groupCode}`;
        return (
          <section key={group.groupCode} aria-label={group.label}>
            <button
              type="button"
              aria-expanded={!isCollapsed}
              aria-controls={panelId}
              onClick={() => toggle(group.groupCode)}
              style={{
                display: 'flex',
                width: '100%',
                alignItems: 'center',
                justifyContent: 'space-between',
                padding: '6px 8px',
                border: 0,
                borderRadius: 6,
                background: 'transparent',
                cursor: 'pointer',
                fontSize: 13,
                fontWeight: 600,
                color: 'var(--sq-fg)',
              }}
            >
              <span>{group.label}</span>
              <span aria-hidden="true">{isCollapsed ? '+' : '-'}</span>
            </button>
            {!isCollapsed ? (
              <ul id={panelId} style={{ listStyle: 'none', margin: 0, padding: '2px 0 0 6px', display: 'grid', gap: 2 }}>
                {group.items.map((item) => {
                  const isFavorite = favoriteModuleIds.includes(item.moduleId);
                  return (
                    <li key={item.moduleId} style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
                      <a href={item.href} aria-current={activeHref === item.href ? 'page' : undefined} style={{ ...navLinkStyle(activeHref === item.href), flex: 1 }}>
                        {item.label}
                      </a>
                      {onToggleFavorite ? (
                        <button
                          type="button"
                          aria-label={`${isFavorite ? 'Remove favorite' : 'Add favorite'} ${item.label}`}
                          aria-pressed={isFavorite}
                          onClick={() => onToggleFavorite(item)}
                          style={{ border: 0, background: 'transparent', cursor: 'pointer', fontSize: 14 }}
                        >
                          {isFavorite ? '★' : '☆'}
                        </button>
                      ) : null}
                    </li>
                  );
                })}
              </ul>
            ) : null}
          </section>
        );
      })}
    </nav>
  );
}
