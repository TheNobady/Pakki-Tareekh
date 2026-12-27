import type { Lot, LotDate, LotPlan, Season } from '../api/types'
import { workText } from '../board/lotText'
import { calendarDay, longDate, shortDate } from '../dates'

type Props = {
  season: Season
  lot: Lot
  /** Null on the side without dates. */
  date: LotDate | null
  work: LotPlan | undefined
  onSelect: (lotId: string) => void
}

/** The chosen field: its calendar page, how firm the date is, and who comes when. */
export function FieldCard({ season, lot, date, work, onSelect }: Props) {
  return (
    <aside className="grid grid-cols-[8rem_1fr] overflow-hidden rounded bg-paper shadow-xl lg:grid-cols-1" aria-label="The chosen field">
      <Page date={date} />
      <div className="space-y-1 p-3 text-sm leading-snug lg:p-4">
        <select
          value={lot.id}
          onChange={(event) => onSelect(event.target.value)}
          aria-label="Choose a field"
          className="min-h-11 w-full rounded border border-ink/30 bg-white px-2 text-base font-bold"
        >
          {season.data.lots.map((each) => (
            <option key={each.id} value={each.id}>
              Field {each.id}, {each.village}
            </option>
          ))}
        </select>
        {date === null ? (
          <p>
            {lot.tonnes} t of straw. Wheat must be sown by {shortDate(lot.sowByDay)}. No one can say when the field will
            be empty.
          </p>
        ) : (
          <>
            <p className="text-base font-bold">{firmness(date)}</p>
            {work && <p>{workText(work, season.data.buyers)}.</p>}
            {date.percent !== null && date.clearByDay !== null && (
              <>
                <Histogram counts={date.dayCounts} until={date.clearByDay} pakki={date.pakki} />
                <p>
                  Empty by {shortDate(date.clearByDay)} in {date.percent} of 100 test seasons.
                </p>
              </>
            )}
            <a href={`/f/${date.token}`} target="_blank" rel="noreferrer" className="flex min-h-11 items-center underline">
              Open this farmer's page
            </a>
          </>
        )}
      </div>
    </aside>
  )
}

function firmness(date: LotDate) {
  if (date.clearByDay === null) return 'Early no: ask the centre today'
  return date.pakki ? 'Pakki' : 'Kacchi, still provisional'
}

function Page({ date }: { date: LotDate | null }) {
  const day = date?.clearByDay ?? null
  const look = !date ? 'bg-plum text-paper' : day === null ? 'bg-vermilion text-white' : date.pakki ? 'bg-peacock text-paper' : 'bg-marigold text-plum'
  const { month, dayNumber } = day === null ? { month: date ? 'Early' : 'Empty by', dayNumber: date ? 'No' : '?' } : calendarDay(day)
  return (
    // The key makes a new page for each new date, so it swings in again.
    <div
      key={`${month} ${dayNumber}`}
      role="status"
      className={`grid origin-top animate-page place-content-center p-3 text-center motion-reduce:animate-none ${look}`}
    >
      <span className="font-bold">{month}</span>
      <span className="font-display text-6xl leading-none lg:text-8xl">{dayNumber}</span>
      {day !== null && <span className="sr-only">{longDate(day)}</span>}
    </div>
  )
}

function Histogram({ counts, until, pakki }: { counts: number[]; until: number; pakki: boolean }) {
  const most = Math.max(...counts, 1)
  return (
    <div className="flex h-11 items-end gap-0.5 pt-1" aria-hidden="true">
      {counts.map((count, day) => (
        <span
          key={day}
          style={{ height: `${(count / most) * 100}%` }}
          className={`min-h-0.5 flex-1 ${day > until || count === 0 ? 'bg-ink/15' : pakki ? 'bg-peacock' : 'bg-marigold'}`}
        />
      ))}
    </div>
  )
}
