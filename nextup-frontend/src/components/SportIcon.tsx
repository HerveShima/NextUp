import type { SVGProps } from 'react'

export type Sport = 'basketball' | 'football' | 'soccer' | 'volleyball' | 'tennis' | 'badminton' | 'other'

export function sportKey(value?: string | null): Sport {
  const sport = value?.toLowerCase() ?? ''
  if (sport.includes('basket')) return 'basketball'
  if (sport.includes('football')) return 'football'
  if (sport.includes('soccer')) return 'soccer'
  if (sport.includes('volley')) return 'volleyball'
  if (sport.includes('tennis')) return 'tennis'
  if (sport.includes('badminton')) return 'badminton'
  return 'other'
}

export function SportIcon({ sport, ...props }: SVGProps<SVGSVGElement> & { sport?: string | null }) {
  const kind = sportKey(sport)
  const shared = { viewBox: '0 0 48 48', fill: 'none', stroke: 'currentColor', strokeWidth: 2.4, strokeLinecap: 'round' as const, strokeLinejoin: 'round' as const, 'aria-hidden': true as const, ...props }

  if (kind === 'football') return <svg {...shared}><path d="M9 33C4 26 9 13 20 9c7-3 16-1 20 4-1 10-8 19-18 23-5 2-10 1-13-3Z"/><path d="m15 18 17 13M18 15l5-2m-2 8 5-2m-2 8 5-2"/></svg>
  if (kind === 'basketball') return <svg {...shared}><circle cx="24" cy="24" r="18"/><path d="M24 6c-1 6-1 12 0 18s1 12 0 18M6 24c6-1 12-1 18 0s12 1 18 0M10 12c5 3 9 7 12 12m16 12c-5-3-9-7-12-12"/></svg>
  if (kind === 'soccer') return <svg {...shared}><circle cx="24" cy="24" r="18"/><path d="m24 14 7 5-3 8h-8l-3-8 7-5Zm-7 5-8-1m11 9-4 9m12-9 5 8m1-16 7-3m-9 11 6 5"/></svg>
  if (kind === 'volleyball') return <svg {...shared}><circle cx="24" cy="24" r="18"/><path d="M24 6c7 6 10 13 8 20m10-2c-8 0-15 4-18 10m-10 8c0-9 4-16 12-20M9 15c6 4 14 5 22 2"/></svg>
  if (kind === 'tennis' || kind === 'badminton') return <svg {...shared}><circle cx="24" cy="24" r="18"/><path d="M12 10c8 7 15 18 17 29M36 10c-8 7-15 18-17 29"/>{kind === 'badminton' && <path d="m18 9 12 4-5 7m5-7-1 9m-1-9 7 6"/>}</svg>
  return <svg {...shared}><circle cx="24" cy="24" r="18"/><path d="M24 6v36M6 24h36M11.3 11.3l25.4 25.4M36.7 11.3 11.3 36.7"/></svg>
}
