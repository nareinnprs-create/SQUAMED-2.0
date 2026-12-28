'use client';

import { useState } from 'react';
import { t } from '@squamed/ui';
import { GroupedNav, type GroupedNavGroup } from '@/components/ux/grouped-nav';

export interface GroupedNavPanelItem {
  id: string;
  label: string;
  href?: string;
  section?: string;
}

/** Collapsible directory of the primary modules the role can reach, grouped by section. */
export function GroupedNavPanel({
  items,
  activeHref,
}: {
  items: readonly GroupedNavPanelItem[];
  activeHref?: string;
}) {
  const [open, setOpen] = useState(false);
  const links = items.filter((item): item is GroupedNavPanelItem & { href: string } => Boolean(item.href));
  const bySection = new Map<string, GroupedNavGroup>();
  for (const item of links) {
    const label = item.section?.trim() || t('Modules');
    const existing = bySection.get(label);
    if (existing) {
      existing.items.push({ moduleId: item.id, label: item.label, href: item.href });
    } else {
      bySection.set(label, {
        groupCode: `section-${bySection.size}`,
        label,
        items: [{ moduleId: item.id, label: item.label, href: item.href }],
      });
    }
  }
  const groups = [...bySection.values()];

  return (
    <section aria-label={t('All modules')} style={{ marginBottom: 12 }}>
      <button
        type="button"
        aria-expanded={open}
        aria-controls="shell-all-modules"
        onClick={() => setOpen((value) => !value)}
        style={{
          padding: '6px 10px',
          borderRadius: 6,
          border: '1px solid var(--sq-border)',
          background: 'var(--sq-surface)',
          color: 'var(--sq-fg)',
          fontSize: 13,
          cursor: 'pointer',
        }}
      >
        {t('All modules')}
      </button>
      {open ? (
        <div
          id="shell-all-modules"
          style={{
            marginTop: 8,
            padding: 10,
            maxHeight: 320,
            overflow: 'auto',
            borderRadius: 8,
            border: '1px solid var(--sq-border)',
            background: 'var(--sq-surface)',
          }}
        >
          <GroupedNav groups={groups} activeHref={activeHref} />
        </div>
      ) : null}
    </section>
  );
}
