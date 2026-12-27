import type { BadDays, Buyer, Lot, LotDate, LotPlan, Season } from '../api/types'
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

/** How firm one farmer's date is. Empty for an early no. */
export function firmText(date: LotDate): string {
  if (date.clearByDay === null) return ''
  const word = date.pakki ? 'Pakki' : 'Kacchi, still provisional'
  return `${word}: held in ${date.percent} of 100 test seasons`
}

/** What the drivers said about a lot. Empty if nobody tapped it. */
export function tapText(lotId: string, taps: Season['taps']): string {
  const lifted = taps.lifted[lotId]
  const baled = taps.baled[lotId]
  if (lifted !== undefined) return `Driver: lifted on ${shortDate(lifted)}`
  return baled !== undefined ? `Driver: baled on ${shortDate(baled)}` : ''
}

/** The assumptions behind the dates, in words. */
export function badDaysText(rates: BadDays): string {
  return (
    `The plan is played through ${rates.seasons.toLocaleString('en-IN')} made-up seasons. ` +
    `In each one, every baler has a ${rates.breakdownChance}% chance to break for 1 to ${rates.breakdownMaxDays} days, ` +
    `there is a ${rates.wetDayChance}% chance of one wet day without work, ` +
    `each lot has a ${rates.lateLotChance}% chance to be ready 1 to ${rates.lateMaxDays} days late, ` +
    `and each day has a ${rates.missingTruckChance}% chance that one truck is missing. ` +
    `A date is pakki if it holds in at least ${rates.firmPercent} of 100. These rates are assumptions, not measurements.`
  )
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
