import { expect, test } from 'vitest'
import { calendarDay, longDate } from './dates'

test('day 0 is 20 October 2026', () => {
  expect(calendarDay(0)).toEqual({ dayNumber: '20', month: 'October', weekday: 'Tuesday' })
})

test('the season runs into November', () => {
  expect(calendarDay(15)).toEqual({ dayNumber: '4', month: 'November', weekday: 'Wednesday' })
})

test('dates can be in Hindi', () => {
  expect(longDate(8, 'hi-IN')).toBe('बुधवार, 28 अक्टूबर')
  expect(longDate(8)).toBe('Wednesday, 28 October')
})
