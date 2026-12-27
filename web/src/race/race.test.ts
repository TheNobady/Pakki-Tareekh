import { expect, test } from 'vitest'
import type { Lot, LotPlan, MockData, Plan } from '../api/types'
import { balerPlaces, kmUntil, prepare, tonnesMissedUntil } from './race'

// The same 3-lot season as ThreeLotSeasonTest.java, so the totals are already checked by hand there.
const lot = (id: string, x: number, tonnes: number, sowByDay: number, callRank: number): Lot => ({
  id,
  village: 'Keharpur',
  x,
  y: 0,
  tonnes,
  readyDay: 1,
  sowByDay,
  callRank,
})
const data: MockData = {
  seed: 0,
  level: 'FEW',
  villages: [],
  lots: [lot('L01', 5, 27, 5, 1), lot('L02', 25, 18, 5, 2), lot('L03', 30, 36, 1, 3)],
  buyers: [{ id: 'MILL', name: 'Mill', x: 20, y: 0, dailyTonnes: 100, totalTonnes: 1000 }],
  balers: [{ id: 'B1', x: 0, y: 0 }],
  trucks: 1,
}
const work = (lotId: string, baleDay: number | null, liftDay: number | null): LotPlan => ({
  lotId,
  balerId: baleDay === null ? null : 'B1',
  baleDay,
  buyerId: liftDay === null ? null : 'MILL',
  liftDay,
})
const plan = (...lots: LotPlan[]): Plan => ({
  kind: 'PHONE',
  lots,
  strawLeftTonnes: 0,
  travelKm: 0,
  provenBest: false,
  search: null,
})
const phone = plan(work('L01', 1, 1), work('L02', 1, 2), work('L03', null, null))
const urgent = plan(work('L01', 2, 2), work('L02', 2, 3), work('L03', 1, 1))

test('the final travel matches the hand calculation', () => {
  expect(kmUntil(prepare(data, phone), 16)).toBeCloseTo(175.5)
  expect(kmUntil(prepare(data, urgent), 16)).toBeCloseTo(318.5)
})

test('travel grows during the day', () => {
  // Day 1 of first call first: 117 truck km for L01, and 32.5 baler km.
  const runner = prepare(data, phone)
  expect(kmUntil(runner, 1)).toBe(0)
  expect(kmUntil(runner, 1.5)).toBeCloseTo(149.5 / 2)
  expect(kmUntil(runner, 2)).toBeCloseTo(149.5)
})

test('straw counts as missed the day after the sow-by day', () => {
  expect(tonnesMissedUntil(data.lots, phone, 1.9)).toBe(0)
  expect(tonnesMissedUntil(data.lots, phone, 2)).toBe(36)
  expect(tonnesMissedUntil(data.lots, urgent, 16)).toBe(0)
})

test('a baler moves from lot to lot, then waits', () => {
  // Day 1 of first call first: km 0 to km 5 in the first half, then on to km 25.
  const runner = prepare(data, phone)
  const x = (time: number) => balerPlaces(runner, time)[0].x
  expect(x(0.5)).toBe(0)
  expect(x(1.25)).toBeCloseTo(2.5)
  expect(x(1.5)).toBeCloseTo(5)
  expect(x(1.75)).toBeCloseTo(15)
  expect(x(2)).toBeCloseTo(25)
  expect(x(16)).toBeCloseTo(25)
})
