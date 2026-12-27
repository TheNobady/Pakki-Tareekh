import type { Buyer, Lot, LotDate, LotPlan } from '../api/types'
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

/** What a repair did to one farmer's date. Empty before any repair, or if nothing changed for them. */
export function changeText(date: LotDate): string {
  if (date.status === 'HELD') return 'Date holds'
  if (date.status === 'MOVED') return `Date moved from ${shortDate(date.oldClearByDay!)} to ${shortDate(date.clearByDay!)}`
  if (date.status === 'REFUSED' && date.oldClearByDay !== null) {
    return `Date lost, it was ${shortDate(date.oldClearByDay)}`
  }
  return ''
}
