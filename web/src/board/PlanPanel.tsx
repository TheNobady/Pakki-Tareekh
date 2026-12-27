import type { ReactNode, RefObject } from 'react'
import { Link } from 'react-router'
import { makePlans } from '../api/client'
import type { PlanKind, Season } from '../api/types'
import { ActionButton } from '../ui/ActionButton'
import { secondButton } from '../ui/buttonStyle'
import { Working } from '../ui/Working'
import { GiveDates } from './GiveDates'
import { comparison, km, PLAN_NAMES, repairCost, tonnes } from './planText'
import { useSeasonAction } from './useSeasonAction'

type Props = {
  season: Season
  selected: PlanKind | undefined
  onSelect: (kind: PlanKind) => void
  onSelectLot: (lotId: string | null) => void
  resultRef: RefObject<HTMLDivElement | null>
  /** The chosen farmer's card. It sits high, so the QR code is in view on a laptop. */
  children: ReactNode
}

/** The next action, and the results once there are plans. */
export function PlanPanel(props: Props) {
  return props.season.plans.length === 0 ? <MakePlan seasonId={props.season.id} /> : <Results {...props} />
}

function MakePlan({ seasonId }: { seasonId: string }) {
  const make = useSeasonAction(seasonId, () => makePlans(seasonId))
  return (
    <div>
      <ActionButton busy={make.isPending} onClick={() => make.mutate()} className="w-full">
        Make the plan
      </ActionButton>
      <div role="status">
        {make.isPending && (
          <div className="mt-3">
            <Working text="Making the plan. This takes a few seconds." />
          </div>
        )}
      </div>
      {make.isError && (
        <p role="alert" className="mt-3 text-error">
          {make.error.message}
        </p>
      )}
    </div>
  )
}

function Results({ season, selected, onSelect, onSelectLot, resultRef, children }: Props) {
  const plan = season.plans.find((each) => each.kind === selected)!
  const total = season.data.lots.reduce((sum, lot) => sum + lot.tonnes, 0)
  return (
    <div>
      {/* After each step, focus moves here, so the result is in view and Tab goes on from it. */}
      <div ref={resultRef} tabIndex={-1} className="scroll-m-4 outline-none">
        <p>Straw not collected</p>
        <p className="text-6xl leading-tight font-bold text-plum">{tonnes(plan.strawLeftTonnes)}</p>
        <p className="text-sm">of {tonnes(total)} in the fields</p>
        <p className="mt-3">
          Total travel <span className="text-2xl font-bold">{km(plan.travelKm)}</span>
        </p>
        <div className="mt-5">
          <GiveDates season={season} onSelectLot={onSelectLot} />
        </div>
      </div>

      <div className="mt-3 space-y-3">
        <Link to={`/season/${season.id}/race`} className={`${secondButton} w-full`}>
          Race the plans
        </Link>
        {children}
      </div>

      <fieldset className="mt-5">
        <legend className="font-bold">Compare the plans</legend>
        <div className="mt-2 space-y-2">
          {season.plans.map((each) => (
            <label
              key={each.kind}
              className="flex min-h-11 cursor-pointer items-center gap-3 rounded border border-ink/30 px-3 py-2 has-checked:border-aubergine has-checked:bg-sand"
            >
              <input
                type="radio"
                name="plan"
                className="size-5 accent-aubergine"
                checked={each.kind === selected}
                onChange={() => onSelect(each.kind)}
              />
              <span className="grow font-bold">{PLAN_NAMES[each.kind]}</span>
              <span className="text-right text-sm">
                {tonnes(each.strawLeftTonnes)} left
                <br />
                {km(each.travelKm)}
              </span>
            </label>
          ))}
        </div>
      </fieldset>

      {plan.kind === 'REPAIR' && <p className="mt-4">{repairCost(season.plans)}</p>}
      {plan.kind === 'OURS' && (
        <div className="mt-4 space-y-2">
          <p>{comparison(season.plans)}</p>
          <p>
            {plan.provenBest
              ? 'The solver proved that no plan collects more straw.'
              : 'This is the best plan found in the time limit.'}
          </p>
        </div>
      )}
    </div>
  )
}
