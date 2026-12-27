import { Factory, Tractor } from 'lucide-react'
import type { LotState } from './lotState'
import { LOT_STATES } from './lotState'
import { LotMark } from './LotMark'

/** What the marks mean, and how many lots are in each state on the chosen day. */
export function MapLegend({ states }: { states: LotState[] }) {
  return (
    <ul className="flex flex-wrap gap-x-5 gap-y-2 text-sm">
      {LOT_STATES.map(({ state, name, hint }) => (
        <li key={state} className="flex items-center gap-2">
          <svg viewBox="-9 -9 18 18" className="size-5" aria-hidden="true">
            <LotMark state={state} />
          </svg>
          <span>
            {name}
            {hint}: <b>{states.filter((each) => each === state).length}</b>
          </span>
        </li>
      ))}
      <li className="flex items-center gap-2">
        <span className="rounded-full bg-night p-1 text-white">
          <Tractor size={14} />
        </span>
        Baler start point
      </li>
      <li className="flex items-center gap-2">
        <span className="rounded-full border border-ink bg-white p-1">
          <Factory size={14} />
        </span>
        Buyer
      </li>
    </ul>
  )
}
