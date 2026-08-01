export function SkillChips({ skills = [], variant = 'default', max = 24 }) {
  if (!skills?.length) {
    return <span className="text-sm text-navy-400">None detected</span>;
  }

  const styles = {
    default: 'bg-navy-100 text-navy-700',
    matched: 'bg-success-soft text-success-text',
    missing: 'bg-danger-soft text-danger-text',
    related: 'bg-accent-soft text-accent',
  };

  const shown = skills.slice(0, max);
  const remaining = skills.length - shown.length;

  return (
    <div className="flex flex-wrap gap-1.5">
      {shown.map((skill) => (
        <span
          key={skill}
          className={`rounded px-2 py-0.5 font-mono text-2xs font-medium ${styles[variant] || styles.default}`}
        >
          {skill}
        </span>
      ))}
      {remaining > 0 && (
        <span className="rounded bg-navy-50 px-2 py-0.5 text-2xs font-medium text-navy-500">
          +{remaining} more
        </span>
      )}
    </div>
  );
}

export function ScoreMeter({ score, matchScore, size = 'md' }) {
  const pct =
    typeof matchScore === 'number'
      ? Math.round(matchScore)
      : Math.round((score || 0) * 100);
  const tone =
    pct >= 70 ? 'text-success-text' : pct >= 40 ? 'text-warning-text' : 'text-navy-500';
  const bar =
    pct >= 70 ? 'bg-success' : pct >= 40 ? 'bg-warning' : 'bg-navy-400';

  if (size === 'lg') {
    return (
      <div className="min-w-[7rem] text-center">
        <p className={`text-4xl font-bold tabular-nums tracking-tight ${tone}`}>
          {pct}
          <span className="text-xl font-semibold text-navy-400">/100</span>
        </p>
        <p className="mt-1 text-2xs font-semibold uppercase tracking-[0.08em] text-navy-400">
          Match score
        </p>
        <div className="mt-3 h-1.5 overflow-hidden rounded-full bg-navy-100">
          <div className={`h-full rounded-full ${bar}`} style={{ width: `${pct}%` }} />
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-w-[5.5rem] flex-col items-end">
      <span className={`text-lg font-bold tabular-nums ${tone}`}>{pct}/100</span>
      <div className="mt-1 h-1 w-16 overflow-hidden rounded-full bg-navy-100">
        <div className={`h-full rounded-full ${bar}`} style={{ width: `${pct}%` }} />
      </div>
    </div>
  );
}

export function PageHeader({ eyebrow, title, subtitle, actions }) {
  return (
    <div className="mb-6 flex flex-wrap items-start justify-between gap-4">
      <div className="max-w-3xl">
        {eyebrow && (
          <p className="mb-1 text-2xs font-semibold uppercase tracking-[0.08em] text-navy-400">
            {eyebrow}
          </p>
        )}
        <h1 className="text-2xl font-semibold tracking-tight text-navy-950">{title}</h1>
        {subtitle && <p className="mt-1.5 text-sm leading-relaxed text-navy-500">{subtitle}</p>}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
    </div>
  );
}

export function Alert({ type = 'error', title, children }) {
  const styles = {
    error: 'border-danger/25 bg-danger-soft text-danger-text',
    success: 'border-success/25 bg-success-soft text-success-text',
    info: 'border-accent/25 bg-accent-soft text-accent',
    warning: 'border-warning/25 bg-warning-soft text-warning-text',
  };

  return (
    <div className={`rounded border px-4 py-3 text-sm ${styles[type]}`} role="alert">
      {title && <p className="font-semibold">{title}</p>}
      <div className={title ? 'mt-0.5' : ''}>{children}</div>
    </div>
  );
}

export function Field({ label, hint, error, children, className = '' }) {
  return (
    <label className={`block ${className}`}>
      <span className="label-text">{label}</span>
      {children}
      {hint && !error && <span className="mt-1 block text-xs text-navy-400">{hint}</span>}
      {error && <span className="mt-1 block text-xs text-danger">{error}</span>}
    </label>
  );
}

export function inputClass(hasError) {
  return `field-input ${hasError ? 'field-input-error' : ''}`;
}

export function EmptyState({ title, description, action }) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-16 text-center">
      <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-navy-100 text-navy-500">
        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" aria-hidden="true">
          <path
            d="M4 7h16M4 12h10M4 17h7"
            stroke="currentColor"
            strokeWidth="1.75"
            strokeLinecap="round"
          />
        </svg>
      </div>
      <h3 className="text-base font-semibold text-navy-900">{title}</h3>
      {description && <p className="mt-1 max-w-sm text-sm text-navy-500">{description}</p>}
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}

export function LoadingBlock({ label = 'Loading…' }) {
  return (
    <div className="flex items-center gap-3 px-1 py-10 text-sm text-navy-500">
      <span className="h-4 w-4 animate-spin rounded-full border-2 border-navy-200 border-t-accent" />
      {label}
    </div>
  );
}

export function StatTile({ label, value, hint }) {
  return (
    <div className="panel p-5">
      <p className="text-2xs font-semibold uppercase tracking-[0.06em] text-navy-400">{label}</p>
      <p className="mt-2 text-3xl font-semibold tabular-nums tracking-tight text-navy-950">{value}</p>
      {hint && <p className="mt-1 text-xs text-navy-400">{hint}</p>}
    </div>
  );
}

export function HorizontalBars({ items = [], emptyLabel = 'No data yet' }) {
  if (!items.length) {
    return <p className="text-sm text-navy-400">{emptyLabel}</p>;
  }

  const max = Math.max(...items.map((i) => i.count), 1);

  return (
    <ul className="space-y-3">
      {items.map((item) => (
        <li key={item.skill}>
          <div className="mb-1 flex items-center justify-between gap-3 text-sm">
            <span className="font-mono text-xs text-navy-800">{item.skill}</span>
            <span className="tabular-nums text-xs text-navy-400">{item.count}</span>
          </div>
          <div className="h-2 overflow-hidden rounded-full bg-navy-100">
            <div
              className="h-full rounded-full bg-accent transition-all duration-500"
              style={{ width: `${Math.max(6, (item.count / max) * 100)}%` }}
            />
          </div>
        </li>
      ))}
    </ul>
  );
}

export function Tabs({ tabs, active, onChange }) {
  return (
    <div className="flex gap-1 border-b border-surface-border">
      {tabs.map((tab) => (
        <button
          key={tab.id}
          type="button"
          onClick={() => onChange(tab.id)}
          className={`-mb-px border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
            active === tab.id
              ? 'border-accent text-accent'
              : 'border-transparent text-navy-500 hover:text-navy-800'
          }`}
        >
          {tab.label}
        </button>
      ))}
    </div>
  );
}

export function Modal({ open, title, onClose, children, wide }) {
  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <button
        type="button"
        className="absolute inset-0 bg-navy-950/50"
        aria-label="Close dialog"
        onClick={onClose}
      />
      <div
        className={`relative z-10 max-h-[90vh] w-full overflow-hidden rounded-md border border-surface-border bg-white shadow-elevated ${
          wide ? 'max-w-3xl' : 'max-w-lg'
        }`}
        role="dialog"
        aria-modal="true"
      >
        <div className="flex items-center justify-between border-b border-surface-border px-5 py-4">
          <h2 className="text-base font-semibold text-navy-950">{title}</h2>
          <button type="button" onClick={onClose} className="btn-ghost px-2 py-1 text-navy-500">
            Close
          </button>
        </div>
        <div className="max-h-[calc(90vh-4rem)] overflow-y-auto p-5">{children}</div>
      </div>
    </div>
  );
}
