import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api } from './api/client'
import { demoApi } from './demo/demoApi'
import { AuthScreen } from './components/AuthScreen'
import { CourtCard } from './components/CourtCard'
import { CreateGameForm } from './components/CreateGameForm'
import { GameCard } from './components/GameCard'
import { Navigation, type Screen } from './components/Navigation'
import { NextUpLogo } from './components/NextUpLogo'
import { ProfileForm } from './components/ProfileForm'
import { QueueCard } from './components/QueueCard'
import { SportIcon } from './components/SportIcon'
import type { AuthResponse, Court, CreateGamePost, GamePost, QueueEntry, User } from './types'

interface Session { token: string; user: User; demo?: boolean }

function loadSession(): Session | null {
  try {
    const value = localStorage.getItem('nextup.session')
    return value ? JSON.parse(value) as Session : null
  } catch {
    return null
  }
}

export default function App() {
  const [session, setSession] = useState<Session | null>(() => {
    const saved = loadSession()
    if (saved) return saved
    // Shareable demo link for the deployed frontend and repo screenshots.
    if (new URLSearchParams(window.location.search).get('demo') === '1') {
      return { token: 'demo', user: demoApi.start(), demo: true }
    }
    return null
  })
  const [screen, setScreen] = useState<Screen>('home')
  const [courts, setCourts] = useState<Court[]>([])
  const [games, setGames] = useState<GamePost[]>([])
  const [queue, setQueue] = useState<QueueEntry[]>([])
  const [joinedGames, setJoinedGames] = useState<Set<string>>(() => new Set())
  const [busyKey, setBusyKey] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [sportFilter, setSportFilter] = useState('All sports')
  const client = session?.demo ? demoApi : api

  const reload = useCallback(async () => {
    if (!session) return
    setLoading(true)
    setError('')
    const [courtResult, gameResult, queueResult] = await Promise.allSettled([
      client.courts(session.token), client.games(session.token), client.myQueue(session.token),
    ])
    const loadErrors: string[] = []
    if (courtResult.status === 'fulfilled') setCourts(courtResult.value)
    else loadErrors.push(`Courts: ${courtResult.reason instanceof Error ? courtResult.reason.message : 'Could not load courts.'}`)
    if (gameResult.status === 'fulfilled') setGames(gameResult.value)
    else loadErrors.push(`Games: ${gameResult.reason instanceof Error ? gameResult.reason.message : 'Could not load games.'}`)
    if (queueResult.status === 'fulfilled') setQueue(queueResult.value)
    else loadErrors.push(`Queue: ${queueResult.reason instanceof Error ? queueResult.reason.message : 'Could not load your queue.'}`)
    setError(loadErrors.join(' · '))
    setLoading(false)
  }, [client, session])

  const refreshQueue = useCallback(async () => {
    if (!session) return
    try { setQueue(await client.myQueue(session.token)) } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not refresh your queue.')
    }
  }, [client, session])

  useEffect(() => { void reload() }, [reload])

  useEffect(() => {
    if (!notice) return
    const timeout = window.setTimeout(() => setNotice(current => current === notice ? '' : current), 7_000)
    return () => window.clearTimeout(timeout)
  }, [notice])

  useEffect(() => {
    if (!session) return
    void client.cancelledGames(session.token).then(cancelled => {
      const key = `nextup.seen-cancellations.${session.user.id}`
      let seen: string[] = []
      try { seen = JSON.parse(localStorage.getItem(key) ?? '[]') as string[] } catch { seen = [] }
      const fresh = cancelled.find(game => !seen.includes(game.id))
      if (!fresh) return
      const title = fresh.note?.trim() || `${fresh.sport} game`
      setNotice(`“${title}” was cancelled by its host.`)
      localStorage.setItem(key, JSON.stringify([...seen, ...cancelled.map(game => game.id)]))
    }).catch(() => undefined)
  }, [client, session])

  // Queue refresh is pull-based in the backend. Poll while the user is on this screen to surface new offers.
  useEffect(() => {
    if (!session || screen !== 'queue') return
    const timer = window.setInterval(() => { void refreshQueue() }, 20_000)
    return () => window.clearInterval(timer)
  }, [refreshQueue, screen, session])

  useEffect(() => {
    if (!session || (screen !== 'home' && screen !== 'games' && screen !== 'courts')) return
    const timer = window.setInterval(() => { void reload() }, 30_000)
    return () => window.clearInterval(timer)
  }, [reload, screen, session])

  useEffect(() => {
    if (!session || games.length === 0) return
    let cancelled = false
    void Promise.all(games.map(game => client.game(session.token, game.id).catch(() => null))).then(details => {
      if (cancelled) return
      const mine = new Set(details.filter(detail => detail?.participants.some(person => person.id === session.user.id)).map(detail => detail!.id))
      setJoinedGames(mine)
    })
    return () => { cancelled = true }
  }, [client, games, session])

  function authenticated(auth: AuthResponse) {
    const nextSession = { token: auth.token, user: auth.user }
    localStorage.setItem('nextup.session', JSON.stringify(nextSession))
    setSession(nextSession)
    setNotice('You’re in. Find your next game.')
  }

  function exploreDemo() {
    setSession({ token: 'demo', user: demoApi.start(), demo: true })
    setScreen('home')
    setNotice('Demo mode: sample courts, games, and queue. Nothing here is live.')
  }

  function resetDemo() {
    if (!session?.demo) return
    const user = demoApi.reset()
    setSession({ token: 'demo', user, demo: true })
    setJoinedGames(new Set())
    setNotice('Demo reset. Fresh sample courts and games are ready.')
    void reload()
  }

  function signOut() {
    localStorage.removeItem('nextup.session')
    if (session?.demo && new URLSearchParams(window.location.search).get('demo') === '1') {
      window.history.replaceState(null, '', window.location.pathname)
    }
    setSession(null)
    setCourts([]); setGames([]); setQueue([]); setJoinedGames(new Set())
    setScreen('home'); setNotice(''); setError('')
  }

  async function withBusy(key: string, work: () => Promise<void>) {
    setBusyKey(key); setError(''); setNotice('')
    try { await work() } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Something went wrong. Please try again.')
    } finally { setBusyKey('') }
  }

  async function createGame(body: CreateGamePost) {
    if (!session) return
    await withBusy('create', async () => {
      const created = await client.createGame(session.token, body)
      const createdGame: GamePost = { ...created, participantCount: created.participantIds?.length ?? 1 }
      setGames(previous => [createdGame, ...previous.filter(game => game.id !== createdGame.id)].sort((a, b) => a.startTime.localeCompare(b.startTime)))
      setJoinedGames(previous => new Set(previous).add(createdGame.id))
      setNotice('Your game is live. Let’s fill those spots.')
      setScreen('games')
      void reload()
    })
  }

  async function saveProfile(profile: Pick<User, 'displayName' | 'year' | 'sports'>) {
    if (!session) return
    await withBusy('profile', async () => {
      const user = await client.updateProfile(session.token, profile)
      const next = { ...session, user }
      localStorage.setItem('nextup.session', JSON.stringify(next))
      setSession(next)
      setScreen('home')
      setNotice('Profile saved. Your name and preferences are up to date.')
    })
  }

  async function joinGame(game: GamePost) {
    if (!session) return
    await withBusy(game.id, async () => {
      await client.joinGame(session.token, game.id)
      setJoinedGames(previous => new Set(previous).add(game.id))
      setNotice('You’re in! See you on the court.')
      await reload()
    })
  }

  async function leaveGame(game: GamePost) {
    if (!session) return
    await withBusy(game.id, async () => {
      await client.leaveGame(session.token, game.id)
      setJoinedGames(previous => { const next = new Set(previous); next.delete(game.id); return next })
      setNotice('You left the game.')
      await reload()
    })
  }

  async function deleteGame(game: GamePost) {
    if (!session || !window.confirm('Cancel this game? People who joined will no longer see it.')) return
    await withBusy(game.id, async () => { await client.deleteGame(session.token, game.id); setNotice('Game cancelled.'); await reload() })
  }

  async function joinQueue(court: Court) {
    if (!session) return
    await withBusy(court.id, async () => {
      await client.joinCourtQueue(session.token, court.id)
      setNotice(`You joined the line for ${court.name}.`)
      setScreen('queue')
      await refreshQueue()
    })
  }

  async function checkInCourt(court: Court) {
    if (!session) return
    await withBusy(court.id, async () => {
      await client.checkInCourt(session.token, court.id)
      setNotice(`You’re checked in at ${court.name}. Have a great game!`)
      await reload()
    })
  }

  async function queueAction(entry: QueueEntry, action: 'confirm' | 'extend' | 'checkin' | 'leave') {
    if (!session) return
    await withBusy(entry.id, async () => {
      if (action === 'confirm') await client.confirmQueue(session.token, entry.id)
      if (action === 'extend') await client.extendQueue(session.token, entry.id)
      if (action === 'checkin') await client.checkInQueue(session.token, entry.id)
      if (action === 'leave') await client.leaveQueue(session.token, entry.id)
      setNotice(action === 'confirm' ? 'Spot confirmed. Head over to the court.' : action === 'extend' ? 'Added five minutes to your arrival window.' : action === 'checkin' ? 'You’re checked in. Enjoy the game!' : 'You left the queue.')
      await refreshQueue()
      const updatedCourts = await client.courts(session.token)
      setCourts(updatedCourts)
    })
  }

  const filteredGames = useMemo(() => {
    const filtered = sportFilter === 'All sports' ? [...games] : games.filter(game => game.sport.toLowerCase() === sportFilter.toLowerCase())
    return filtered.sort(compareGameTiming)
  }, [games, sportFilter])
  const courtById = useMemo(() => new Map(courts.map(court => [court.id, court])), [courts])
  const displayName = session?.user.displayName?.trim() || session?.user.email.split('@')[0] || 'there'
  const title = ({ home: 'Overview', courts: 'Courts', games: 'Games', queue: 'Court queue', create: 'Create a game', profile: 'Your profile' } as const)[screen]

  if (!session) return <AuthScreen onAuthenticated={authenticated} onExploreDemo={exploreDemo} />

  return <div className="app-shell"><a className="skip-link" href="#main-content">Skip to main content</a>
    <Navigation screen={screen} onNavigate={setScreen} queueCount={queue.length} />
    <div className="app-main">
      <header className="topbar">
        <div className="topbar-heading"><NextUpLogo className="topbar-brand" /><div className="topbar-title"><span className="topbar-context">AUGUSTANA COLLEGE</span><span className="topbar-page">{title}</span></div></div>
        <div className="topbar-actions"><button className="icon-button refresh-button" aria-label="Refresh courts, games and queue" title="Refresh" onClick={() => void reload()} disabled={loading}>↻</button><button className="profile-chip profile-button" type="button" onClick={() => setScreen('profile')} aria-label={`Open profile for ${displayName}`}><span className="profile-avatar">{displayName.charAt(0).toUpperCase()}</span><span className="profile-name">{displayName}</span><span className="profile-chevron" aria-hidden="true">⌄</span></button><button className="text-button signout-button" onClick={signOut}>{session.demo ? 'Exit demo' : 'Sign out'}</button></div>
      </header>
      {session.demo && <div className="demo-banner" role="note"><span className="demo-banner-mark" aria-hidden="true">✳</span><p><strong>Demo mode.</strong> Sample courts, games, and queue places on this device only. Sign in with an Augustana email for the live campus board.</p><button className="button button-outline demo-reset" onClick={resetDemo}>Reset demo</button></div>}
      <main className="page-content" id="main-content" aria-busy={loading}>
        {error && <div className="notice notice-error" role="alert"><span>{error}</span><button className="icon-button" aria-label="Dismiss" onClick={() => setError('')}>×</button></div>}
        {notice && <div className="notice notice-success" role="status"><span>{notice}</span><button className="icon-button" aria-label="Dismiss" onClick={() => setNotice('')}>×</button></div>}
        {screen === 'home' && <HomeScreen name={displayName} userId={session.user.id} courts={courts} games={games} queue={queue} busyKey={busyKey} onNavigate={setScreen} onJoin={joinGame} onLeave={leaveGame} onDelete={deleteGame} joinedGames={joinedGames} demo={Boolean(session.demo)} />}
        {screen === 'courts' && <CourtsScreen courts={courts} busyKey={busyKey} loading={loading} demo={Boolean(session.demo)} onCheckIn={checkInCourt} onQueue={joinQueue} />}
        {screen === 'games' && <GamesScreen userId={session.user.id} games={filteredGames} courts={courtById} joinedGames={joinedGames} busyKey={busyKey} filter={sportFilter} onFilter={setSportFilter} onCreate={() => setScreen('create')} onJoin={joinGame} onLeave={leaveGame} onDelete={deleteGame} />}
        {screen === 'queue' && <QueueScreen queue={queue} courts={courtById} busyKey={busyKey} loading={loading} onAction={queueAction} onNavigate={setScreen} onRefresh={refreshQueue} />}
        {screen === 'create' && <CreateGameForm courts={courts} busy={busyKey === 'create'} onSubmit={createGame} onCancel={() => setScreen('games')} />}
        {screen === 'profile' && <ProfileForm user={session.user} busy={busyKey === 'profile'} onSave={saveProfile} onCancel={() => setScreen('home')} onSignOut={signOut} signOutLabel={session.demo ? 'Exit demo' : 'Sign out'} />}
      </main>
      <footer className="page-footer"><span>Find your people. Find your game.</span><span><i className="live-dot" /> {session.demo ? 'Demo data · Augustana' : 'Campus courts · Augustana'}</span></footer>
    </div>
  </div>
}

