import type { LotDate, MockData, Plan, Season } from '../api/types'
import { LotMark } from '../map/LotMark'
import { LOT_STATES, type LotState } from '../map/lotState'
import { shortDate } from '../dates'
import { Stamp } from '../ui/Stamp'
import { changeText, firmText, tapText, windowText, workText } from './lotText'
import { tonnes } from './planText'

type Props = {
  data: MockData
  plan: Plan | undefined
  states: LotState[]
  selectedLot: string | null
  onSelect: (lotId: string | null) => void
  dates: LotDate[]
  taps: Season['taps']
}

/** The same facts as the map, in words. Choosing a lot marks it on the map. */
export function LotList({ data, plan, states, selectedLot, onSelect, dates, taps }: Props) {
  return (
    <div>
      <h2 className="font-bold">Straw lots</h2>
      <p className="text-sm">
        {dates.length > 0 ? "Choose a lot to see its farmer's date and QR code." : 'Choose a lot to find it on the map.'}
      </p>
      <a
        href="#after-lots"
        className="sr-only focus:not-sr-only focus:flex focus:min-h-11 focus:items-center focus:underline"
      >
        Skip the lot list
      </a>
      {/* On a wide screen the list scrolls on its own, so the map stays in view. */}
      <ul className="mt-2 divide-y divide-ink/15 rounded border border-ink/30 lg:max-h-96 lg:overflow-y-auto">
        {data.lots.map((lot, index) => {
          const lotPlan = plan?.lots.find((each) => each.lotId === lot.id)
          const selected = lot.id === selectedLot
          const date = dates.find((each) => each.lotId === lot.id)
          const change = date && changeText(date)
          return (
            <li key={lot.id}>
              <button
                aria-pressed={selected}
                onClick={() => onSelect(selected ? null : lot.id)}
                className="flex w-full cursor-pointer gap-3 px-3 py-2 text-left -outline-offset-2 hover:bg-sand aria-pressed:bg-straw/30"
              >
                <svg viewBox="-9 -9 18 18" className="mt-1 size-5 shrink-0" aria-hidden="true">
                  <LotMark state={states[index]} />
                </svg>
                <span className="grow text-sm">
                  <span className="flex justify-between text-base">
                    <span>
                      <b>{lot.id}</b> {lot.village}
                    </span>
                    <span>{tonnes(lot.tonnes)}</span>
                  </span>
                  <span className="block">
                    {LOT_STATES.find((each) => each.state === states[index])!.name}. {windowText(lot)}
                  </span>
                  {lotPlan && <span className="block">{workText(lotPlan, data.buyers)}</span>}
                  {tapText(lot.id, taps) && <span className="block font-bold">{tapText(lot.id, taps)}</span>}
                  {date && date.clearByDay !== null && (
                    <span className="block">
                      Empty by {shortDate(date.clearByDay)}. {firmText(date)}
                    </span>
                  )}
                  {date?.status === 'HELD' ? (
                    <Stamp text={changeText(date)} delay={index * 0.04} />
                  ) : (
                    change && <span className="block font-bold">{change}</span>
                  )}
                </span>
              </button>
            </li>
          )
        })}
      </ul>
      <div id="after-lots" tabIndex={-1} className="outline-none" />
    </div>
  )
}
