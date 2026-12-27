import { type ReactNode, useEffect, useMemo, useRef, useState } from 'react'
import { Link } from 'react-router'
import { stopBaler } from '../api/client'
import type { LotPlan, Season, Stop } from '../api/types'
import { dayName, END } from '../board/DayStrip'
import { badDaysText } from '../board/lotText'
import { stopText } from '../board/stops'
import { useSeasonAction } from '../board/useSeasonAction'
import { shortDate } from '../dates'
import { BlockView } from '../front/BlockView'
import { FieldCard } from '../front/FieldCard'
import { sideText } from '../front/frontText'
import { SearchCharts } from '../front/SearchCharts'
import { TestSeasons } from '../front/TestSeasons'
import { useFrontSeason } from '../front/useFrontSeason'
import { useRaceClock } from '../race/useRaceClock'
import { ASK, faceOf } from '../scene/face'
import { countFields, FULL_HAZE } from '../scene/fieldState'
import { usePageTitle } from '../ui/usePageTitle'

/** Both sides get the same breakdown: this day, for this long. */
const STOP = { fromDay: 5, days: 4 }
const NO_WORK = new Map<string, LotPlan>()
const NO_STOPS: Stop[] = []

/** Opens on the block itself. Every field asks "when?", and then gets its answer. */
export function FrontPage() {
  usePageTitle('One firm date for every field')
  const { season, error, retry, retrying, startAgain } = useFrontSeason()

  return (
    <main>
      {season ? (
        // A new season starts from the question again.
        <Block key={season.id} season={season} error={error} retry={retry} retrying={retrying} startAgain={startAgain} />
      ) : (
        <Hero haze={0}>
          <Headline />
          <div className="grid min-h-60 place-content-center gap-4 p-6 text-center lg:min-h-80">
            {error ? (
              <>
                <p role="alert">{error.message}</p>
                <button onClick={retry} className={`${dark} justify-self-center`}>
                  Try again
                </button>
              </>
            ) : (
              <p>Opening the block…</p>
            )}
          </div>
        </Hero>
      )}
      <footer className="bg-plum px-4 py-8 text-sm text-straw">
        <div className="mx-auto max-w-7xl space-y-3">
          <p>
            <Link to="/new" className="inline-flex min-h-11 items-center underline">
              Open a season with more or fewer machines
            </Link>
          </p>
          <p>
            All farmers, fields and machines are invented. Fields shown smoking ran out of time in the plan. That does not
            prove they would be burned. The test seasons use assumed rates.
          </p>
        </div>
      </footer>
    </main>
  )
}

type BlockProps = {
  season: Season
  error: Error | null
  retry: () => void
  retrying: boolean
  startAgain: () => void
}

