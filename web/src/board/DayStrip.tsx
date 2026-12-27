import { calendarDay } from '../dates'

/** One stop after the last day (15), so work done on the last day shows too. */
export const END = 16
const STOPS = Array.from({ length: END + 1 }, (_, day) => day)

export function dayName(day: number) {
  const { weekday, dayNumber, month } = calendarDay(day)
  return day === END ? 'End of the season' : `${weekday}, ${dayNumber} ${month}`
}

/** Moves the map through the season. It is a normal slider, so the arrow keys work too. */
export function DayStrip({ day, onChange }: { day: number; onChange: (day: number) => void }) {
  const date = dayName(day)
  return (
    <div>
      <label htmlFor="day" className="text-lg font-bold text-night">
        {date}
      </label>
      <input
        id="day"
        type="range"
        min={0}
        max={END}
        value={day}
        onChange={(event) => onChange(Number(event.target.value))}
        aria-label="Day of the season"
        aria-valuetext={date}
        className="block h-11 w-full cursor-pointer accent-leaf"
      />
      {/* Each number is as wide as the slider's handle, so it sits right below its stop. */}
      <div className="mt-1 flex justify-between text-xs" aria-hidden="true">
        {STOPS.map((each) => (
          <span key={each} className={`w-4 text-center ${each === day ? 'font-bold' : ''}`}>
            {each === END ? 'End' : calendarDay(each).dayNumber}
          </span>
        ))}
      </div>
    </div>
  )
}
