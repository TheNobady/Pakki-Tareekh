import type { Lot, MockData, Plan } from '../api/types'

type Place = { x: number; y: number }

/** One plan, prepared so that any moment of the race is quick to draw. */
export type Runner = {
  plan: Plan
  /** Truck and baler km for each day. */
  kmByDay: number[]
  /** For each baler, for each day: where it starts, then the lots it visits. */
  balerStops: Place[][][]
}

const DAYS = 16
const TONNES_PER_TRIP = 9
// The same road factor as the API. At the end of the race the total must match the API's result.
const roadKm = (a: Place, b: Place) => Math.hypot(a.x - b.x, a.y - b.y) * 1.3

export function prepare(data: MockData, plan: Plan): Runner {
  const lotOf = new Map(data.lots.map((lot) => [lot.id, lot]))
  const buyerOf = new Map(data.buyers.map((buyer) => [buyer.id, buyer]))
  const kmByDay = Array<number>(DAYS).fill(0)

  for (const { lotId, buyerId, liftDay } of plan.lots) {
    if (liftDay !== null && buyerId !== null) {
      const lot = lotOf.get(lotId)!
      const trips = Math.ceil(lot.tonnes / TONNES_PER_TRIP)
      kmByDay[liftDay] += 2 * trips * roadKm(lot, buyerOf.get(buyerId)!)
    }
  }

  const balerStops = data.balers.map((baler) => {
    let place: Place = baler
    return kmByDay.map((_, day) => {
      const today = plan.lots.filter((each) => each.balerId === baler.id && each.baleDay === day)
      const stops = [place, ...nearestFirst(place, today.map((each) => lotOf.get(each.lotId)!))]
      for (let i = 1; i < stops.length; i++) {
        kmByDay[day] += roadKm(stops[i - 1], stops[i])
      }
      place = stops[stops.length - 1]
      return stops
    })
  })

  return { plan, kmByDay, balerStops }
}

function nearestFirst(start: Place, lots: Lot[]): Lot[] {
  const left = [...lots]
  const route: Lot[] = []
  let place = start
  while (left.length > 0) {
    const nearest = left.reduce((best, lot) => (roadKm(place, lot) < roadKm(place, best) ? lot : best))
    route.push(nearest)
    left.splice(left.indexOf(nearest), 1)
    place = nearest
  }
  return route
}

// Time counts days: 2.5 is the middle of day 2, and 16 is the end of the season.

/** Km travelled so far. During a day, its km are added little by little. */
export function kmUntil(runner: Runner, time: number): number {
  return runner.kmByDay.reduce((sum, km, day) => sum + km * Math.min(Math.max(time - day, 0), 1), 0)
}

/** Tonnes whose sow-by day has passed without a truck. */
export function tonnesMissedUntil(lots: Lot[], plan: Plan, time: number): number {
  const lifted = new Set(plan.lots.filter((each) => each.liftDay !== null).map((each) => each.lotId))
  return lots
    .filter((lot) => !lifted.has(lot.id) && Math.floor(time) > lot.sowByDay)
    .reduce((sum, lot) => sum + lot.tonnes, 0)
}

/** Where each baler is. It spends an equal part of the day on the way to each lot. */
export function balerPlaces(runner: Runner, time: number): Place[] {
  const day = Math.min(Math.floor(time), DAYS - 1)
  return runner.balerStops.map((days) => {
    const stops = days[day]
    const progress = (time - day) * (stops.length - 1)
    const leg = Math.min(Math.floor(progress), stops.length - 2)
    if (leg < 0) {
      return stops[0] // No work today.
    }
    const [from, to] = [stops[leg], stops[leg + 1]]
    const part = progress - leg
    return { x: from.x + (to.x - from.x) * part, y: from.y + (to.y - from.y) * part }
  })
}
