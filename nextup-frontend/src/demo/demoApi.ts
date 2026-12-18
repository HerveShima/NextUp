import type {
  Court,
  CreateGamePost,
  GamePost,
  GamePostDetail,
  QueueEntry,
  User,
} from '../types'

/**
 * A local, seeded stand-in for the real API.
 *
 * Demo mode lets anyone explore NextUp from a deployed frontend or a repo
 * screenshot without a backend, an Augustana inbox, or any secrets. It keeps
 * the same method shape as `src/api/client.ts`, so the screens do not need
 * demo-only branches. Nothing here talks to the network and every person,
 * court count, game, and queue place is sample data stored in this browser.
 */

export const DEMO_USER: User = {
  id: 'demo-user',
  email: 'alex.demo@augustana.edu',
  displayName: 'Alex',
  year: 'Junior',
  sports: [
    { sport: 'Basketball', comfortLevel: 'casual', openToLearning: true },
    { sport: 'Volleyball', comfortLevel: 'new_to_this', openToLearning: true },
  ],
}

const STORAGE_KEY = 'nextup.demo.v1'
const WEEKLY_HOURS = 'Sun 10 AM–10 PM · Mon–Thu 7 AM–10 PM · Fri 7 AM–8 PM · Sat 9 AM–6 PM'

interface DemoState {
  seededAt: string
  user: User
  courts: Court[]
  games: GamePost[]
  queue: QueueEntry[]
  checkedInCourtIds: string[]
  participants: Record<string, Array<{ id: string; displayName: string; comfortLevel: string }>>
}

function atOffset(minutes: number, from = Date.now()): string {
  return new Date(from + minutes * 60_000).toISOString()
}

/** Next sensible clock time at least `minMinutesAhead` from now, so seeded
 * games never land in the middle of the night in screenshots or demos. */
function nextAt(hour: number, minute: number, minMinutesAhead: number, from = Date.now()): string {
  const candidate = new Date(from)
  candidate.setHours(hour, minute, 0, 0)
  if (candidate.getTime() < from + minMinutesAhead * 60_000) {
    candidate.setDate(candidate.getDate() + 1)
  }
  return candidate.toISOString()
}

function people(names: string[], comfortLevel = 'casual') {
  return names.map((displayName, index) => ({
    id: `demo-player-${displayName.toLowerCase()}-${index}`,
    displayName,
    comfortLevel,
  }))
}

