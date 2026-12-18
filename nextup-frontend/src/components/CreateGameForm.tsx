import { useEffect, useMemo, useState, type FormEvent } from 'react'
import type { Court, CreateGamePost } from '../types'
import { SportIcon } from './SportIcon'

export function CreateGameForm({ courts, busy, onSubmit, onCancel }: {
  courts: Court[]
  busy: boolean
  onSubmit: (body: CreateGamePost) => void
  onCancel: () => void
}) {
  const [courtId, setCourtId] = useState(courts[0]?.id ?? '')
  const [sport, setSport] = useState(courts[0]?.sportType ?? 'Basketball')
  const [playFormat, setPlayFormat] = useState<'full_court' | 'half_court'>('full_court')
  const [startTime, setStartTime] = useState(defaultDateTime)
  const [durationMinutes, setDurationMinutes] = useState(90)
  const [playersNeeded, setPlayersNeeded] = useState(4)
  const [comfortLevel, setComfortLevel] = useState('casual')
  const [beginnerFriendly, setBeginnerFriendly] = useState(true)
  const [note, setNote] = useState('')

  useEffect(() => {
    if (!courtId && courts[0]) {
      setCourtId(courts[0].id)
      setSport(courts[0].sportType)
    }
  }, [courtId, courts])

  const selectedCourt = courts.find(court => court.id === courtId)
  const options = useMemo(() => Array.from(new Set(courts.map(court => court.sportType))), [courts])
  const availableCourts = courts.filter(court => court.sportType.toLowerCase() === sport.toLowerCase())
  const maxPlayers = playFormat === 'half_court' ? 6 : 10

  function chooseCourt(id: string) {
    setCourtId(id)
    const court = courts.find(item => item.id === id)
    if (court) setSport(court.sportType)
  }

  function chooseSport(value: string) {
    setSport(value)
    const firstMatchingCourt = courts.find(court => court.sportType.toLowerCase() === value.toLowerCase())
    if (firstMatchingCourt) setCourtId(firstMatchingCourt.id)
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    if (!courtId || !startTime) return
    onSubmit({ courtId, sport, playFormat, startTime: new Date(startTime).toISOString(), durationMinutes, playersNeeded: Math.min(playersNeeded, maxPlayers), comfortLevel, beginnerFriendly, note: note.trim() })
  }

  return <section className="create-layout">
    <div className="create-intro"><span className="eyebrow">BRING PEOPLE TOGETHER</span><h2>Make a game happen.</h2><p>Set the time, pick the vibe, and let your campus crew fill the rest.</p>
      <div className={`create-sport-stamp sport-${sport.toLowerCase()}`}><SportIcon sport={sport} /><span>{sport}</span></div>
    </div>
    <form className="form-card create-form" onSubmit={submit}>
      <div className="form-card-heading"><div><span className="card-kicker">NEW GAME</span><h3>Game details</h3></div><button type="button" className="icon-button close-button" aria-label="Cancel creating a game" onClick={onCancel}>×</button></div>
      {courts.length === 0 && <p className="inline-error">No courts are available yet. Add a court before creating a game.</p>}
      <div className="form-grid">
        <div className="field"><label htmlFor="game-sport">Sport</label><select id="game-sport" value={sport} onChange={event => chooseSport(event.target.value)} disabled={options.length === 0}>{options.length === 0 ? <option value="">No sports available</option> : options.map(option => <option key={option} value={option}>{option}</option>)}</select></div>
        <div className="field"><label htmlFor="game-court">Court</label><select id="game-court" value={courtId} onChange={event => chooseCourt(event.target.value)} required disabled={availableCourts.length === 0}>
          {availableCourts.length === 0 ? <option value="">No court listed for this sport</option> : availableCourts.map(court => <option key={court.id} value={court.id}>{court.name}</option>)}
        </select>{selectedCourt && <small className="field-hint">{selectedCourt.currentOccupancy}/{selectedCourt.capacity} playing right now</small>}</div>
        {sport.toLowerCase() === 'basketball' && <div className="field"><label htmlFor="game-format">Court format</label><select id="game-format" value={playFormat} onChange={event => { const value = event.target.value as 'full_court' | 'half_court'; setPlayFormat(value); if (value === 'half_court' && playersNeeded > 6) setPlayersNeeded(6) }}><option value="full_court">Full court · up to 10 players</option><option value="half_court">Half court · up to 6 players</option></select><small className="field-hint">We’ll assign half A or B automatically.</small></div>}
        <div className="field"><label htmlFor="game-players">Total players, including you</label><select id="game-players" value={playersNeeded} onChange={event => setPlayersNeeded(Number(event.target.value))}>{[2, 3, 4, 5, 6, 7, 8, 9, 10].filter(count => count <= maxPlayers).map(count => <option key={count} value={count}>{count} players</option>)}</select></div>
        <div className="field field-wide"><label htmlFor="game-start">When</label><input id="game-start" type="datetime-local" value={startTime} onChange={event => setStartTime(event.target.value)} required /></div>
        <div className="field"><label htmlFor="game-duration">How long</label><select id="game-duration" value={durationMinutes} onChange={event => setDurationMinutes(Number(event.target.value))}>{[60, 90, 120, 150, 180].map(minutes => <option key={minutes} value={minutes}>{minutes / 60} {minutes === 60 ? 'hour' : 'hours'}</option>)}</select></div>
        <div className="field field-wide"><label htmlFor="game-comfort">Comfort level</label><select id="game-comfort" value={comfortLevel} onChange={event => setComfortLevel(event.target.value)}><option value="casual">Casual</option><option value="beginner">Beginner</option><option value="intermediate">Intermediate</option><option value="competitive">Competitive</option></select></div>
      </div>
      <label className="check-row"><input type="checkbox" checked={beginnerFriendly} onChange={event => setBeginnerFriendly(event.target.checked)} /><span className="fake-check" aria-hidden="true">✓</span><span><strong>Beginner friendly</strong><small>Everyone’s welcome, including first-timers.</small></span></label>
      {selectedCourt?.facilityHoursToday && <p className="field-hint">PepsiCo Rec Gym hours today: {selectedCourt.facilityHoursToday}. Games must fit within opening hours.</p>}
      <div className="field"><label htmlFor="game-note">Add a note <span className="optional">Optional</span></label><textarea id="game-note" rows={3} maxLength={180} value={note} onChange={event => setNote(event.target.value)} placeholder="Anything players should know? (e.g. bring a light and dark shirt)" /></div>
      <div className="form-actions"><button type="button" className="button button-outline" onClick={onCancel}>Cancel</button><button type="submit" className="button button-primary" disabled={busy || courts.length === 0}>{busy ? 'Posting…' : 'Post game'}<span aria-hidden="true">↗</span></button></div>
    </form>
  </section>
}

function defaultDateTime() {
  const date = new Date(Date.now() + 24 * 60 * 60 * 1000)
  date.setHours(18, 0, 0, 0)
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
}