function Block({ season, error, retry, retrying, startAgain }: BlockProps) {
  const ready = season.dates.length > 0
  const clock = useRaceClock({ seconds: 22, stillDay: 6 })
  const still = clock.reducedMotion
  const [firm, setFirm] = useState(false)
  const [selected, setSelected] = useState<string | null>(null)
  const touched = useRef(false)

  // Open on the question, then answer it, then play the season. Stop as soon as the visitor takes over.
  const { play } = clock
  useEffect(() => {
    if (!ready || touched.current) return
    const flip = setTimeout(() => !touched.current && setFirm(true), still ? 0 : 1800)
    const start = setTimeout(() => !touched.current && !still && play(), 4600)
    return () => {
      clearTimeout(flip)
      clearTimeout(start)
    }
    // play is new on every render, but it always does the same.
  }, [ready, still])
  const takeOver = () => {
    touched.current = true
  }

  const plan = firm ? season.plans[season.plans.length - 1] : season.todayPlan
  const work = useMemo(() => (plan ? new Map(plan.lots.map((lot) => [lot.lotId, lot])) : NO_WORK), [plan])
  const faces = useMemo(
    () => new Map(season.data.lots.map((lot) => {
      const date = firm && season.dates.find((each) => each.lotId === lot.id)
      return [lot.id, date ? faceOf(date) : ASK]
    })),
    [firm, season],
  )
  const count = countFields(season.data.lots, work, clock.time)

  // Without a choice, show the first field with a firm date.
  const lotId = selected ?? season.dates.find((date) => date.pakki)?.lotId ?? season.data.lots[0].id
  const lot = season.data.lots.find((each) => each.id === lotId)!
  const date = season.dates.find((each) => each.lotId === lotId) ?? null
  const choose = (id: string) => {
    takeOver()
    setSelected(id)
  }

  const stop = useSeasonAction(
    season.id,
    () => stopBaler(season.id, { balerId: stopping.current!, ...STOP }),
    () => {
      if (still) clock.goTo(STOP.fromDay + 1)
      else {
        clock.goTo(STOP.fromDay - 0.4)
        clock.play()
      }
    },
  )
  const stopping = useRef<string | null>(null)

  let message: ReactNode = null
  if (stop.isPending) message = 'Re-planning the block. The old dates stay up until it is done.'
  else if (stop.isError) message = stop.error.message
  else if (error) message = error.message
  else if (!ready) message = 'Making the plan and testing every date. This takes a few seconds.'
  else message = sideText(season, firm)

  return (
    <>
      <Hero haze={Math.min(1, count.late / FULL_HAZE)}>
        <div className="flex h-full flex-col lg:block">
          <div className="lg:absolute lg:top-0 lg:left-0">
            <Headline />
          </div>
          <div className="min-h-115 lg:absolute lg:inset-0 lg:h-auto">
            <BlockView
              data={season.data}
              work={work}
              stops={ready ? season.stops : NO_STOPS}
              faces={faces}
              day={clock.time}
              selectedLot={lotId}
              still={still}
              onPick={choose}
            />
          </div>
          <div className="relative z-10 px-4 pb-4 lg:absolute lg:top-8 lg:right-10 lg:w-68 lg:p-0">
            <FieldCard season={season} lot={lot} date={firm ? date : null} work={work.get(lotId)} onSelect={choose} />
          </div>
        </div>
      </Hero>

      <section aria-label="Controls" className="bg-plum px-4 py-4 text-paper lg:px-10">
        <div className="grid items-center gap-x-8 gap-y-3 lg:grid-cols-[auto_1fr_auto]">
          <div className="flex rounded bg-aubergine p-1" role="group" aria-label="Which way of working">
            {[false, true].map((side) => (
              <button
                key={String(side)}
                aria-pressed={firm === side}
                disabled={!ready}
                onClick={() => {
                  takeOver()
                  setFirm(side)
                }}
                className="min-h-11 flex-1 cursor-pointer rounded px-4 font-bold whitespace-nowrap aria-pressed:bg-straw aria-pressed:text-plum disabled:cursor-wait"
              >
                {side ? 'With firm dates' : 'Today'}
              </button>
            ))}
          </div>
          <div className="flex items-center gap-4">
            <button
              disabled={!ready}
              onClick={() => {
                takeOver()
                clock.togglePlay()
              }}
              className="min-h-11 w-24 shrink-0 cursor-pointer rounded bg-paper font-bold text-plum disabled:cursor-wait disabled:opacity-60"
            >
              {clock.playing ? 'Pause' : clock.time >= END ? 'Again' : 'Play'}
            </button>
            <span className="w-16 shrink-0 font-bold">{clock.time >= END ? 'End' : shortDate(Math.floor(clock.time))}</span>
            <input
              type="range"
              min={0}
              max={END}
              step={still ? 1 : 0.05}
              value={clock.time}
              onChange={(event) => {
                takeOver()
                clock.goTo(Number(event.target.value))
              }}
              aria-label="Day of the season"
              aria-valuetext={dayName(Math.floor(clock.time))}
              className="h-11 w-full cursor-pointer accent-straw"
            />
          </div>
          <div className="flex flex-wrap items-center gap-2" role="group" aria-label="Stop a baler">
            <span className="text-sm">Stop for {STOP.days} days from {shortDate(STOP.fromDay)}</span>
            {season.data.balers.map(({ id }) => {
              const stopped = season.stops.find((each) => each.balerId === id)
              const busy = stop.isPending && stopping.current === id
              return (
                <button
                  key={id}
                  aria-pressed={stopped !== undefined}
                  disabled={!ready || stop.isPending || stopped !== undefined}
                  title={stopped && `${id} is stopped ${stopText(stopped)}`}
                  onClick={() => {
                    takeOver()
                    stopping.current = id
                    stop.mutate()
                  }}
                  className="min-h-11 cursor-pointer rounded bg-aubergine px-4 font-bold hover:bg-paper hover:text-plum disabled:cursor-default disabled:hover:bg-aubergine disabled:hover:text-paper aria-pressed:bg-vermilion aria-pressed:hover:bg-vermilion"
                >
                  {busy ? '…' : id}
                </button>
              )
            })}
          </div>
        </div>
        <div className="mt-3 flex flex-wrap items-baseline gap-x-7 gap-y-1">
          <Count value={count.empty} name="fields empty" />
          <Count value={count.late} name="ran out of time" />
          <p role="status" className="flex-[1_1_20rem] text-straw">
            {message}
          </p>
          {error && (
            <button onClick={retry} disabled={retrying} className="min-h-11 cursor-pointer font-bold underline">
              {retrying ? 'Trying again…' : 'Try again'}
            </button>
          )}
          {season.stops.length > 0 && (
            <button onClick={startAgain} className="min-h-11 cursor-pointer font-bold underline">
              Start again
            </button>
          )}
          {ready && (
            <Link to={`/season/${season.id}`} className="flex min-h-11 items-center font-bold underline">
              Open the coordinator's board
            </Link>
          )}
        </div>
      </section>

      {ready && (
        <section className="px-4 py-14 lg:py-20">
          <div className="mx-auto grid max-w-7xl gap-8 lg:grid-cols-[1fr_1.25fr] lg:gap-16">
            <div className="space-y-4 text-lg">
              <h2 className="display text-4xl leading-tight lg:text-5xl">A date is pakki only if it survives bad seasons</h2>
              <p>{badDaysText(season.badDays)}</p>
              <p>
                If no day gets there, the farmer is told that the date is kacchi, still provisional. If there is no room at
                all, they hear no today, while they can still ask for something else.
              </p>
            </div>
            {date && date.clearByDay !== null ? (
              <TestSeasons date={date} rates={season.badDays} still={still} />
            ) : (
              <p className="text-lg">Field {lotId} has no date, so there is nothing to test. Choose another field.</p>
            )}
          </div>
        </section>
      )}

      {ready && <Search season={season} still={still} />}
    </>
  )
}

