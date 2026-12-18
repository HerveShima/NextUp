import { useState, type FormEvent } from 'react'
import type { User } from '../types'

const options = ['Basketball', 'Football', 'Soccer', 'Volleyball', 'Tennis', 'Badminton']
const levels = [
  { value: 'new_to_this', label: 'New to it' },
  { value: 'casual', label: 'Casual' },
  { value: 'intermediate', label: 'Intermediate' },
  { value: 'competitive', label: 'Competitive' },
]

export function ProfileForm({ user, busy, onSave, onCancel, onSignOut, signOutLabel = 'Sign out' }: {
  user: User
  busy: boolean
  onSave: (profile: Pick<User, 'displayName' | 'year' | 'sports'>) => void
  onCancel: () => void
  onSignOut: () => void
  signOutLabel?: string
}) {
  const [displayName, setDisplayName] = useState(user.displayName ?? '')
  const [year, setYear] = useState(user.year ?? '')
  const [sports, setSports] = useState(user.sports ?? [])

  function toggleSport(sport: string) {
    setSports(current => current.some(item => item.sport.toLowerCase() === sport.toLowerCase())
      ? current.filter(item => item.sport.toLowerCase() !== sport.toLowerCase())
      : [...current, { sport, comfortLevel: 'casual', openToLearning: false }])
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    onSave({ displayName: displayName.trim(), year: year || undefined, sports })
  }

  return <section className="profile-layout">
    <div className="profile-intro"><span className="eyebrow">MAKE IT YOURS</span><h1>Your profile</h1><p>Choose how you show up to your campus crew. Your school email stays private.</p></div>
    <form className="form-card profile-form" onSubmit={submit}>
      <div className="form-card-heading"><div><span className="card-kicker">ABOUT YOU</span><h3>Player details</h3></div><span className="profile-avatar profile-avatar-large">{(displayName || user.email).charAt(0).toUpperCase()}</span></div>
      <div className="field"><label htmlFor="profile-name">Name shown to other players</label><input id="profile-name" value={displayName} maxLength={32} onChange={event => setDisplayName(event.target.value)} placeholder="Choose a nickname" required /></div>
      <div className="field"><label htmlFor="profile-year">Year <span className="optional">Optional</span></label><select id="profile-year" value={year} onChange={event => setYear(event.target.value)}><option value="">Skip for now</option><option>First year</option><option>Sophomore</option><option>Junior</option><option>Senior</option><option>Graduate student</option></select></div>
      <fieldset className="profile-sports"><legend>Sports you play <span className="optional">Optional</span></legend><div className="profile-sport-picks">{options.map(sport => <button key={sport} type="button" className={`filter-chip ${sports.some(item => item.sport.toLowerCase() === sport.toLowerCase()) ? 'selected' : ''}`} onClick={() => toggleSport(sport)} aria-pressed={sports.some(item => item.sport.toLowerCase() === sport.toLowerCase())}>{sport}</button>)}</div>
        {sports.map(preference => <div className="profile-preference" key={preference.sport}><strong>{preference.sport}</strong><select aria-label={`${preference.sport} comfort level`} value={preference.comfortLevel} onChange={event => setSports(current => current.map(item => item.sport === preference.sport ? { ...item, comfortLevel: event.target.value } : item))}>{levels.map(level => <option key={level.value} value={level.value}>{level.label}</option>)}</select><label className="profile-learning"><input type="checkbox" checked={Boolean(preference.openToLearning)} onChange={event => setSports(current => current.map(item => item.sport === preference.sport ? { ...item, openToLearning: event.target.checked } : item))} />Open to learning</label></div>)}
      </fieldset>
      <div className="form-actions"><button type="button" className="button button-outline" onClick={onCancel}>Back</button><button type="submit" className="button button-primary" disabled={busy || !displayName.trim()}>{busy ? 'Saving…' : 'Save profile'} <span aria-hidden="true">↗</span></button></div>
      <div className="profile-signout">
        <p>Finished for now?</p>
        <button type="button" className="button button-outline" onClick={onSignOut}>{signOutLabel}</button>
      </div>
    </form>
  </section>
}