export function createDemoState(now = Date.now()): DemoState {
  const courts: Court[] = [
    {
      id: 'demo-court-1',
      name: 'PepsiCo Basketball Court 1',
      sportType: 'Basketball',
      capacity: 10,
      currentOccupancy: 6,
      scheduleStatus: 'open',
      facilityOpen: true,
      facilityHoursToday: '7:00 AM–10:00 PM',
      facilityWeeklyHours: WEEKLY_HOURS,
    },
    {
      id: 'demo-court-2',
      name: 'PepsiCo Basketball Court 2',
      sportType: 'Basketball',
      capacity: 10,
      currentOccupancy: 10,
      scheduleStatus: 'open',
      facilityOpen: true,
      facilityHoursToday: '7:00 AM–10:00 PM',
      facilityWeeklyHours: WEEKLY_HOURS,
    },
    {
      id: 'demo-court-3',
      name: 'PepsiCo Basketball Court 3',
      sportType: 'Basketball',
      capacity: 10,
      currentOccupancy: 8,
      scheduleStatus: 'in_session',
      relevantScheduleBlock: {
        startTime: atOffset(-20, now),
        endTime: atOffset(40, now),
        eventName: 'Intramural league',
        courtArea: 'full',
      },
      facilityOpen: true,
      facilityHoursToday: '7:00 AM–10:00 PM',
      facilityWeeklyHours: WEEKLY_HOURS,
    },
  ]

  const livePlayers = people(['Maya', 'Jordan', 'Priya', 'Sam', 'Taylor', 'Chris', 'Noah'])
  const beginnerPlayers = people(['Emma', 'Liam', 'Sofia', 'Ben'], 'beginner')
  const hostedPlayers = [
    { id: DEMO_USER.id, displayName: 'Alex', comfortLevel: 'casual' },
    ...people(['Grace', 'Owen', 'Mia']),
  ]

  const games: GamePost[] = [
    {
      id: 'demo-game-live',
      creatorId: livePlayers[0].id,
      courtId: 'demo-court-1',
      sport: 'Basketball',
      playFormat: 'full_court',
      courtArea: 'full',
      startTime: atOffset(-25, now),
      endTime: atOffset(65, now),
      durationMinutes: 90,
      status: 'open',
      playersNeeded: 10,
      participantCount: livePlayers.length,
      participantIds: livePlayers.map(player => player.id),
      comfortLevel: 'casual',
      beginnerFriendly: true,
      note: 'Friendly full-court run, all levels welcome',
    },
    {
      id: 'demo-game-beginner',
      creatorId: beginnerPlayers[0].id,
      courtId: 'demo-court-1',
      sport: 'Basketball',
      playFormat: 'half_court',
      courtArea: 'half_a',
      startTime: nextAt(17, 30, 90, now),
      endTime: new Date(new Date(nextAt(17, 30, 90, now)).getTime() + 60 * 60_000).toISOString(),
      durationMinutes: 60,
      status: 'open',
      playersNeeded: 6,
      participantCount: beginnerPlayers.length,
      participantIds: beginnerPlayers.map(player => player.id),
      comfortLevel: 'beginner',
      beginnerFriendly: true,
      note: 'Beginner half-court, no pressure',
    },
    {
      id: 'demo-game-hosted',
      creatorId: DEMO_USER.id,
      courtId: 'demo-court-2',
      sport: 'Basketball',
      playFormat: 'full_court',
      courtArea: 'full',
      startTime: nextAt(19, 0, 20 * 60, now),
      endTime: new Date(new Date(nextAt(19, 0, 20 * 60, now)).getTime() + 90 * 60_000).toISOString(),
      durationMinutes: 90,
      status: 'open',
      playersNeeded: 10,
      participantCount: hostedPlayers.length,
      participantIds: hostedPlayers.map(player => player.id),
      comfortLevel: 'intermediate',
      beginnerFriendly: false,
      note: 'Evening run with the regular crew',
    },
  ]

  return {
    seededAt: new Date(now).toISOString(),
    user: structuredClone(DEMO_USER),
    courts,
    games,
    queue: [
      {
        id: 'demo-queue-1',
        userId: DEMO_USER.id,
        courtId: 'demo-court-2',
        position: 1,
        joinedAt: atOffset(-12, now),
        confirmDeadline: atOffset(8, now),
        extensionUsed: false,
        status: 'waiting',
      },
    ],
    checkedInCourtIds: [],
    participants: {
      'demo-game-live': livePlayers,
      'demo-game-beginner': beginnerPlayers,
      'demo-game-hosted': hostedPlayers,
    },
  }
}

function isFresh(state: DemoState): boolean {
  const seededAt = new Date(state.seededAt).getTime()
  return Number.isFinite(seededAt) && Date.now() - seededAt < 12 * 60 * 60_000
}

function loadState(): DemoState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw) as DemoState
      if (parsed && Array.isArray(parsed.courts) && Array.isArray(parsed.games) && isFresh(parsed)) {
        return parsed
      }
    }
  } catch {
    // A damaged demo save should never block the demo; fall through to a reseed.
  }
  const fresh = createDemoState()
  saveState(fresh)
  return fresh
}

function saveState(state: DemoState): void {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state))
  } catch {
    // Private browsing can refuse storage. The in-memory copy still works for
    // the current page through the module-level cache below.
  }
  cachedState = state
}

let cachedState: DemoState | null = null

function state(): DemoState {
  if (!cachedState || !isFresh(cachedState)) cachedState = loadState()
  return cachedState
}

function update<T>(work: (draft: DemoState) => T): T {
  const draft = structuredClone(state())
  const result = work(draft)
  saveState(draft)
  return structuredClone(result)
}

