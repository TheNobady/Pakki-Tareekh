import { moveSeason } from '../api/client'
import type { Season } from '../api/types'
import { longDate, shortDate } from '../dates'
import { ActionButton } from '../ui/ActionButton'
import { useSeasonAction } from './useSeasonAction'

const LAST_DAY = 15

/** The day the season is on. Drivers and farmers see the same one. It only moves forward. */
export function SeasonDay({ season, day }: { season: Season; day: number }) {
  const { currentDay } = season
  // The day strip chooses where to go. If it is not ahead, the button goes to the next day.
  const target = Math.min(LAST_DAY, day > currentDay ? day : currentDay + 1)
  const move = useSeasonAction(season.id, () => moveSeason(season.id, target))
  return (
    <section className="rounded border border-ink/30 p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2>
          The season is on <b>{longDate(currentDay)}</b>
        </h2>
        {currentDay < LAST_DAY && (
          <ActionButton busy={move.isPending || season.openStops.length > 0} onClick={() => move.mutate()}>
            Move to {shortDate(target)}
          </ActionButton>
        )}
      </div>
      <p className="mt-2 text-sm">
        Drivers and farmers see this day. Jobs of past days count as done, even if no driver tapped them.
      </p>
      {move.isError && (
        <p role="alert" className="mt-2 text-error">
          {move.error.message}
        </p>
      )}
    </section>
  )
}