function Search({ season, still }: { season: Season; still: boolean }) {
  const search = season.plans.find((plan) => plan.kind === 'OURS')?.search
  if (!search) return null
  return (
    <section className="bg-aubergine px-4 py-14 text-paper lg:py-20">
      <div className="mx-auto max-w-7xl">
        <h2 className="display text-4xl leading-tight lg:text-5xl">
          {search.decisions.toLocaleString('en-IN')} yes-or-no decisions, one goal at a time
        </h2>
        <p className="mt-4 max-w-2xl text-lg">
          Which baler, which day, which truck day, which buyer. The solver settles a goal, keeps that result, and moves on
          to the next one. Only the truck distance may grow again, by up to 8%, to make the dates firmer. These are the
          answers it found for this season, when it found them.
        </p>
        <SearchCharts search={search} still={still} />
      </div>
    </section>
  )
}

const dark = 'min-h-12 cursor-pointer rounded bg-plum px-6 text-lg font-bold text-paper hover:bg-aubergine'

/** The sky over the block. It turns grey as fields run out of time. */
function Hero({ haze, children }: { haze: number; children: ReactNode }) {
  return (
    <section className="relative overflow-hidden bg-linear-to-b from-[#f0b27a] via-straw via-45% to-straw lg:h-[calc(100svh-13rem)] lg:max-h-240 lg:min-h-130">
      <div className="absolute top-[9%] right-[24%] hidden aspect-square w-64 rounded-full bg-paper/70 lg:block" aria-hidden="true" />
      <div
        className="absolute inset-0 bg-linear-to-b from-[#6d5a58] to-[#b7a08e] to-45% transition-opacity duration-500"
        style={{ opacity: haze * 0.8 }}
        aria-hidden="true"
      />
      <div className="relative h-full min-h-100">{children}</div>
    </section>
  )
}

function Headline() {
  return (
    <div className="pointer-events-none relative z-10 max-w-3xl px-4 pt-6 lg:px-10 lg:pt-6">
      <h1 className="text-4xl leading-tight lg:text-5xl">Burning has a date. Now waiting does too.</h1>
      <p className="mt-2 max-w-xl font-bold lg:text-lg">
        After the rice harvest a farmer has days to clear the straw. We give every field one date it will be empty, and
        try to hold it when a machine breaks.
      </p>
    </div>
  )
}

function Count({ value, name }: { value: number; name: string }) {
  return (
    <span>
      <b className="mr-2 font-display text-3xl font-normal text-straw">{value}</b>
      {name}
    </span>
  )
}
