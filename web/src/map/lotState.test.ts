import { expect, test } from 'vitest'
import type { Lot, LotPlan } from '../api/types'
import { lotState } from './lotState'

const lot: Lot = { id: 'L01', village: 'Keharpur', x: 0, y: 0, tonnes: 20, readyDay: 3, sowByDay: 9, callRank: 1 }
const plan = (baleDay: number | null, liftDay: number | null): LotPlan => ({
  lotId: 'L01',
  balerId: baleDay === null ? null : 'B1',
  baleDay,
  buyerId: liftDay === null ? null : 'MILL',
  liftDay,
})

test.each([
  ['GROWING before the ready day', 2, plan(4, 6), 'GROWING'],
  ['READY from the ready day', 3, plan(4, 6), 'READY'],
  ['READY while the baler is working', 4, plan(4, 6), 'READY'],
  ['BALED the day after packing', 5, plan(4, 6), 'BALED'],
  ['CLEAR the day after the lift', 7, plan(4, 6), 'CLEAR'],
  ['CLEAR for the rest of the season', 15, plan(4, 6), 'CLEAR'],
  ['READY with 3 days left', 6, undefined, 'READY'],
  ['URGENT with 2 days left', 7, undefined, 'URGENT'],
  ['URGENT on the sow-by day', 9, undefined, 'URGENT'],
  ['MISSED after the sow-by day', 10, undefined, 'MISSED'],
  ['BALED, not URGENT, once it is packed', 8, plan(4, null), 'BALED'],
  ['MISSED if it is packed but never lifted', 10, plan(4, null), 'MISSED'],
  ['CLEAR at the end if it is lifted on the last day', 16, plan(14, 15), 'CLEAR'],
])('%s', (_, day, lotPlan, expected) => {
  expect(lotState(lot, lotPlan, day)).toBe(expected)
})
