import { giveDates } from '../api/client'
import type { DateStatus, Season } from '../api/types'
import { ActionButton } from '../ui/ActionButton'
import { badDaysText } from './lotText'
import { useSeasonAction } from './useSeasonAction'

type Props = { season: Season; onSelectLot: (lotId: string | null) => void }

/** The button that gives the dates. After that, how many farmers got one, and how many dates hold after a stop. */
export function GiveDates({ season, onSelectLot }: Props) {
  const give = useSeasonAction(
    season.id,
    () => giveDates(season.id),
    // Open one farmer's card at once, so there is a QR code to scan.
    (issued) => onSelectLot(issued.dates.find((date) => date.status === 'PROMISED')?.lotId ?? null),
  )

  if (season.stops.length > 0) {
    const count = (status: DateStatus) => season.dates.filter((date) => date.status === status).length
    const before = season.dates.filter((date) => date.oldClearByDay !== null).length
    const lost = season.dates.filter((date) => date.oldClearByDay !== null && date.status === 'REFUSED').length
    return (
      <div role="status">
        <p className="text-3xl font-bold text-night">
          {count('HELD')} of {before} dates hold
        </p>
        <p>
          <b>{count('MOVED')}</b> moved to a later date. <b>{lost}</b> lost their date.
          {count('PROMISED') > 0 && (
            <>
              {' '}
              <b>{count('PROMISED')}</b> got a date for the first time.
            </>
          )}
        </p>
        <Firmness season={season} />
      </div>
    )
  }
  if (season.state === 'ISSUED') {
    const withDate = season.dates.filter((date) => date.clearByDay !== null).length
    return (
      <>
        <p>
          <b>{withDate}</b> farmers have a date. <b>{season.dates.length - withDate}</b> got an early no.
        </p>
        <Firmness season={season} />
      </>
    )
  }
  return (
    <>
      <ActionButton busy={give.isPending} onClick={() => give.mutate()} className="w-full">
        {give.isPending ? 'Giving the dates…' : 'Give the dates'}
      </ActionButton>
      {give.isError && (
        <p role="alert" className="mt-3 text-ember">
          {give.error.message}
        </p>
      )}
    </>
  )
}

/** How many dates are firm, and the assumptions behind that. */
function Firmness({ season }: { season: Season }) {
  const pakki = season.dates.filter((date) => date.pakki).length
  const kacchi = season.dates.filter((date) => date.clearByDay !== null && !date.pakki).length
  return (
    <>
      <p>
        <b>{pakki}</b> dates are pakki. <b>{kacchi}</b> are kacchi, which means still provisional.
      </p>
      <details className="mt-1 text-sm">
        <summary className="flex min-h-11 cursor-pointer items-center underline">How the dates are tested</summary>
        <p>{badDaysText(season.badDays)}</p>
      </details>
    </>
  )
}
