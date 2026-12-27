import { useEffect, useRef, useState } from 'react'
import type { BadDays, LotDate } from '../api/types'
import { calendarDay, shortDate } from '../dates'
import { DOTS, dotsPerDay, fallingDots } from './seasonDots'

const FALL_MS = 520
const GAP_MS = 11
const FLOOR = 36

/** The test seasons of one field fall into the day on which each of them emptied it. */
export function TestSeasons({ date, rates, still }: { date: LotDate; rates: BadDays; still: boolean }) {
  const canvas = useRef<HTMLCanvasElement>(null)
  const [run, setRun] = useState(0)
  const [width, setWidth] = useState(0)

  useEffect(() => {
    const sizes = new ResizeObserver((entries) => setWidth(entries[0].contentRect.width))
    sizes.observe(canvas.current!)
    return () => sizes.disconnect()
  }, [])

  useEffect(() => {
    if (width === 0) return
    let frame = 0
    // The first picture is the finished one. The button lets the seasons fall.
    const falls = run > 0 && !still
    const start = performance.now()
    const draw = (now: number) => {
      const done = paint(canvas.current!, date, rates, falls ? Math.max(0, now - start) : Infinity)
      if (!done) frame = requestAnimationFrame(draw)
    }
    draw(start)
    return () => cancelAnimationFrame(frame)
  }, [date, rates, run, still, width])

  const until = date.clearByDay!
  return (
    <div>
      <canvas
        ref={canvas}
        role="img"
        aria-label={`Field ${date.lotId} was empty by ${shortDate(until)} in ${date.percent} of 100 test seasons.`}
        className="block h-75 w-full rounded bg-plum"
      />
      <button
        onClick={() => setRun((before) => before + 1)}
        className="mt-4 min-h-12 cursor-pointer rounded bg-plum px-6 text-lg font-bold text-paper hover:bg-aubergine"
      >
        Run the bad seasons
      </button>
      <p className="mt-2 text-sm">
        Each dot is {rates.seasons / DOTS} test seasons. Seasons that never emptied the field in time have no dot.
      </p>
    </div>
  )
}

/** Draws one moment. Returns true once every dot has landed. */
function paint(canvas: HTMLCanvasElement, date: LotDate, rates: BadDays, passed: number): boolean {
  const sharp = Math.min(2, window.devicePixelRatio)
  const { clientWidth: width, clientHeight: height } = canvas
  canvas.width = width * sharp
  canvas.height = height * sharp
  const pen = canvas.getContext('2d')!
  pen.scale(sharp, sharp)

  const perDay = dotsPerDay(date.dayCounts, rates.seasons)
  const until = date.clearByDay!
  const column = (width - 24) / perDay.length
  const inRow = Math.max(3, Math.floor((column - 4) / 8))
  const rows = Math.ceil(Math.max(...perDay, 1) / inRow)
  const rowHeight = Math.min(8, (height - 86) / rows)

  pen.font = '14px Mukta, sans-serif'
  pen.textAlign = 'center'
  perDay.forEach((_, day) => {
    if (width < 560 && day % 2 === 1 && day !== until) return
    pen.fillStyle = day === until ? '#fffaf0' : '#cdb6c6'
    pen.fillText(calendarDay(day).dayNumber, 12 + column * (day + 0.5), height - 12)
  })

  const line = 12 + column * (until + 1)
  const onLeft = line > width * 0.6
  pen.fillStyle = '#fffaf0'
  pen.fillRect(line - 1, 40, 2, height - 68)
  pen.font = '700 16px Mukta, sans-serif'
  pen.textAlign = onLeft ? 'right' : 'left'
  pen.fillText(`Field ${date.lotId}: the date we give, ${shortDate(until)}`, line + (onLeft ? -8 : 8), 30)

  let landed = true
  fallingDots(perDay).forEach(({ day, place }, i) => {
    const part = (passed - i * GAP_MS) / FALL_MS
    if (part < 1) landed = false
    if (part < 0) return
    const bottom = height - FLOOR - Math.floor(place / inRow) * rowHeight
    const y = part < 1 ? -6 + (bottom + 6) * part * part : bottom
    const x = 12 + column * day + 6 + (place % inRow) * ((column - 8) / inRow)
    pen.fillStyle = day <= until ? '#fbdd9a' : '#a58a9c'
    pen.beginPath()
    pen.arc(x, y, Math.min(3, rowHeight / 2.2), 0, 7)
    pen.fill()
  })
  return landed
}
