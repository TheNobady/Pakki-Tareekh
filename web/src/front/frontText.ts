import type { Season } from '../api/types'
import { km, tonnes } from '../board/planText'
import { stopText } from '../board/stops'

/** One line about the side that is on the screen. */
export function sideText(season: Season, firm: boolean): string {
  const today = season.todayPlan!
  const plan = season.plans[season.plans.length - 1]
  const stops = season.stops.map((stop) => `${stop.balerId} is down from ${stopText(stop)}. `).join('')
  if (!firm) {
    const late = today.lots.filter((lot) => lot.liftDay === null).length
    const result = late === 0 ? 'Every field is emptied in time.' : `${late} fields run out of time, with ${tonnes(today.strawLeftTonnes)} still on them.`
    return `${stops || 'First call, first served. '}${result}`
  }
  if (season.stops.length > 0) {
    const before = season.dates.filter((date) => date.oldClearByDay !== null).length
    const held = season.dates.filter((date) => date.status === 'HELD').length
    return `${stops}${held} of ${before} dates hold.`
  }
  const pakki = season.dates.filter((date) => date.pakki).length
  const planned = season.dates.filter((date) => date.clearByDay !== null).length
  return (
    `${planned} of ${season.data.lots.length} fields are planned in time, and ${pakki} of those dates are pakki. ` +
    `Total travel is ${km(plan.travelKm)}. First call first travels ${km(today.travelKm)} and leaves ${tonnes(today.strawLeftTonnes)}.`
  )
}
