import { useMemo, useState } from 'react'
import { Link } from 'react-router'
import type { MockData, PlanKind, Season } from '../api/types'
import { DayStrip, dayName, END } from '../board/DayStrip'
import { compare, km, PLAN_NAMES, tonnes } from '../board/planText'
import { lotStates } from '../map/lotState'
import { MapLegend } from '../map/MapLegend'
import { SeasonMap } from '../map/SeasonMap'
import { balerPlaces, kmUntil, prepare, type Runner, tonnesMissedUntil } from '../race/race'
import { useRaceClock } from '../race/useRaceClock'
import { mainButton } from '../ui/buttonStyle'
import { Message } from '../ui/Message'
import { SeasonLoader } from '../ui/SeasonLoader'
import { usePageTitle } from '../ui/usePageTitle'

export function RacePage() {
  return (
    <SeasonLoader>
      {(season) =>
        season.plans.length > 0 ? (
          <Race season={season} />
        ) : (
          <Message title="There are no plans to race yet">
            <Link to={`/season/${season.id}`} className={mainButton}>
              Go to the board
            </Link>
          </Message>
        )
      }
    </SeasonLoader>
  )
}

const RIVALS: PlanKind[] = ['PHONE', 'URGENT']

function Race({ season }: { season: Season }) {
  usePageTitle('Race the plans')
  const [rival, setRival] = useState<PlanKind>('PHONE')
  const clock = useRaceClock()
  const runners = useMemo(() => season.plans.map((plan) => prepare(season.data, plan)), [season])
  const left = runners.find((runner) => runner.plan.kind === rival)!
  const ours = runners.find((runner) => runner.plan.kind === 'OURS')!
  const finished = clock.time >= END

  return (
    <main className="mx-auto max-w-7xl space-y-4 px-4 py-6">
      <div className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3">
        <h1 className="text-2xl font-bold text-plum">Race the plans</h1>
        <Link to={`/season/${season.id}`} className="flex min-h-11 items-center underline">
          Back to the board
        </Link>
      </div>

      <div className="flex flex-wrap items-center gap-3">
        <button className={`${mainButton} min-w-36`} onClick={clock.togglePlay}>
          {clock.playing ? 'Pause' : finished ? 'Play again' : 'Play'}
        </button>
        <fieldset className="flex flex-wrap items-center gap-2">
          <legend className="sr-only">Which manual plan races against ours?</legend>
          {RIVALS.map((kind) => (
            <label
              key={kind}
              className="flex min-h-11 cursor-pointer items-center gap-2 rounded border border-ink/30 px-3 has-checked:border-aubergine has-checked:bg-sand"
            >
              <input
                type="radio"
                name="rival"
                className="size-5 accent-aubergine"
                checked={rival === kind}
                onChange={() => setRival(kind)}
              />
              {PLAN_NAMES[kind]}
            </label>
          ))}
        </fieldset>
      </div>

      {/* Above the maps, so it is in view on a laptop: the date while it plays, then the result. */}
      <div className="flex min-h-14 items-center text-lg md:min-h-8">
        {!finished && <p>{dayName(Math.floor(clock.time))}</p>}
        <p role="status" className="font-bold">
          {finished && compare(ours.plan, left.plan)}
        </p>
      </div>

      <div className="grid grid-cols-2 gap-3 md:gap-6">
        <Lane data={season.data} runner={left} time={clock.time} />
        <Lane data={season.data} runner={ours} time={clock.time} />
      </div>

      <DayStrip day={Math.floor(clock.time)} onChange={clock.goTo} />
      <MapLegend />
    </main>
  )
}

function Lane({ data, runner, time }: { data: MockData; runner: Runner; time: number }) {
  return (
    <section>
      <h2 className="font-bold">{PLAN_NAMES[runner.plan.kind]}</h2>
      <p className="mt-1 text-sm">Straw not collected</p>
      <p className="text-4xl font-bold text-plum md:text-5xl">
        {tonnes(tonnesMissedUntil(data.lots, runner.plan, time))}
      </p>
      <p className="mt-1 mb-3">
        Total travel <b>{km(kmUntil(runner, time))}</b>
      </p>
      <SeasonMap
        data={data}
        states={lotStates(data.lots, runner.plan, Math.floor(time))}
        balerPlaces={balerPlaces(runner, time)}
        small
      />
    </section>
  )
}
