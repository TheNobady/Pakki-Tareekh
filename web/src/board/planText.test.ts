import { expect, test } from 'vitest'
import type { Plan, PlanKind } from '../api/types'
import { comparison } from './planText'

const plan = (kind: PlanKind, strawLeftTonnes: number, travelKm: number): Plan => ({
  kind,
  strawLeftTonnes,
  travelKm,
  lots: [],
  provenBest: false,
})

test('compares with the manual plan that leaves less straw', () => {
  expect(comparison([plan('PHONE', 90, 100), plan('URGENT', 60, 200), plan('OURS', 50, 180)])).toBe(
    'Our plan collects 10 t more than urgent first, the better manual plan. Ours travels 20 km less.',
  )
})

test('says so when our plan travels further', () => {
  expect(comparison([plan('PHONE', 90, 100), plan('URGENT', 60, 200), plan('OURS', 50, 1450)])).toContain(
    'Ours travels 1,250 km more.',
  )
})

test('says so when the straw is a tie, and compares with the shorter manual plan', () => {
  expect(comparison([plan('PHONE', 0, 300), plan('URGENT', 0, 400), plan('OURS', 0, 250)])).toBe(
    'Our plan and first call first leave the same amount of straw. Ours travels 50 km less.',
  )
})
