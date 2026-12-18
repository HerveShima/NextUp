import assert from 'node:assert/strict'
import test from 'node:test'
import { createDemoState, demoApi } from './demoApi.ts'

// The demo adapter persists to localStorage in the browser. Provide the small
// slice it uses so the same code can run under Node's test runner.
const store = new Map<string, string>()
Object.defineProperty(globalThis, 'localStorage', {
  value: {
    getItem: (key: string) => store.get(key) ?? null,
    setItem: (key: string, value: string) => store.set(key, value),
    removeItem: (key: string) => store.delete(key),
  },
})

test('seed data covers open, full, and in-session courts plus live and upcoming games', () => {
  const state = createDemoState(Date.parse('2026-12-17T18:00:00Z'))
  assert.equal(state.courts.length, 3)
  assert.deepEqual(state.courts.map(court => court.scheduleStatus), ['open', 'open', 'in_session'])
  assert.equal(state.courts[1].currentOccupancy, state.courts[1].capacity)
  assert.equal(state.games.length, 3)
  assert.equal(state.queue[0].status, 'waiting')
  assert.ok(state.queue[0].confirmDeadline)
})

test('demo loop: join and leave a game, create a game, check in, and work the queue', async () => {
  demoApi.reset()
  const token = 'demo'

  const joined = await demoApi.joinGame(token, 'demo-game-live')
  assert.equal(joined.participantCount, 8)
  const left = await demoApi.leaveGame(token, 'demo-game-live')
  assert.equal(left.participantCount, 7)

  const created = await demoApi.createGame(token, {
    courtId: 'demo-court-1',
    sport: 'Basketball',
    playFormat: 'half_court',
    startTime: new Date(Date.now() + 3 * 60 * 60_000).toISOString(),
    durationMinutes: 60,
    playersNeeded: 6,
    comfortLevel: 'casual',
    beginnerFriendly: true,
    note: 'Demo test game',
  })
  assert.equal(created.participantCount, 1)
  assert.equal(created.courtArea, 'half_a')

  await demoApi.checkInCourt(token, 'demo-court-1')
  const courts = await demoApi.courts(token)
  assert.equal(courts.find(court => court.id === 'demo-court-1')?.currentOccupancy, 7)
  await assert.rejects(() => demoApi.checkInCourt(token, 'demo-court-1'), /already checked in/)

  const confirmed = await demoApi.confirmQueue(token, 'demo-queue-1')
  assert.equal(confirmed.status, 'confirmed')
  const extended = await demoApi.extendQueue(token, 'demo-queue-1')
  assert.equal(extended.extensionUsed, true)
  await demoApi.checkInQueue(token, 'demo-queue-1')
  assert.deepEqual(await demoApi.myQueue(token), [])
})

test('demo profile save and reset restore the sample user', async () => {
  demoApi.reset()
  const saved = await demoApi.updateProfile('demo', {
    displayName: 'Alex P.',
    year: 'Senior',
    sports: [{ sport: 'Basketball', comfortLevel: 'intermediate', openToLearning: false }],
  })
  assert.equal(saved.displayName, 'Alex P.')
  assert.equal(demoApi.reset().displayName, 'Alex')
})
