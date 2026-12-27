import { calendarDay } from '../dates'

/** One page of a wall calendar. */
export function CalendarPage({ day, locale }: { day: number; locale?: string }) {
  const { dayNumber, month, weekday } = calendarDay(day, locale)
  return (
    <div className="w-full max-w-72 overflow-hidden rounded border border-ink/20 bg-white text-center shadow-md">
      <div className="bg-night pt-3 pb-2 text-white">
        <div className="mx-auto mb-2 flex w-1/2 justify-between" aria-hidden="true">
          <span className="size-3 rounded-full bg-white" />
          <span className="size-3 rounded-full bg-white" />
        </div>
        <p className="text-2xl font-bold">{month}</p>
      </div>
      <p className="pt-8 text-[9rem] leading-none font-bold text-night">{dayNumber}</p>
      <p className="pb-6 text-2xl">{weekday}</p>
    </div>
  )
}
