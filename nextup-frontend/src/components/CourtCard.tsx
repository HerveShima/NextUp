import type { Court } from '../types'
import { SportIcon } from './SportIcon'

export function CourtCard({ court, onCheckIn, onQueue, busy }: {
  court: Court
  onCheckIn: (court: Court) => void
  onQueue: (court: Court) => void
  busy: boolean
}) {
  const occupied = Math.max(0, court.currentOccupancy)
  const capacity = Math.max(1, court.capacity)
  const scheduleBusy = court.scheduleStatus !== 'open'
  const open = scheduleBusy ? 0 : Math.max(0, capacity - occupied)
  const statusLabel = court.scheduleStatus === 'closed' ? 'Gym closed' : scheduleBusy ? (court.scheduleStatus === 'booked' ? 'Booked soon' : 'In session') : open > 0 ? 'Open now' : 'At capacity'
  const ratio = Math.min(100, Math.round((occupied / capacity) * 100))

  return <article className="court-card">
    <div className={`sport-tile sport-${court.sportType.toLowerCase()}`}><SportIcon sport={court.sportType} /></div>
    <div className="court-card-heading"><div><p className="card-kicker">{court.sportType}</p><h3>{court.name}</h3></div><span className={`status-pill ${scheduleBusy ? 'status-muted' : open > 0 ? 'status-open' : 'status-full'}`}><i />{statusLabel}</span></div>
    {court.facilityHoursToday && <p className="field-hint">Gym hours today · {court.facilityHoursToday}</p>}
    <div className="occupancy-copy"><span>{occupied} of {court.capacity} playing</span><strong>{open} {open === 1 ? 'spot' : 'spots'} open</strong></div>
    <div className="occupancy-track" role="progressbar" aria-label={`${court.name} occupancy`} aria-valuemin={0} aria-valuemax={court.capacity} aria-valuenow={occupied} aria-valuetext={`${occupied} of ${court.capacity} players checked in`}><span style={{ width: `${ratio}%` }} /></div>
    {court.scheduleStatus === 'closed' && court.facilityHoursToday && <p className="schedule-note">PepsiCo Rec Gym hours today · {court.facilityHoursToday}</p>}
    {court.relevantScheduleBlock && scheduleBusy && court.scheduleStatus !== 'closed' && <p className="schedule-note">{court.scheduleStatus === 'booked' ? 'Reserved from' : 'Reserved now'} · {formatTime(court.relevantScheduleBlock.startTime)}{court.relevantScheduleBlock.eventName ? ` · ${court.relevantScheduleBlock.eventName}` : ''}</p>}
    <div className="court-card-footer"><span className="subtle-label">Checked-in players</span>
      {scheduleBusy ? <button className="button button-muted" disabled>Unavailable</button> : open > 0
        ? <button className="button button-dark" disabled={busy} onClick={() => onCheckIn(court)}>Check in <span aria-hidden="true">↗</span></button>
        : <button className="button button-dark" disabled={busy} onClick={() => onQueue(court)}>Join the line <span aria-hidden="true">↗</span></button>}
    </div>
  </article>
}

function formatTime(value?: string) {
  if (!value) return 'Scheduled'
  return new Intl.DateTimeFormat(undefined, { weekday: 'short', hour: 'numeric', minute: '2-digit' }).format(new Date(value))
}
