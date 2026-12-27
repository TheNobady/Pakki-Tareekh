import type { Stop } from '../api/types'
import { shortDate } from '../dates'

const FIRST_STOP_DAY = 1
const LAST_STOP_DAY = 14
const LAST_DAY = 15

/** The stop starts on the day of the strip, or on the nearest day that is allowed. It can't start in the past. */
export const stopDayFor = (day: number, currentDay = 0) =>
  Math.min(Math.max(day, currentDay, FIRST_STOP_DAY), LAST_STOP_DAY)

export const isStopped = (stops: Stop[], balerId: string, day: number) =>
  stops.some((stop) => stop.balerId === balerId && day >= stop.fromDay && day < stop.fromDay + stop.days)

export function stopText({ fromDay, days }: Stop): string {
  const last = Math.min(fromDay + days - 1, LAST_DAY)
  return last === fromDay ? shortDate(fromDay) : `${shortDate(fromDay)} to ${shortDate(last)}`
}