function PageIntro({ eyebrow, title, description, action }: { eyebrow: string; title: string; description: string; action?: ReactNode }) {
  return <div className="page-intro"><div><span className="eyebrow">{eyebrow}</span><h1>{title}</h1><p>{description}</p></div>{action}</div>
}

function HomeScreen({ name, userId, courts, games, queue, busyKey, onNavigate, onJoin, onLeave, onDelete, joinedGames, demo = false }: {
  name: string; userId: string; courts: Court[]; games: GamePost[]; queue: QueueEntry[]; busyKey: string; onNavigate: (screen: Screen) => void
  onJoin: (game: GamePost) => void; onLeave: (game: GamePost) => void; onDelete: (game: GamePost) => void; joinedGames: Set<string>; demo?: boolean
}) {
  const now = Date.now()
  const liveGames = games.filter(game => isLiveGame(game, now)).sort(compareGameTiming)
  const upcomingGames = games.filter(game => new Date(game.startTime).getTime() > now).sort(compareGameTiming)
  const openSpots = courts.filter(court => court.scheduleStatus === 'open').reduce((total, court) => total + Math.max(0, court.capacity - court.currentOccupancy), 0)
  return <>
    <section className="welcome-hero">
      <div className="welcome-copy"><span className="eyebrow eyebrow-light">{demo ? 'DEMO CAMPUS, IN PLAY' : 'YOUR CAMPUS, IN PLAY'}</span><h1>Hey {name.split(/[._-]/)[0]},<br />what’s your <em>nextup?</em></h1><p>Good games start with good people. Find a court, find your crew, and get moving.</p><div className="welcome-actions"><button className="button button-light" onClick={() => onNavigate('games')}>Find a game <span aria-hidden="true">↗</span></button><button className="button button-ghost-light" onClick={() => onNavigate('courts')}>Explore courts</button></div></div>
      <div className="hero-court-art" aria-hidden="true"><div className="court-line court-line-one" /><div className="court-line court-line-two" /><div className="hero-ring"><SportIcon sport="basketball" /></div><span className="hero-art-note">PLAY<br />TOGETHER</span><span className="hero-spark hero-spark-one">✳</span><span className="hero-spark hero-spark-two">✦</span></div>
      <div className="hero-corner-label"><span className="live-dot" /> {demo ? 'SAMPLE DATA' : 'LIVE ON CAMPUS'}</div>
    </section>
    <section className="quick-stats" aria-label="At a glance">
      <button className="quick-stat" onClick={() => onNavigate('courts')}><strong>{openSpots}</strong><span>open court {openSpots === 1 ? 'spot' : 'spots'}</span><small>See courts ↗</small></button>
      <button className="quick-stat" onClick={() => onNavigate('games')}><strong>{liveGames.length + upcomingGames.length}</strong><span>{liveGames.length ? `${liveGames.length} live · ` : ''}{upcomingGames.length} coming up</span><small>Find a game ↗</small></button>
      <button className="quick-stat" onClick={() => onNavigate('queue')}><strong>{queue.length ? `#${queue[0].position}` : '—'}</strong><span>{queue.length ? 'your place in line' : 'not in a court line'}</span><small>{queue.length ? 'Open queue ↗' : 'How the line works ↗'}</small></button>
    </section>
    {queue.some(entry => entry.confirmDeadline || entry.status === 'confirmed') && <button className="offer-banner" onClick={() => onNavigate('queue')}><span className="offer-icon">✳</span><span><strong>Your turn is up!</strong><small>Confirm your spot before the timer runs out.</small></span><b>Go to queue ↗</b></button>}
    <section className="section-block">
      <div className="section-heading"><div><span className="eyebrow">RIGHT NOW</span><h2>Games in progress</h2></div><button className="link-button" onClick={() => onNavigate('games')}>See all games <span>↗</span></button></div>
      {liveGames.length ? <div className="game-grid">{liveGames.slice(0, 2).map(game => <GameCard key={game.id} game={game} court={courts.find(court => court.id === game.courtId)} isJoined={joinedGames.has(game.id)} isCreator={game.creatorId === userId} busy={busyKey === game.id} onJoin={() => onJoin(game)} onLeave={() => onLeave(game)} onDelete={() => onDelete(game)} />)}</div> : <EmptyState icon="ball" title="No games in progress" copy="Games will show up here while they’re happening. Find an upcoming game and join if a spot is open." action={<button className="button button-primary" onClick={() => onNavigate('games')}>Browse games ↗</button>} />}
    </section>
    <section className="section-block section-last">
      <div className="section-heading"><div><span className="eyebrow">COMING UP</span><h2>Upcoming games</h2></div><button className="link-button" onClick={() => onNavigate('games')}>Browse games <span>↗</span></button></div>
      {upcomingGames.length ? <div className="game-grid">{upcomingGames.slice(0, 2).map(game => <GameCard key={game.id} game={game} court={courts.find(court => court.id === game.courtId)} isJoined={joinedGames.has(game.id)} isCreator={game.creatorId === userId} busy={busyKey === game.id} onJoin={() => onJoin(game)} onLeave={() => onLeave(game)} onDelete={() => onDelete(game)} />)}</div> : <EmptyState icon="ball" title="No upcoming games yet" copy="Post a game or check back when your campus crew has something planned." action={<button className="button button-primary" onClick={() => onNavigate('create')}>Post a game ↗</button>} />}
    </section>
  </>
}

