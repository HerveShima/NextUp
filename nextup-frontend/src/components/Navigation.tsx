import type { ReactNode } from 'react'
import { NextUpLogo } from './NextUpLogo'

export type Screen = 'home' | 'courts' | 'games' | 'queue' | 'create' | 'profile'

const items: Array<{ id: Screen; label: string; icon: ReactNode }> = [
  { id: 'home', label: 'Overview', icon: <HomeGlyph /> },
  { id: 'courts', label: 'Courts', icon: <CourtGlyph /> },
  { id: 'games', label: 'Games', icon: <BallGlyph /> },
  { id: 'queue', label: 'Court queue', icon: <QueueGlyph /> },
]

export function Navigation({ screen, onNavigate, queueCount = 0 }: { screen: Screen; onNavigate: (screen: Screen) => void; queueCount?: number }) {
  return <>
    <aside className="sidebar">
      <NextUpLogo />
      <div className="side-label">YOUR SPACE</div>
      <nav className="side-nav" aria-label="Main navigation">
        {items.map(item => <button key={item.id} className={`nav-item ${screen === item.id ? 'active' : ''}`} onClick={() => onNavigate(item.id)} aria-current={screen === item.id ? 'page' : undefined}>
          <span className="nav-icon">{item.icon}</span><span>{item.label}</span>{item.id === 'queue' && queueCount > 0 && <span className="nav-count">{queueCount}</span>}
        </button>)}
      </nav>
      <div className="sidebar-bottom"><div className="campus-note"><span className="campus-spark">✳</span><p><strong>Made for the community.</strong><br />Play your way, together.</p></div></div>
    </aside>
    <nav className="mobile-nav" aria-label="Main navigation">
      {items.map(item => <button key={item.id} className={`mobile-nav-item ${screen === item.id ? 'active' : ''}`} onClick={() => onNavigate(item.id)} aria-current={screen === item.id ? 'page' : undefined}>
        <span>{item.icon}</span><small>{item.label === 'Overview' ? 'Home' : item.label === 'Court queue' ? 'Court line' : item.label}</small>
        {item.id === 'queue' && queueCount > 0 && <i className="mobile-count" />}
      </button>)}
    </nav>
  </>
}

function HomeGlyph() { return <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m3 10 9-7 9 7v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1z" /></svg> }
function CourtGlyph() { return <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="4" width="18" height="16" rx="2" /><path d="M12 4v16M3 12h18M7 4v4h2M15 16h2v4" /></svg> }
function BallGlyph() { return <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9" /><path d="M12 3v18M3 12h18M5.6 5.6l12.8 12.8M18.4 5.6 5.6 18.4" /></svg> }
function QueueGlyph() { return <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 6h16M4 12h16M4 18h10" /><circle cx="19" cy="18" r="3" /><path d="M19 16.5V18l1 1" /></svg> }
