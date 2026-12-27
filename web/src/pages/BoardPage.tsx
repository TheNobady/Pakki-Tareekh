import { useEffect, useRef, useState } from 'react'
import type { PlanKind, Season } from '../api/types'
import { DayStrip } from '../board/DayStrip'
import { DriverLinks } from '../board/DriverLinks'
import { FarmerCard } from '../board/FarmerCard'
import { LotList } from '../board/LotList'
import { PlanPanel } from '../board/PlanPanel'
import { SeasonDay } from '../board/SeasonDay'
import { lotStates } from '../map/lotState'
import { MapLegend } from '../map/MapLegend'
import { SeasonMap } from '../map/SeasonMap'
import { StopBaler } from '../board/StopBaler'
import { isStopped } from '../board/stops'
import { SeasonLoader } from '../ui/SeasonLoader'
import { usePageTitle } from '../ui/usePageTitle'

export function BoardPage() {
  return <SeasonLoader>{(season) => <Board season={season} />}</SeasonLoader>
}

function Board({ season }: { season: Season }) {
  usePageTitle('Mock season')
  const [chosenPlan, setChosenPlan] = useState<PlanKind | null>(null)
  const [balerId, setBalerId] = useState<string | null>(null)
  const [day, setDay] = useState(0)
  const [selectedLot, setSelectedLot] = useState<string | null>(null)

  // When a step is done, its button is gone. Move focus to the result, so a keyboard user is not sent to the top.
  const result = useRef<HTMLDivElement>(null)
  const step = `${season.state} ${season.stops.length}`
  const lastStep = useRef(step)
  useEffect(() => {
    if (lastStep.current === step) return
    lastStep.current = step
    result.current?.focus({ preventScroll: true })
    result.current?.scrollIntoView({ block: 'nearest' })
  }, [step])

  // Without a choice, it shows the newest plan: ours, or the repaired one after a stop.
  const plan = season.plans.find((each) => each.kind === chosenPlan) ?? season.plans.at(-1)
  const { lots, balers, trucks, buyers } = season.data
  // Before there is a plan, the map shows what happens if no machine comes.
  const states = lotStates(lots, plan, day)
  const canStop = season.state === 'ISSUED'
  const chooseBaler = (id: string) => {
    if (!season.stops.some((stop) => stop.balerId === id)) setBalerId(id)
  }

  // On a phone the list is far below the map and the farmer's card, so go to the one that shows this lot.
  const map = useRef<HTMLDivElement>(null)
  const card = useRef<HTMLDivElement>(null)
  const chooseFromList = (lotId: string | null) => {
    setSelectedLot(lotId)
    if (lotId !== null && window.matchMedia('(width < 64rem)').matches) {
      const target = card.current ?? map.current
      target?.scrollIntoView()
    }
  }

  const farmerLot = lots.find((lot) => lot.id === selectedLot)
  const farmerDate = season.dates.find((date) => date.lotId === selectedLot)
  const tonnes = lots.reduce((sum, lot) => sum + lot.tonnes, 0)
  const facts = [
    ['Straw lots', lots.length],
    ['Straw in the fields', `${tonnes.toLocaleString('en-IN')} t`],
    ['Balers', balers.length],
    ['Trucks', trucks],
    ['Buyers', buyers.length],
  ]
  return (
    <main className="mx-auto grid max-w-7xl gap-6 px-4 py-6 lg:grid-cols-[1fr_22rem]">
      <div className="space-y-4">
        <div ref={map} className="scroll-m-4">
          <SeasonMap
            data={season.data}
            states={states}
            selectedLot={selectedLot}
            stoppedBalers={balers.filter(({ id }) => isStopped(season.stops, id, day)).map(({ id }) => id)}
            onChooseBaler={canStop ? chooseBaler : undefined}
          />
        </div>
        {canStop && (
          <StopBaler
            season={season}
            day={day}
            balerId={balerId}
            onChoose={setBalerId}
            onRepaired={() => setChosenPlan(null)}
          />
        )}
        <DayStrip day={day} onChange={setDay} />
        {canStop && <SeasonDay season={season} day={day} />}
        {canStop && <DriverLinks links={season.drivers} />}
        <MapLegend states={states} />
      </div>
      <section>
        <h1 className="text-2xl font-bold text-plum">Mock season</h1>
        <div className="mt-4">
          <PlanPanel
            season={season}
            selected={plan?.kind}
            onSelect={setChosenPlan}
            onSelectLot={setSelectedLot}
            resultRef={result}
          >
            {season.dates.length > 0 && (
              <div ref={card} className="scroll-m-4">
                {farmerLot && farmerDate && <FarmerCard lot={farmerLot} date={farmerDate} />}
              </div>
            )}
          </PlanPanel>
        </div>
        <div className="mt-6">
          <LotList
            data={season.data}
            plan={plan}
            states={states}
            selectedLot={selectedLot}
            onSelect={chooseFromList}
            dates={season.dates}
            taps={season.taps}
          />
        </div>
        <dl className="mt-6 divide-y divide-ink/15">
          {facts.map(([name, value]) => (
            <div key={name} className="flex justify-between py-2">
              <dt>{name}</dt>
              <dd className="font-bold">{value}</dd>
            </div>
          ))}
        </dl>
      </section>
    </main>
  )
}
