/** A season day as a short date, such as 27 Oct. */
export function shortDate(day: number, locale = 'en-IN') {
  const { dayNumber, month } = calendarDay(day, locale)
  // Only English month names are cut. A Hindi one could lose half a letter.
  return `${dayNumber} ${locale === 'en-IN' ? month.slice(0, 3) : month}`
}

/** A season day in full, such as Wednesday, 28 October. */
export function longDate(day: number, locale?: string) {
  const { weekday, dayNumber, month } = calendarDay(day, locale)
  return `${weekday}, ${dayNumber} ${month}`
}

/** Turns a season day (0 to 15) into the parts of a calendar page. Day 0 is 20 October 2026. */
export function calendarDay(day: number, locale = 'en-IN') {
  const date = new Date(Date.UTC(2026, 9, 20 + day))
  const part = (options: Intl.DateTimeFormatOptions) =>
    new Intl.DateTimeFormat(locale, { ...options, timeZone: 'UTC' }).format(date)
  return {
    dayNumber: part({ day: 'numeric' }),
    month: part({ month: 'long' }),
    weekday: part({ weekday: 'long' }),
  }
}
