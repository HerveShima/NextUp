import type { Court, GamePost } from '../types'
import { SportIcon } from './SportIcon'

export function GameCard({ game, court, isJoined, isCreator, busy, onJoin, onLeave, onDelete }: {
  game: GamePost
  court?: Court
  isJoined: boolean
  isCreator: boolean
  busy: boolean
  onJoin: () => void
  onLeave: () => void
  onDelete: () => void
}) {
  const participantCount = game.participantCount ?? game.participantIds?.length ?? 0
  const spots = Math.max(0, game.playersNeeded - participantCount)
  const date = new Date(game.startTime)
  const now = Date.now()
  const endTime = game.endTime ? new Date(game.endTime).getTime() : date.getTime() + (game.durationMinutes ?? 90) * 60_000
  const isLive = now >= date.getTime() && now < endTime
  return <article className="game-card">
    <div className={`game-sport-art sport-${game.sport.toLowerCase()}`}><SportIcon sport={game.sport} /><span>{game.sport}</span></div>
    <div className="game-card-body">
      <div className="game-card-top"><span className="game-date"><span className="calendar-mark" aria-hidden="true">▦</span>{new Intl.DateTimeFormat(undefined, { weekday: 'short', month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' }).format(date)}</span>
        <div className="game-card-tags">
          {isCreator && <span className="friendly-tag">You’re hosting · You’re in</span>}
          {!isCreator && isJoined && <span className="friendly-tag">You’re in</span>}
          {isLive && <span className="friendly-tag game-live-tag"><i />Live now</span>}
          {!isCreator && !isJoined && !isLive && game.beginnerFriendly && <span className="friendly-tag">All levels</span>}
        </div>
      </div>
      <h3>{game.note?.trim() || `${game.sport} pickup`}</h3>
      <p className="game-location">{court?.name ?? 'Campus court'} <span>·</span> {game.playFormat === 'half_court' ? `Half court${game.courtArea ? ` · ${game.courtArea === 'half_a' ? 'A' : 'B'}` : ''}` : 'Full court'} <span>·</span> {game.comfortLevel}</p>
      <div className="game-card-bottom"><div className="player-count"><span className="avatar-stack" aria-hidden="true"><i>✳</i><i>✳</i><i>✳</i></span><span>{participantCount}/{game.playersNeeded} players</span><b>{spots} {spots === 1 ? 'spot' : 'spots'} open</b></div>
        {isCreator ? isLive ? <span className="friendly-tag">Game in progress</span> : <button className="button button-outline" disabled={busy} onClick={onDelete}>Cancel game</button>
          : isJoined ? <button className="button button-outline" disabled={busy} onClick={onLeave}>Leave game</button>
            : <button className="button button-primary" disabled={busy || spots === 0} onClick={onJoin}>{spots === 0 ? 'Game full' : isLive ? 'Join live game' : 'Join game'}{spots > 0 && <span aria-hidden="true">↗</span>}</button>}
      </div>
    </div>
  </article>
}