function CourtsScreen({ courts, busyKey, loading, onCheckIn, onQueue, demo = false }: { courts: Court[]; busyKey: string; loading: boolean; onCheckIn: (court: Court) => void; onQueue: (court: Court) => void; demo?: boolean }) {
  return <>
    <PageIntro eyebrow="PICK YOUR PLAYGROUND" title="Courts" description="See what’s open before you lace up." />
    <div className="courts-summary"><div className="summary-icon"><SportIcon sport="basketball" /></div><div><strong>{courts.length} {courts.length === 1 ? 'court' : 'courts'} listed</strong><span>Each card shows checked-in players, open capacity, and any court booking.</span>{courts[0]?.facilityWeeklyHours && <span>PepsiCo Rec Gym hours · {courts[0].facilityWeeklyHours}</span>}</div><span className="live-status"><i className="live-dot" /> {demo ? 'Sample data' : 'Live'}</span></div>
    {courts.length ? <div className="court-grid court-grid-wide">{courts.map(court => <CourtCard key={court.id} court={court} busy={busyKey === court.id} onCheckIn={onCheckIn} onQueue={onQueue} />)}</div> : loading ? <LoadingState label="Finding campus courts…" /> : <EmptyState icon="court" title="No courts to show yet" copy="Campus court listings will show up here once they’re added." />}
  </>
}

