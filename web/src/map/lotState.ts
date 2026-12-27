import type { Lot, LotPlan, Plan } from '../api/types'

export type LotState = 'GROWING' | 'READY' | 'URGENT' | 'BALED' | 'CLEAR' | 'MISSED'

/** In the order a lot goes through them. */
export const LOT_STATES: { state: LotState; name: string; hint?: string }[] = [
  { state: 'GROWING', name: 'Growing' },
  { state: 'READY', name: 'Ready' },
  { state: 'URGENT', name: 'Urgent', hint: ', 2 days or fewer left' },
  { state: 'BALED', name: 'Packed' },
  { state: 'CLEAR', name: 'Clear' },
  { state: 'MISSED', name: 'Missed' },
]

/**
 * How a lot looks at the start of a day. The first rule that fits wins.
 * Work done on a day shows from the next day. Without a plan, no machine ever comes.
 */
export function lotState(lot: Lot, plan: LotPlan | undefined, day: number): LotState {
  const baleDay = plan?.baleDay ?? null
  const liftDay = plan?.liftDay ?? null

  if (day < lot.readyDay) return 'GROWING'
  if (liftDay !== null && day > liftDay) return 'CLEAR'
  if (day > lot.sowByDay) return 'MISSED'
  if (baleDay !== null && day > baleDay) return 'BALED'
  if (lot.sowByDay - day <= 2) return 'URGENT'
  return 'READY'
}

/** The state of every lot, in the same order as the lots. */
export function lotStates(lots: Lot[], plan: Plan | undefined, day: number): LotState[] {
  return lots.map((lot) =>
    lotState(
      lot,
      plan?.lots.find((each) => each.lotId === lot.id),
      day,
    ),
  )
}
