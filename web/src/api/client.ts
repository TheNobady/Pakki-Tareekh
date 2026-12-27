import type { Driver, Farmer, Level, Season, Stop } from './types'

/** An error with a message that can go on the screen. */
export class ApiError extends Error {
  readonly code: string

  constructor(code: string, message: string) {
    super(message)
    this.code = code
  }
}

export function createSeason(level: Level): Promise<Season> {
  return post('/api/seasons', { level })
}

export function getSeason(id: string): Promise<Season> {
  return request(`/api/seasons/${encodeURIComponent(id)}`)
}

export function makePlans(id: string): Promise<Season> {
  return post(`/api/seasons/${encodeURIComponent(id)}/plans`)
}

export function giveDates(id: string): Promise<Season> {
  return post(`/api/seasons/${encodeURIComponent(id)}/dates`)
}

export function stopBaler(id: string, stop: Stop): Promise<Season> {
  return post(`/api/seasons/${encodeURIComponent(id)}/stops`, stop)
}

export function getFarmer(token: string): Promise<Farmer> {
  return request(`/api/farmer/${encodeURIComponent(token)}`)
}

export function moveSeason(id: string, day: number): Promise<Season> {
  return post(`/api/seasons/${encodeURIComponent(id)}/day`, { day })
}

export function getDriver(token: string): Promise<Driver> {
  return request(`/api/driver/${encodeURIComponent(token)}`)
}

/** done is false to undo a tap. */
export function tapJob(token: string, lotId: string, done: boolean): Promise<Driver> {
  return post(`/api/driver/${encodeURIComponent(token)}/taps`, { lotId, done })
}

export function reportBreakdown(token: string, days: number): Promise<Driver> {
  return post(`/api/driver/${encodeURIComponent(token)}/breakdown`, { days })
}

function post<T>(path: string, body?: object): Promise<T> {
  return request(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: body && JSON.stringify(body),
  })
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response
  try {
    response = await fetch(path, init)
  } catch {
    throw new ApiError('OFFLINE', 'We could not reach the server. Check your connection and try again.')
  }
  // If the host itself fails, the answer may not be JSON.
  const body = await response.json().catch(() => null)
  if (!response.ok || body === null) {
    throw new ApiError(body?.code ?? 'UNKNOWN', body?.detail ?? 'Something went wrong on the server. Try again.')
  }
  return body
}