function GamesScreen({ userId, games, courts, joinedGames, busyKey, filter, onFilter, onCreate, onJoin, onLeave, onDelete }: {
  userId: string; games: GamePost[]; courts: Map<string, Court>; joinedGames: Set<string>; busyKey: string; filter: string; onFilter: (value: string) => void; onCreate: () => void; onJoin: (game: GamePost) => void; onLeave: (game: GamePost) => void; onDelete: (game: GamePost) => void
}) {
  const [view, setView] = useState<'find' | 'mine'>('find')
  const filters = ['All sports', 'Basketball', 'Football', 'Soccer', 'Volleyball', 'Tennis']
  const visibleGames = view === 'mine' ? games.filter(game => game.creatorId === userId || joinedGames.has(game.id)) : games
  return <>
    <PageIntro eyebrow="FIND YOUR PEOPLE" title="Games board" description="Pickup games, friendly runs, and extra spots waiting to be filled." action={<button className="button button-primary create-cta" onClick={onCreate}>＋ Post a game</button>} />
    <div className="games-view-tabs" role="group" aria-label="Choose which games to show"><button className={`filter-chip ${view === 'find' ? 'selected' : ''}`} aria-pressed={view === 'find'} onClick={() => setView('find')}>All games</button><button className={`filter-chip ${view === 'mine' ? 'selected' : ''}`} aria-pressed={view === 'mine'} onClick={() => setView('mine')}>Your games</button></div>
    <div className="games-toolbar"><div className="filter-row" role="group" aria-label="Filter games by sport">{filters.map(option => <button key={option} className={`filter-chip ${filter === option ? 'selected' : ''}`} aria-pressed={filter === option} onClick={() => onFilter(option)}>{option === 'All sports' ? <span className="filter-spark">✳</span> : <SportIcon sport={option} />}{option}</button>)}</div><span className="game-results">{visibleGames.length} {visibleGames.length === 1 ? 'game' : 'games'} {view === 'mine' ? 'you’re in' : 'on the board'}</span></div>
    {visibleGames.length ? <div className="game-list">{visibleGames.map(game => <GameCard key={game.id} game={game} court={courts.get(game.courtId)} isJoined={joinedGames.has(game.id)} isCreator={game.creatorId === userId} busy={busyKey === game.id} onJoin={() => onJoin(game)} onLeave={() => onLeave(game)} onDelete={() => onDelete(game)} />)}</div> : <EmptyState icon="ball" title={view === 'mine' ? 'No games in your list yet' : 'No games match just yet'} copy={view === 'mine' ? 'Games you host or join will appear here.' : filter === 'All sports' ? 'Nothing on the board. Start a game and invite your campus crew.' : `No ${filter.toLowerCase()} games right now. Try another sport or post one yourself.`} action={<button className="button button-primary" onClick={view === 'mine' ? () => setView('find') : onCreate}>{view === 'mine' ? 'Find a game' : 'Post a game'} <span aria-hidden="true">↗</span></button>} />}
  </>
}

