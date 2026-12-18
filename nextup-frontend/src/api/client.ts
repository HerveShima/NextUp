import type { AuthResponse, Court, CreateGamePost, GamePost, GamePostDetail, QueueEntry } from '../types'

const API_BASE = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '')

async function request<T>(path: string, token?: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  if (init.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json')
  if (token) headers.set('Authorization', `Bearer ${token}`)

  const response = await fetch(`${API_BASE}${path}`, { ...init, headers })
  if (!response.ok) {
    let message = `Request failed (${response.status})`
    try {
      const body = await response.json() as { message?: string; error?: string; path?: string }
      if (response.status >= 500) {
        message = `The server couldn't complete this request${body.path ? ` (${body.path})` : ''}. Please try again; if it keeps happening, check the backend log.`
      } else {
        message = body.message ?? body.error ?? message
      }
    } catch {
      // Keep the status message when the backend response has no JSON body.
    }
    throw new Error(message)
  }
  if (response.status === 204 || response.headers.get('content-length') === '0') return undefined as T
  const text = await response.text()
  return text ? JSON.parse(text) as T : undefined as T
}

export const api = {
  requestOtp: (email: string) => request<{ message: string }>('/api/auth/request-otp', undefined, {
    method: 'POST', body: JSON.stringify({ email }),
  }),
  verifyOtp: (email: string, otp: string) => request<AuthResponse>('/api/auth/verify-otp', undefined, {
    method: 'POST', body: JSON.stringify({ email, otp }),
  }),
  courts: (token: string) => request<Court[]>('/api/courts', token),
  games: (token: string, sport?: string) => {
    const query = sport ? `?sport=${encodeURIComponent(sport)}` : ''
    return request<GamePost[]>(`/api/games${query}`, token)
  },
  cancelledGames: (token: string) => request<GamePost[]>('/api/games/cancellations', token),
  updateProfile: (token: string, profile: Pick<import('../types').User, 'displayName' | 'year' | 'sports'>) => request<import('../types').User>('/api/users/me', token, {
    method: 'PUT', body: JSON.stringify(profile),
  }),
  game: (token: string, id: string) => request<GamePostDetail>(`/api/games/${id}`, token),
  createGame: (token: string, body: CreateGamePost) => request<GamePost>('/api/games', token, {
    method: 'POST', body: JSON.stringify(body),
  }),
  joinGame: (token: string, id: string) => request<GamePost>(`/api/games/${id}/join`, token, { method: 'POST' }),
  leaveGame: (token: string, id: string) => request<GamePost>(`/api/games/${id}/leave`, token, { method: 'POST' }),
  deleteGame: (token: string, id: string) => request<void>(`/api/games/${id}`, token, { method: 'DELETE' }),
  joinCourtQueue: (token: string, courtId: string, earliestAvailableAt?: string) => request<QueueEntry>(
    `/api/courts/${courtId}/queue`, token, {
      method: 'POST',
      ...(earliestAvailableAt ? { body: JSON.stringify({ earliestAvailableAt }) } : {}),
    },
  ),
  myQueue: (token: string) => request<QueueEntry[]>('/api/queue/me', token),
  confirmQueue: (token: string, id: string) => request<QueueEntry>(`/api/queue/${id}/confirm`, token, { method: 'POST' }),
  extendQueue: (token: string, id: string) => request<QueueEntry>(`/api/queue/${id}/extend`, token, { method: 'POST' }),
  checkInQueue: (token: string, id: string) => request<QueueEntry>(`/api/queue/${id}/checkin`, token, { method: 'POST' }),
  leaveQueue: (token: string, id: string) => request<void>(`/api/queue/${id}`, token, { method: 'DELETE' }),
  checkInCourt: (token: string, courtId: string) => request<unknown>(`/api/courts/${courtId}/checkins`, token, { method: 'POST' }),
}
