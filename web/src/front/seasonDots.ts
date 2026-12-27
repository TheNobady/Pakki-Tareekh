/** Each dot stands for this many test seasons. */
export const DOTS = 200

/** Shares the dots between the days, so that each day gets as many as its test seasons deserve. */
export function dotsPerDay(dayCounts: number[], seasons: number): number[] {
  return dayCounts.map((count) => Math.round((count / seasons) * DOTS))
}

/** The dots in the order they fall. The order is mixed but always the same. */
export function fallingDots(perDay: number[]): { day: number; place: number }[] {
  return perDay
    .flatMap((count, day) => Array.from({ length: count }, (_, place) => ({ day, place })))
    .map((dot) => ({ dot, order: (dot.day * 37 + dot.place * 91) % 101 }))
    .sort((a, b) => a.order - b.order)
    .map(({ dot }) => dot)
}
