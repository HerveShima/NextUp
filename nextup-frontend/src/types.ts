export interface User {
  id: string
  email: string
  displayName?: string | null
  year?: string | null
  sports?: Array<{ sport: string; comfortLevel: string; openToLearning?: boolean }>
}

export interface AuthResponse {
  token: string
  user: User
}

export interface Court {
  id: string
  name: string
  sportType: string
  capacity: number
  currentOccupancy: number
  scheduleStatus: 'open' | 'booked' | 'in_session' | string
  relevantScheduleBlock?: {
    startTime?: string
    endTime?: string
    title?: string
    eventName?: string
    courtArea?: string | null
  } | null
  facilityOpen?: boolean
  facilityHoursToday?: string
  facilityWeeklyHours?: string
}

export interface GamePost {
  id: string
  creatorId: string
  courtId: string
  sport: string
  playFormat?: 'full_court' | 'half_court'
  courtArea?: 'full' | 'half_a' | 'half_b' | string
  startTime: string
  endTime?: string
  durationMinutes?: number
  status?: 'open' | 'cancelled' | string
  playersNeeded: number
  participantCount?: number
  participantIds?: string[]
  comfortLevel: string
  beginnerFriendly: boolean
  note?: string | null
}

export interface GamePostDetail extends Omit<GamePost, 'participantCount'> {
  participants: Array<{ id: string; displayName?: string | null; comfortLevel?: string | null }>
}

export interface QueueEntry {
  id: string
  userId: string
  courtId: string
  position: number
  joinedAt: string
  earliestAvailableAt?: string | null
  confirmDeadline?: string | null
  arrivalDeadline?: string | null
  extensionUsed: boolean
  status: 'waiting' | 'confirmed' | 'checked_in' | 'expired' | string
}

export interface CreateGamePost {
  courtId: string
  sport: string
  playFormat: 'full_court' | 'half_court'
  startTime: string
  durationMinutes: number
  playersNeeded: number
  comfortLevel: string
  beginnerFriendly: boolean
  note?: string
}
