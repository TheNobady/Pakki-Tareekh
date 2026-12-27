import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { createSeason } from '../api/client'
import type { Level } from '../api/types'
import { ActionButton } from '../ui/ActionButton'
import { CalendarPage } from '../ui/CalendarPage'
import { usePageTitle } from '../ui/usePageTitle'

const LEVELS: { level: Level; name: string; machines: string }[] = [
  { level: 'FEW', name: 'Few machines', machines: '2 balers, 4 trucks' },
  { level: 'TIGHT', name: 'Just enough machines', machines: '3 balers, 5 trucks' },
  { level: 'ENOUGH', name: 'Enough machines', machines: '4 balers, 7 trucks' },
]

export function StartPage() {
  usePageTitle('One firm date for every field')
  const [level, setLevel] = useState<Level>('TIGHT')
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const open = useMutation({
    mutationFn: createSeason,
    onSuccess: (season) => {
      // The board can show this season at once, without asking the API again.
      queryClient.setQueryData(['season', season.id], season)
      navigate(`/season/${season.id}`)
    },
  })

  return (
    <main className="mx-auto grid max-w-5xl items-center gap-12 px-4 py-10 md:grid-cols-[1fr_auto] md:py-20">
      <div>
        <h1 className="text-4xl leading-tight font-bold text-plum md:text-5xl">One firm date for every field</h1>
        <p className="mt-4 max-w-xl text-xl">
          Tell each farmer when the straw will be gone. Keep that date when a machine breaks.
        </p>

        <fieldset className="mt-8" disabled={open.isPending}>
          <legend className="font-bold">How many machines?</legend>
          <div className="mt-2 flex flex-wrap gap-3">
            {LEVELS.map((option) => (
              <label
                key={option.level}
                className="flex min-h-11 cursor-pointer items-center gap-3 rounded border border-ink/30 px-4 py-2 has-checked:border-aubergine has-checked:bg-sand"
              >
                <input
                  type="radio"
                  name="level"
                  className="size-5 accent-aubergine"
                  checked={level === option.level}
                  onChange={() => setLevel(option.level)}
                />
                <span>
                  <span className="block font-bold">{option.name}</span>
                  <span className="block text-sm">{option.machines}</span>
                </span>
              </label>
            ))}
          </div>
        </fieldset>

        <ActionButton busy={open.isPending} onClick={() => open.mutate(level)} className="mt-6">
          {open.isPending ? 'Opening the season…' : 'Open a mock season'}
        </ActionButton>
        {open.isError && (
          <p role="alert" className="mt-3 text-error">
            {open.error.message}
          </p>
        )}
      </div>

      <figure className="flex flex-col items-center justify-self-center">
        <CalendarPage day={0} />
        <figcaption className="mt-3">First day of the mock season</figcaption>
      </figure>
    </main>
  )
}
