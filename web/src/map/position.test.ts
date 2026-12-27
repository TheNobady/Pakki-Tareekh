import { expect, test } from 'vitest'
import { toMap } from './position'

test('north is at the top and east is on the right', () => {
  expect(toMap({ x: 0, y: 45 })).toEqual({ x: 0, y: 0 })
  expect(toMap({ x: 45, y: 0 })).toEqual({ x: 450, y: 450 })
})
