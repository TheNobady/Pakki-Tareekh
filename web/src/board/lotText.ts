import type { Buyer, Lot, LotPlan } from '../api/types'
import { shortDate } from '../dates'

export const windowText = (lot: Lot) => `Baler can start ${shortDate(lot.readyDay)}, sow by ${shortDate(lot.sowByDay)}`

/** What the chosen plan does with one lot. */
export function workText(plan: LotPlan, buyers: Buyer[]): string {
  if (plan.baleDay === null) {
    return 'Not collected in this plan'
  }
  const baler = `Baler ${plan.balerId} on ${shortDate(plan.baleDay)}`
  if (plan.liftDay === null) {
    return `${baler}, but no truck in time`
  }
  const buyer = buyers.find((each) => each.id === plan.buyerId)?.name
  return `${baler}, truck on ${shortDate(plan.liftDay)} to ${buyer}`
}
