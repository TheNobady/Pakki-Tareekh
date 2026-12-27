import type { LotDate } from '../api/types'
import { calendarDay } from '../dates'

/** What the calendar page on a field says. */
export type Face = { kind: 'ASK' | 'PAKKI' | 'KACCHI' | 'NO'; head: string; big: string }

export const ASK: Face = { kind: 'ASK', head: 'When', big: '?' }

export function faceOf(date: LotDate): Face {
  if (date.clearByDay === null) return { kind: 'NO', head: 'Early', big: 'No' }
  const { dayNumber, month } = calendarDay(date.clearByDay)
  return { kind: date.pakki ? 'PAKKI' : 'KACCHI', head: month.slice(0, 3), big: dayNumber }
}
