import { useEffect, useState } from 'react'
import { END } from '../board/DayStrip'

/**
 * Plays the season. Time counts days, from 0 to END. The race uses one clock for both of its maps.
 * seconds is how long the whole season takes. stillDay is where it starts with reduced motion.
 */
export function useRaceClock({ seconds = 12, stillDay = END } = {}) {
  const [reducedMotion] = useState(() => window.matchMedia('(prefers-reduced-motion: reduce)').matches)
  // With reduced motion, start with the final picture.
  const [time, setTime] = useState(reducedMotion ? stillDay : 0)
  const [playing, setPlaying] = useState(false)

  useEffect(() => {
    if (!playing) return
    let frame = 0
    let last = performance.now()
    const tick = (now: number) => {
      // The first frame can carry a time from just before the click. Time must never go below 0.
      const passed = Math.max(now - last, 0) * (END / (seconds * 1000))
      last = now
      setTime((before) => Math.min(before + passed, END))
      frame = requestAnimationFrame(tick)
    }
    frame = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(frame)
  }, [playing, seconds])

  useEffect(() => {
    if (time >= END) setPlaying(false)
  }, [time])

  return {
    // With reduced motion, the maps jump one day at a time instead of gliding.
    time: reducedMotion ? Math.floor(time) : time,
    playing,
    reducedMotion,
    play: () => setPlaying(true),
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
