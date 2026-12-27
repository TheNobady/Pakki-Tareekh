import type { Plan, PlanKind } from '../api/types'

export const PLAN_NAMES: Record<PlanKind, string> = {
  PHONE: 'First call first',
  URGENT: 'Urgent first',
  OURS: 'Our plan',
}

export const tonnes = (value: number) => `${value.toLocaleString('en-IN')} t`
export const km = (value: number) => `${Math.round(value).toLocaleString('en-IN')} km`

/** Compares our plan with the better manual plan. */
export function comparison(plans: Plan[]): string {
  const ours = plans.find((plan) => plan.kind === 'OURS')!
  const manual = plans
    .filter((plan) => plan.kind !== 'OURS')
    .reduce((best, plan) => (isBetter(plan, best) ? plan : best))
  return compare(ours, manual, ', the better manual plan')
}

/** Says plainly if ours is not better. note goes after the name of the manual plan. */
export function compare(ours: Plan, manual: Plan, note = ''): string {
  const name = PLAN_NAMES[manual.kind].toLowerCase()
  const moreCollected = manual.strawLeftTonnes - ours.strawLeftTonnes
  const straw =
    moreCollected > 0
      ? `Our plan collects ${tonnes(moreCollected)} more than ${name}${note}.`
      : `Our plan and ${name} leave the same amount of straw.`

  const extraKm = Math.round(ours.travelKm) - Math.round(manual.travelKm)
  const travel =
    extraKm === 0
      ? 'Both travel the same distance.'
      : `Ours travels ${km(Math.abs(extraKm))} ${extraKm > 0 ? 'more' : 'less'}.`

  return `${straw} ${travel}`
}

function isBetter(a: Plan, b: Plan) {
  return (
    a.strawLeftTonnes < b.strawLeftTonnes || (a.strawLeftTonnes === b.strawLeftTonnes && a.travelKm < b.travelKm)
  )
}
