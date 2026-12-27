import { expect, test } from 'vitest'
import type { Lot, LotPlan } from '../api/types'
import { countFields, fieldState } from './fieldState'

const lot: Lot = { id: 'L01', village: 'Keharpur', x: 0, y: 0, tonnes: 30, readyDay: 2, sowByDay: 8, callRank: 1 }
const work: LotPlan = { lotId: 'L01', balerId: 'B1', baleDay: 4, buyerId: 'MILL', liftDay: 5 }

test('a planned field goes from standing to green', () => {
  const at = (day: number) => fieldState(lot, work, day)
  expect([at(1), at(2), at(4.4), at(4.5), at(5.7), at(5.8), at(7)]).toEqual([
    'STANDING', 'READY', 'READY', 'BALED', 'BALED', 'CLEARED', 'GREEN',
  ])
})

test('a field that nobody empties runs out of time after its sow-by day', () => {
  expect(fieldState(lot, undefined, 8.9)).toBe('READY')
  expect(fieldState(lot, undefined, 9)).toBe('LATE')
  // Bales that no truck takes do not help.
  expect(fieldState(lot, { ...work, buyerId: null, liftDay: null }, 9)).toBe('LATE')
})

test('a lift on the last day of the season still counts at the end', () => {
  const last = { ...work, baleDay: 15, liftDay: 15 }
  expect(countFields([{ ...lot, sowByDay: 15 }], new Map([['L01', last]]), 16)).toEqual({ empty: 1, late: 0 })
})
