import { useEffect, useState } from 'react'
import type { SolverSearch } from '../api/types'
import { km, tonnes } from '../board/planText'

type Goal = SolverSearch['goals'][number]

const GOALS: Record<Goal['kind'], { title: string; unit: string; show: (value: number) => string }> = {
  STRAW_LEFT: { title: 'Leave no straw', unit: 'Straw left', show: tonnes },
  TRUCK_KM: { title: 'Drive the least', unit: 'Truck distance', show: km },
  THIN_MARGINS: {
    title: 'Make dates firm',
    unit: 'Penalty for few spare days',
    show: (value) => Math.round(value).toLocaleString('en-IN'),
  },
}
const REPLAY_MS = 5200
const WIDTH = 300
const HEIGHT = 150

/** Every better answer the solver found, goal by goal, at the moment it found it. */
export function SearchCharts({ search, still }: { search: SolverSearch; still: boolean }) {
  // From 0 to 1 over all three goals.
  const [part, setPart] = useState(1)
  const [run, setRun] = useState(0)

  useEffect(() => {
    if (run === 0) return
    let frame = 0
    const start = performance.now()
    const tick = (now: number) => {
      const next = Math.min(1, Math.max(0, (now - start) / REPLAY_MS))
      setPart(next)
      if (next < 1) frame = requestAnimationFrame(tick)
    }
    frame = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(frame)
  }, [run])

  return (
    <>
      <div className="mt-8 grid gap-8 md:grid-cols-3">
        {search.goals.map((goal, i) => (
          <GoalChart key={goal.kind} goal={goal} part={Math.min(1, Math.max(0, part * search.goals.length - i))} />
        ))}
      </div>
      {!still && (
        <button
          onClick={() => setRun((before) => before + 1)}
          className="mt-6 min-h-12 cursor-pointer rounded bg-straw px-6 text-lg font-bold text-plum hover:bg-paper"
        >
          Replay the search
        </button>
      )}
    </>
  )
}

function GoalChart({ goal, part }: { goal: Goal; part: number }) {
  const { title, unit, show } = GOALS[goal.kind]
  if (goal.found.length === 0) return null
  const now = goal.seconds * part
  // The first answer is shown from the start, so the line always has a value.
  const seen = goal.found.filter((step, i) => i === 0 || step.seconds <= now)
  const values = goal.found.map((step) => step.value)
  const low = Math.min(...values)
  const range = Math.max(...values) - low || 1
  const x = (seconds: number) => (seconds / goal.seconds) * WIDTH
  const y = (value: number) => HEIGHT - 10 - ((value - low) / range) * (HEIGHT - 28)
  const last = seen[seen.length - 1]
  const path = seen.map((step, i) => (i === 0 ? `M0 ${y(step.value)}` : `H${x(step.seconds)}V${y(step.value)}`)).join('')
  return (
    <div>
      <h3 className="text-xl font-bold">{title}</h3>
      <p>
        {unit}: <b>{show(last.value)}</b>
      </p>
      <svg
        viewBox={`-8 0 ${WIDTH + 16} ${HEIGHT + 22}`}
        className="mt-2 w-full"
        role="img"
        aria-label={`${unit} went from ${show(values[0])} to ${show(low)} in ${goal.seconds.toFixed(1)} seconds`}
      >
        <path d={`M0 ${HEIGHT}H${WIDTH}`} className="stroke-paper/40" />
        <path d={`${path}H${x(now)}`} className="fill-none stroke-straw stroke-4" strokeLinejoin="round" />
        <circle cx={x(now)} cy={y(last.value)} r={6} className="fill-paper" />
        <text y={HEIGHT + 18} className="fill-paper/80 text-sm">
          0 s
        </text>
        <text x={WIDTH} y={HEIGHT + 18} textAnchor="end" className="fill-paper/80 text-sm">
          {goal.seconds.toFixed(1)} s
        </text>
      </svg>
    </div>
  )
}
