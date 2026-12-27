import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { makePlans } from '../api/client'
import type { PlanKind, Season } from '../api/types'
import { mainButton, secondButton } from '../ui/buttonStyle'
import { comparison, km, PLAN_NAMES, tonnes } from './planText'

type Props = { season: Season; selected: PlanKind; onSelect: (kind: PlanKind) => void }

/** The next action, and the results once there are plans. */
export function PlanPanel({ season, selected, onSelect }: Props) {
  return season.plans.length === 0 ? (
    <MakePlan seasonId={season.id} />
  ) : (
    <Results season={season} selected={selected} onSelect={onSelect} />
  )
}

function MakePlan({ seasonId }: { seasonId: string }) {
  const queryClient = useQueryClient()
  const make = useMutation({
    mutationFn: () => makePlans(seasonId),
    onSuccess: (season) => queryClient.setQueryData(['season', seasonId], season),
    // The season may have changed in another tab, or be gone. Load it again to show what is true now.
    onError: () => queryClient.invalidateQueries({ queryKey: ['season', seasonId] }),
  })
  return (
    <div>
      <button className={`${mainButton} w-full`} disabled={make.isPending} onClick={() => make.mutate()}>
        Make the plan
      </button>
      <div role="status">
        {make.isPending && (
          <>
            <p className="mt-3">Making the plan. This takes a few seconds.</p>
            <div className="mt-2 h-1.5 overflow-hidden rounded bg-mist" aria-hidden="true">
              <div className="h-full w-1/3 animate-working rounded bg-leaf motion-reduce:w-full motion-reduce:animate-none" />
            </div>
          </>
        )}
      </div>
      {make.isError && (
        <p role="alert" className="mt-3 text-ember">
          {make.error.message}
        </p>
      )}
    </div>
  )
}

function Results({ season, selected, onSelect }: Props) {
  const plan = season.plans.find((each) => each.kind === selected)!
  const total = season.data.lots.reduce((sum, lot) => sum + lot.tonnes, 0)
  return (
    <div>
      <p>Straw not collected</p>
      <p className="text-6xl leading-tight font-bold text-night">{tonnes(plan.strawLeftTonnes)}</p>
      <p className="text-sm">of {tonnes(total)} in the fields</p>
      <p className="mt-3">
        Total travel <span className="text-2xl font-bold">{km(plan.travelKm)}</span>
      </p>

      <fieldset className="mt-5">
        <legend className="font-bold">Compare the plans</legend>
        <div className="mt-2 space-y-2">
          {season.plans.map((each) => (
            <label
              key={each.kind}
              className="flex min-h-11 cursor-pointer items-center gap-3 rounded border border-ink/30 px-3 py-2 has-checked:border-leaf has-checked:bg-mist"
            >
              <input
                type="radio"
                name="plan"
                className="size-5 accent-leaf"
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

      <Link to={`/season/${season.id}/race`} className={`${secondButton} mt-4 w-full`}>
        Race the plans
      </Link>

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
