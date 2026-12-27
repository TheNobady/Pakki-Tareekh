import { calendarDay } from '../dates'

export const LAST_DAY = 15
const DAYS = Array.from({ length: LAST_DAY + 1 }, (_, day) => day)

/** Moves the map through the season. It is a normal slider, so the arrow keys work too. */
export function DayStrip({ day, onChange }: { day: number; onChange: (day: number) => void }) {
  const { weekday, dayNumber, month } = calendarDay(day)
  const date = `${weekday}, ${dayNumber} ${month}`
  return (
    <div>
      <label htmlFor="day" className="text-lg font-bold text-night">
        {date}
      </label>
      <input
        id="day"
        type="range"
        min={0}
        max={LAST_DAY}
        value={day}
        onChange={(event) => onChange(Number(event.target.value))}
        aria-label="Day of the season"
        aria-valuetext={date}
        className="block h-11 w-full cursor-pointer accent-leaf"
      />
      {/* Each number is as wide as the slider's handle, so it sits right below its stop. */}
      <div className="mt-1 flex justify-between text-xs" aria-hidden="true">
        {DAYS.map((each) => (
          <span key={each} className={`w-4 text-center ${each === day ? 'font-bold' : ''}`}>
            {calendarDay(each).dayNumber}
          </span>
        ))}
      </div>
    </div>
  )
}
