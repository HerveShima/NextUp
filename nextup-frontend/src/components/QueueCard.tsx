import type { Court, QueueEntry } from '../types'

export function QueueCard({ entry, court, busy, onConfirm, onExtend, onCheckIn, onLeave }: {
  entry: QueueEntry
  court?: Court
  busy: boolean
  onConfirm: () => void
  onExtend: () => void
  onCheckIn: () => void
  onLeave: () => void
}) {
  const offered = Boolean(entry.confirmDeadline) && entry.status === 'waiting'
  const confirmed = entry.status === 'confirmed'
  const time = offered ? entry.confirmDeadline : confirmed ? entry.arrivalDeadline : null
  const deadlineLabel = offered ? 'Confirm by' : 'Arrive by'

  return <article className={`queue-card ${offered ? 'queue-offered' : ''}`}>
    <div className="queue-card-top"><div><span className="card-kicker">{court?.sportType ?? 'Court queue'}</span><h3>{court?.name ?? 'Campus court'}</h3></div><span className={`status-pill ${offered ? 'status-open' : confirmed ? 'status-confirmed' : 'status-muted'}`}><i />{offered ? 'Spot offered' : confirmed ? 'Confirmed' : 'Waiting'}</span></div>
    <div className="queue-position"><span className="queue-position-number">{offered ? '✓' : `#${entry.position}`}</span><div><strong>{offered ? 'It’s your turn!' : confirmed ? 'You’re up next' : `You’re ${ordinal(entry.position)} in line`}</strong><span>{offered ? 'A spot is ready for you at this court.' : confirmed ? 'Head over and check in before the timer runs out.' : 'We’ll refresh your place when you check your queue.'}</span></div></div>
    {time && <div className="deadline-row"><span>{deadlineLabel}</span><strong>{new Intl.DateTimeFormat(undefined, { hour: 'numeric', minute: '2-digit' }).format(new Date(time))}</strong></div>}
    <div className="queue-actions">
      {offered && <button className="button button-primary" disabled={busy} onClick={onConfirm}>I’m coming <span aria-hidden="true">↗</span></button>}
      {confirmed && <>
        {!entry.extensionUsed && <button className="button button-outline" disabled={busy} onClick={onExtend}>Add 5 minutes</button>}
        <button className="button button-primary" disabled={busy} onClick={onCheckIn}>I’m here · Check in</button>
      </>}
      {!offered && !confirmed && <button className="button button-outline" disabled={busy} onClick={onLeave}>Leave queue</button>}
      {(offered || confirmed) && <button className="text-button queue-leave" disabled={busy} onClick={onLeave}>Leave queue</button>}
    </div>
  </article>
}

function ordinal(value: number) {
  const mod100 = value % 100
  if (mod100 >= 11 && mod100 <= 13) return `${value}th`
  const suffix = ({ 1: 'st', 2: 'nd', 3: 'rd' } as Record<number, string>)[value % 10] ?? 'th'
  return `${value}${suffix}`
}
