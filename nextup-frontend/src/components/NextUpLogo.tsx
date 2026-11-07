export function NextUpLogo({ tone = 'dark', className = '' }: { tone?: 'dark' | 'light'; className?: string }) {
  return <div className={`brand ${tone === 'light' ? 'brand-light' : ''} ${className}`} role="img" aria-label="NextUp">
    <span className="brand-mark" aria-hidden="true">
      <svg viewBox="0 0 48 48" fill="none">
        <rect x="1" y="1" width="46" height="46" rx="16" fill="#1C4638" />
        <path d="M9.5 34V14c0-.9 1.1-1.3 1.7-.6L26 31.2V14" stroke="#F8FAF4" strokeWidth="3.2" strokeLinecap="round" strokeLinejoin="round" />
        <path d="M26 14v11.5c0 7 3.5 10.5 8 10.5s8-3.5 8-10.5V19" stroke="#D7EF86" strokeWidth="3.2" strokeLinecap="round" strokeLinejoin="round" />
        <path d="m37.5 16.5 4.5-4.5 4.5 4.5" stroke="#F0785B" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" />
        <path d="M8.5 39.5h12" stroke="#D7EF86" strokeWidth="1.5" strokeLinecap="round" opacity=".75" />
      </svg>
    </span>
    <span className="brand-word"><span className="brand-next">next</span><span className="brand-up">up</span></span>
  </div>
}
