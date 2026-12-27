import { expect, test } from 'vitest'
import { dotsPerDay, fallingDots } from './seasonDots'

test('200 dots stand for all test seasons', () => {
  expect(dotsPerDay([0, 1000, 800, 0], 2000)).toEqual([0, 100, 80, 0])
})

test('every dot falls once, and into its own day', () => {
  const dots = fallingDots([2, 0, 3])
  expect(dots).toHaveLength(5)
  expect(dots.filter((dot) => dot.day === 2).map((dot) => dot.place).sort()).toEqual([0, 1, 2])
})
