import { calendarDay } from '../dates'

/** One page of a wall calendar. The head is peacock for a pakki date, marigold for a kacchi one, and plum for any other day. */
export function CalendarPage({ day, locale, firm }: { day: number; locale?: string; firm?: boolean }) {
  const { dayNumber, month, weekday } = calendarDay(day, locale)
  const head = firm === undefined ? 'bg-plum text-paper' : firm ? 'bg-peacock text-paper' : 'bg-marigold text-plum'
  return (
    <div className="w-full max-w-72 overflow-hidden rounded border border-ink/20 bg-white text-center shadow-md">
      <div className={`pt-3 pb-2 ${head}`}>
        <div className="mx-auto mb-2 flex w-1/2 justify-between" aria-hidden="true">
          <span className="size-3 rounded-full bg-paper" />
          <span className="size-3 rounded-full bg-paper" />
        </div>
        <p className="text-2xl font-bold">{month}</p>
      </div>
      <p className="pt-8 font-display text-[9rem] leading-none text-plum">{dayNumber}</p>
      <p className="pb-6 text-2xl">{weekday}</p>
    </div>
  )
}
