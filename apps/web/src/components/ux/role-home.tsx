'use client';

export interface RoleHomeWidgetCard {
  id?: string;
  widgetCode: string;
  label: string;
  routePath?: string | null;
}

export interface RoleHomePrimaryAction {
  label: string;
  href?: string;
  onClick?: () => void;
}

export interface RoleHomeProps {
  title: string;
  subtitle?: string | null;
  primaryAction?: RoleHomePrimaryAction | null;
  widgets: RoleHomeWidgetCard[];
}

export function RoleHome({ title, subtitle, primaryAction, widgets }: RoleHomeProps) {
  return (
    <section aria-label="Role home" style={{ display: 'grid', gap: 16 }}>
      <header style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
        <div>
          <h1 style={{ margin: 0, fontSize: 22, fontWeight: 600 }}>{title}</h1>
          {subtitle ? <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--sq-fg-muted)' }}>{subtitle}</p> : null}
        </div>
        {primaryAction ? (
          primaryAction.href ? (
            <a
              href={primaryAction.href}
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                padding: '8px 14px',
                borderRadius: 8,
                background: 'var(--sq-primary)',
                color: 'var(--sq-primary-fg)',
                fontSize: 13,
                fontWeight: 600,
                textDecoration: 'none',
              }}
            >
              {primaryAction.label}
            </a>
          ) : (
            <button
              type="button"
              onClick={primaryAction.onClick}
              style={{
                padding: '8px 14px',
                borderRadius: 8,
                border: 0,
                background: 'var(--sq-primary)',
                color: 'var(--sq-primary-fg)',
                fontSize: 13,
                fontWeight: 600,
                cursor: 'pointer',
              }}
            >
              {primaryAction.label}
            </button>
          )
        ) : null}
      </header>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 12 }}>
        {widgets.length === 0 ? (
          <p style={{ margin: 0, fontSize: 13, color: 'var(--sq-fg-muted)' }}>No widgets configured for this role.</p>
        ) : null}
        {widgets.map((widget) => (
          <article
            key={widget.widgetCode}
            style={{
              padding: 14,
              borderRadius: 10,
              border: '1px solid var(--sq-border)',
              background: 'var(--sq-surface)',
              display: 'grid',
              gap: 8,
            }}
          >
            <strong style={{ fontSize: 14 }}>{widget.label}</strong>
            {widget.routePath ? (
              <a href={widget.routePath} style={{ fontSize: 13, color: 'var(--sq-primary)', textDecoration: 'none' }}>
                Open {widget.label}
              </a>
            ) : null}
          </article>
        ))}
      </div>
    </section>
  );
}
