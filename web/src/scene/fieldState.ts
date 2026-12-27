import type { Lot, LotPlan } from '../api/types'

/** GREEN is a cleared field where the wheat already grows. LATE ran out of time. */
export type FieldState = 'STANDING' | 'READY' | 'BALED' | 'CLEARED' | 'GREEN' | 'LATE'

/** The part of a day after which the work of that day shows. */
const BALED_AT = 0.5
export const LIFTED_AT = 0.72

/** How a field looks at a moment. day has a fraction, so 5.5 is the middle of day 5. */
export function fieldState(lot: Lot, work: LotPlan | undefined, day: number): FieldState {
  const baleDay = work?.baleDay ?? null
  const liftDay = work?.liftDay ?? null
  if (liftDay !== null && day >= liftDay + LIFTED_AT) return day > liftDay + 1.6 ? 'GREEN' : 'CLEARED'
  if (liftDay === null && day >= lot.sowByDay + 1) return 'LATE'
  if (baleDay !== null && day >= baleDay + BALED_AT) return 'BALED'
  return day < lot.readyDay ? 'STANDING' : 'READY'
}

/** The sky is as grey as it gets once this many fields ran out of time. */
export const FULL_HAZE = 7

export function countFields(lots: Lot[], work: Map<string, LotPlan>, day: number) {
  const states = lots.map((lot) => fieldState(lot, work.get(lot.id), day))
  return {
    empty: states.filter((state) => state === 'CLEARED' || state === 'GREEN').length,
    late: states.filter((state) => state === 'LATE').length,
  }
}