function read<T>(work: (current: DemoState) => T): T {
  return structuredClone(work(state()))
}

function requireGame(draft: DemoState, id: string): GamePost {
  const game = draft.games.find(item => item.id === id && item.status !== 'cancelled')
  if (!game) throw new Error('That game is no longer on the board.')
  return game
}

function requireCourt(draft: DemoState, id: string): Court {
  const court = draft.courts.find(item => item.id === id)
  if (!court) throw new Error('That court is no longer listed.')
  return court
}

function requireQueueEntry(draft: DemoState, id: string): QueueEntry {
  const entry = draft.queue.find(item => item.id === id)
  if (!entry) throw new Error('That queue place is no longer active.')
  return entry
}

function syncParticipantCount(game: GamePost): void {
  game.participantCount = game.participantIds?.length ?? game.participantCount ?? 0
}

export const demoApi = {
  /** Start (or resume) the seeded demo and return its sample user. */
  start(): User {
    return read(current => current.user)
  },

  /** Throw away local demo changes and reseed relative to right now. */
  reset(): User {
    const fresh = createDemoState()
    saveState(fresh)
    return structuredClone(fresh.user)
  },

  async courts(_token: string): Promise<Court[]> {
    return read(current => current.courts)
  },

  async games(_token: string, sport?: string): Promise<GamePost[]> {
    return read(current => current.games
      .filter(game => game.status !== 'cancelled')
      .filter(game => !sport || game.sport.toLowerCase() === sport.toLowerCase())
      .sort((a, b) => a.startTime.localeCompare(b.startTime)))
  },

  async cancelledGames(_token: string): Promise<GamePost[]> {
    return []
  },

  async game(_token: string, id: string): Promise<GamePostDetail> {
    return read(current => {
      const game = requireGame(current, id)
      const { participantCount: _ignored, ...rest } = game
      return { ...rest, participants: current.participants[id] ?? [] }
    })
  },

  async createGame(_token: string, body: CreateGamePost): Promise<GamePost> {
    return update(draft => {
      const court = requireCourt(draft, body.courtId)
      if (court.scheduleStatus !== 'open') {
        throw new Error('That court is not open for a new game right now. Pick another court or time.')
      }
      const start = new Date(body.startTime)
      if (!Number.isFinite(start.getTime())) throw new Error('Choose a valid game time.')
      const game: GamePost = {
        id: `demo-game-${Date.now()}`,
        creatorId: draft.user.id,
        courtId: body.courtId,
        sport: body.sport,
        playFormat: body.playFormat,
        courtArea: body.playFormat === 'half_court' ? 'half_a' : 'full',
        startTime: start.toISOString(),
        endTime: new Date(start.getTime() + body.durationMinutes * 60_000).toISOString(),
        durationMinutes: body.durationMinutes,
        status: 'open',
        playersNeeded: body.playersNeeded,
        participantCount: 1,
        participantIds: [draft.user.id],
        comfortLevel: body.comfortLevel,
        beginnerFriendly: body.beginnerFriendly,
        note: body.note?.trim() || null,
      }
      draft.games.push(game)
      draft.participants[game.id] = [{
        id: draft.user.id,
        displayName: draft.user.displayName ?? 'Alex',
        comfortLevel: body.comfortLevel,
      }]
      return game
    })
  },

  async joinGame(_token: string, id: string): Promise<GamePost> {
    return update(draft => {
      const game = requireGame(draft, id)
      game.participantIds ??= []
      if (game.participantIds.includes(draft.user.id)) return game
      if (game.participantIds.length >= game.playersNeeded) {
        throw new Error('That game just filled up. Try another game or post your own.')
      }
      game.participantIds.push(draft.user.id)
      draft.participants[id] = [
        ...(draft.participants[id] ?? []),
        { id: draft.user.id, displayName: draft.user.displayName ?? 'Alex', comfortLevel: game.comfortLevel },
      ]
      syncParticipantCount(game)
      return game
    })
  },

  async leaveGame(_token: string, id: string): Promise<GamePost> {
    return update(draft => {
      const game = requireGame(draft, id)
      if (game.creatorId === draft.user.id) {
        throw new Error('You are hosting this game. Cancel it instead of leaving.')
      }
      game.participantIds = (game.participantIds ?? []).filter(playerId => playerId !== draft.user.id)
      draft.participants[id] = (draft.participants[id] ?? []).filter(player => player.id !== draft.user.id)
      syncParticipantCount(game)
      return game
    })
  },

  async deleteGame(_token: string, id: string): Promise<void> {
    update(draft => {
      const game = requireGame(draft, id)
      if (game.creatorId !== draft.user.id) throw new Error('Only the host can cancel this game.')
      game.status = 'cancelled'
    })
  },

  async joinCourtQueue(_token: string, courtId: string): Promise<QueueEntry> {
    return update(draft => {
      const court = requireCourt(draft, courtId)
      if (court.scheduleStatus !== 'open') throw new Error('That court is unavailable right now.')
      if (court.currentOccupancy < court.capacity) {
        throw new Error('That court still has open spots. Check in instead of joining the line.')
      }
      const existing = draft.queue.find(entry => entry.courtId === courtId)
      if (existing) throw new Error('You are already in line for that court.')
      const entry: QueueEntry = {
        id: `demo-queue-${Date.now()}`,
        userId: draft.user.id,
        courtId,
        position: 3,
        joinedAt: new Date().toISOString(),
        extensionUsed: false,
        status: 'waiting',
      }
      draft.queue.push(entry)
      return entry
    })
  },

  async myQueue(_token: string): Promise<QueueEntry[]> {
    return read(current => current.queue)
  },

  async confirmQueue(_token: string, id: string): Promise<QueueEntry> {
    return update(draft => {
      const entry = requireQueueEntry(draft, id)
      entry.status = 'confirmed'
      entry.confirmDeadline = null
      entry.arrivalDeadline = atOffset(10)
      return entry
    })
  },

  async extendQueue(_token: string, id: string): Promise<QueueEntry> {
    return update(draft => {
      const entry = requireQueueEntry(draft, id)
      if (entry.extensionUsed) throw new Error('You already used your five extra minutes.')
      entry.extensionUsed = true
      const base = entry.arrivalDeadline ? new Date(entry.arrivalDeadline).getTime() : Date.now()
      entry.arrivalDeadline = new Date(base + 5 * 60_000).toISOString()
      return entry
    })
  },

  async checkInQueue(_token: string, id: string): Promise<QueueEntry> {
    return update(draft => {
      const entry = requireQueueEntry(draft, id)
      const court = requireCourt(draft, entry.courtId)
      entry.status = 'checked_in'
      if (!draft.checkedInCourtIds.includes(court.id)) {
        draft.checkedInCourtIds.push(court.id)
        court.currentOccupancy = Math.min(court.capacity, court.currentOccupancy + 1)
      }
      draft.queue = draft.queue.filter(item => item.id !== id)
      return entry
    })
  },

  async leaveQueue(_token: string, id: string): Promise<void> {
    update(draft => {
      requireQueueEntry(draft, id)
      draft.queue = draft.queue.filter(entry => entry.id !== id)
    })
  },

  async checkInCourt(_token: string, courtId: string): Promise<{ courtId: string }> {
    return update(draft => {
      const court = requireCourt(draft, courtId)
      if (court.scheduleStatus !== 'open') throw new Error('That court is unavailable right now.')
      if (draft.checkedInCourtIds.includes(courtId)) {
        throw new Error(`You are already checked in at ${court.name}.`)
      }
      if (court.currentOccupancy >= court.capacity) {
        throw new Error('That court is full. Join the line and we will offer you the next spot.')
      }
      court.currentOccupancy += 1
      draft.checkedInCourtIds.push(courtId)
      return { courtId }
    })
  },

  async updateProfile(
    _token: string,
    profile: Pick<User, 'displayName' | 'year' | 'sports'>,
  ): Promise<User> {
    return update(draft => {
      draft.user = { ...draft.user, ...profile }
      return draft.user
    })
  },
}
