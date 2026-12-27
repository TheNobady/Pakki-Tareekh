/** A season day as a short date, such as 27 Oct. */
export function shortDate(day: number) {
  const { dayNumber, month } = calendarDay(day)
  return `${dayNumber} ${month.slice(0, 3)}`
}

/** Turns a season day (0 to 15) into the parts of a calendar page. Day 0 is 20 October 2026. */
export function calendarDay(day: number, language = 'en-IN') {
  const date = new Date(Date.UTC(2026, 9, 20 + day))
  const part = (options: Intl.DateTimeFormatOptions) =>
    new Intl.DateTimeFormat(language, { ...options, timeZone: 'UTC' }).format(date)
  return {
    dayNumber: part({ day: 'numeric' }),
    month: part({ month: 'long' }),
    weekday: part({ weekday: 'long' }),
  }
}