function QueueScreen({ queue, courts, busyKey, loading, onAction, onNavigate, onRefresh }: { queue: QueueEntry[]; courts: Map<string, Court>; busyKey: string; loading: boolean; onAction: (entry: QueueEntry, action: 'confirm' | 'extend' | 'checkin' | 'leave') => void; onNavigate: (screen: Screen) => void; onRefresh: () => void }) {
  return <>
    <PageIntro eyebrow="WAITLIST FOR A FULL COURT" title="Court queue" description="Join the line when a physical court has no open spots. We’ll offer you a spot when one becomes available. Games you post or join are listed in Games → Your games." action={<button className="button button-outline" onClick={() => void onRefresh()}>↻ Refresh</button>} />
    <div className="queue-tip"><span className="tip-mark">✳</span><p><strong>No strikes, no stress.</strong> If your plans change, leave the line anytime. Missing a turn simply lets the next person play.</p></div>
    {queue.length ? <div className="queue-list">{queue.map(entry => <QueueCard key={entry.id} entry={entry} court={courts.get(entry.courtId)} busy={busyKey === entry.id} onConfirm={() => onAction(entry, 'confirm')} onExtend={() => onAction(entry, 'extend')} onCheckIn={() => onAction(entry, 'checkin')} onLeave={() => onAction(entry, 'leave')} />)}</div> : loading ? <LoadingState label="Checking your place…" /> : <EmptyState icon="queue" title="You’re not waiting for a court" copy="The court queue is a waitlist for a full physical court. Games you host or join are listed in Games → Your games." action={<button className="button button-primary" onClick={() => onNavigate('courts')}>See courts <span aria-hidden="true">↗</span></button>} />}
    <p className="queue-poll-note"><span className="live-dot" /> Keep this page open—we’ll let you know when a spot is ready.</p>
  </>
}

function EmptyState({ icon, title, copy, action }: { icon: 'court' | 'ball' | 'queue'; title: string; copy: string; action?: ReactNode }) {
  const sport = icon === 'court' ? 'basketball' : icon === 'queue' ? 'volleyball' : 'soccer'
  return <div className="empty-state"><span className="empty-art"><SportIcon sport={sport} /></span><h3>{title}</h3><p>{copy}</p>{action}</div>
}

function LoadingState({ label }: { label: string }) { return <div className="loading-state" role="status"><span className="loading-spinner" />{label}</div> }

function isLiveGame(game: GamePost, now = Date.now()) {
  const start = new Date(game.startTime).getTime()
  const end = game.endTime ? new Date(game.endTime).getTime() : start + (game.durationMinutes ?? 90) * 60_000
  return now >= start && now < end
}

function compareGameTiming(a: GamePost, b: GamePost) {
  const aLive = isLiveGame(a)
  const bLive = isLiveGame(b)
  if (aLive !== bLive) return aLive ? -1 : 1
  return a.startTime.localeCompare(b.startTime)
}
