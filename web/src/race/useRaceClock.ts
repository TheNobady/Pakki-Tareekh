import { useEffect, useState } from 'react'
import { END } from '../board/DayStrip'

const SECONDS = 12
const DAYS_PER_MS = END / (SECONDS * 1000)

/** The one clock for both maps. Time counts days, from 0 to END. */
export function useRaceClock() {
  const [reducedMotion] = useState(() => window.matchMedia('(prefers-reduced-motion: reduce)').matches)
  // With reduced motion, start with the final picture.
  const [time, setTime] = useState(reducedMotion ? END : 0)
  const [playing, setPlaying] = useState(false)

  useEffect(() => {
    if (!playing) return
    let frame = 0
    let last = performance.now()
    const tick = (now: number) => {
      // The first frame can carry a time from just before the click. Time must never go below 0.
      const passed = Math.max(now - last, 0) * DAYS_PER_MS
      last = now
      setTime((before) => Math.min(before + passed, END))
      frame = requestAnimationFrame(tick)
    }
    frame = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(frame)
  }, [playing])

  useEffect(() => {
    if (time >= END) setPlaying(false)
  }, [time])

  return {
    // With reduced motion, the maps jump one day at a time instead of gliding.
    time: reducedMotion ? Math.floor(time) : time,
    playing,
    togglePlay: () => {
      if (!playing && time >= END) setTime(0)
      setPlaying(!playing)
    },
    goTo: (day: number) => {
      setPlaying(false)
      setTime(day)
    },
  }
}
