import { useState } from 'react'
import { stopBaler } from '../api/client'
import type { Season } from '../api/types'
import { longDate } from '../dates'
import { ActionButton } from '../ui/ActionButton'
import { Working } from '../ui/Working'
import { stopDayFor, stopText } from './stops'
import { useSeasonAction } from './useSeasonAction'

type Props = {
  season: Season
  day: number
  balerId: string | null
  onChoose: (balerId: string | null) => void
  onRepaired: () => void
}

/** Chooses a baler and stops it. A click on a baler in the map chooses it too. */
export function StopBaler({ season, day, balerId, onChoose, onRepaired }: Props) {
  const [days, setDays] = useState(4)
  const fromDay = stopDayFor(day, season.currentDay)
  const stop = useSeasonAction(
    season.id,
    () => stopBaler(season.id, { balerId: balerId!, fromDay, days }),
    () => {
      onChoose(null)
      onRepaired()
    },
  )

  return (
    <section className="rounded border border-ink/30 p-4">
      <div className="flex flex-wrap items-center gap-2">
        <h2 className="mr-2 font-bold">Stop a baler</h2>
        {season.data.balers.map(({ id }) => {
          const stopped = season.stops.find((each) => each.balerId === id)
          return (
            <button
              key={id}
              aria-pressed={id === balerId}
              disabled={stopped !== undefined || stop.isPending}
              onClick={() => onChoose(id === balerId ? null : id)}
              className="min-h-11 cursor-pointer rounded border border-ink/30 px-4 aria-pressed:border-aubergine aria-pressed:bg-sand aria-pressed:font-bold disabled:cursor-default disabled:border-transparent"
            >
              {id}
              {stopped && <span className="text-vermilion"> stopped {stopText(stopped)}</span>}
            </button>
          )
        })}
      </div>

      {balerId !== null && (
        <div className="mt-3 space-y-3">
          <p>
            {balerId} stops from <b>{longDate(fromDay)}</b>. Move the day strip to change the day.
          </p>
          <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
            <label className="flex items-center gap-2">
              For
              <select
                value={days}
                disabled={stop.isPending}
                onChange={(event) => setDays(Number(event.target.value))}
                className="min-h-11 rounded border border-ink/30 bg-white px-3"
              >
                {[1, 2, 3, 4, 5, 6, 7].map((each) => (
                  <option key={each} value={each}>
                    {each} {each === 1 ? 'day' : 'days'}
                  </option>
                ))}
              </select>
            </label>
            <ActionButton busy={stop.isPending} onClick={() => stop.mutate()}>
              Stop this baler
            </ActionButton>
          </div>
        </div>
      )}
      <div role="status">
        {(stop.isPending || season.openStops.length > 0) && (
          <div className="mt-3">
            <Working text="Repairing the plan. This takes a few seconds." />
          </div>
        )}
      </div>
      {stop.isError && (
        <p role="alert" className="mt-3 text-error">
          {stop.error.message}
        </p>
      )}
    </section>
  )
}
