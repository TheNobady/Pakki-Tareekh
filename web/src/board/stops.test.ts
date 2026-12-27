import { expect, test } from 'vitest'
import { isStopped, stopDayFor, stopText } from './stops'

test('a stop can only start on days 1 to 14', () => {
  expect([0, 1, 5, 14, 15, 16].map((day) => stopDayFor(day))).toEqual([1, 1, 5, 14, 14, 14])
})

test('a stop covers its own baler, from its first to its last day', () => {
  const stops = [{ balerId: 'B1', fromDay: 5, days: 4 }]
  expect([4, 5, 8, 9].map((day) => isStopped(stops, 'B1', day))).toEqual([false, true, true, false])
  expect(isStopped(stops, 'B2', 5)).toBe(false)
})

test('a stop reads as dates, and ends with the season', () => {
  expect(stopText({ balerId: 'B1', fromDay: 5, days: 4 })).toBe('25 Oct to 28 Oct')
  expect(stopText({ balerId: 'B1', fromDay: 5, days: 1 })).toBe('25 Oct')
  expect(stopText({ balerId: 'B1', fromDay: 14, days: 7 })).toBe('3 Nov to 4 Nov')
})

test('a stop never starts before the day the season is on', () => {
  expect(stopDayFor(3, 6)).toBe(6)
  expect(stopDayFor(9, 6)).toBe(9)
})
