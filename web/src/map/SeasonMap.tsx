import { Factory, OctagonX, Tractor } from 'lucide-react'
import type { MockData, Village } from '../api/types'
import { LotMark } from './LotMark'
import type { LotState } from './lotState'
import { AREA_KM, toMap, UNITS_PER_KM } from './position'

const SIZE = AREA_KM * UNITS_PER_KM
/** Room around the area, so names at the edge are not cut off. */
const MARGIN = 28

type Props = {
  data: MockData
  states: LotState[]
  selectedLot?: string | null
  /** Where the balers are now. Without it, they are at their start points. */
  balerPlaces?: Place[]
  /** Balers that can't work on the day of the map. */
  stoppedBalers?: string[]
  /** The panel has buttons for the same choice, so the map is not the only way. */
  onChooseBaler?: (balerId: string) => void
  /** Two maps next to each other on a phone are too small for names. */
  small?: boolean
}

/**
 * Our own drawing. The villages are invented, so real map tiles would mislead.
 * states has one entry for each lot, in the same order as data.lots.
 */
export function SeasonMap({
  data,
  states,
  selectedLot,
  balerPlaces = data.balers,
  stoppedBalers = [],
  onChooseBaler,
  small = false,
}: Props) {
  const selected = data.lots.find((lot) => lot.id === selectedLot)
  const names = small ? 'max-md:hidden' : ''
  return (
    <svg
      viewBox={`${-MARGIN} ${-MARGIN} ${SIZE + 2 * MARGIN} ${SIZE + 2 * MARGIN}`}
      className={`${small ? 'max-h-[55vh]' : 'max-h-[65vh]'} w-full rounded bg-sand`}
      role="img"
      aria-label={`Map of ${data.lots.length} straw lots, ${data.balers.length} balers and ${data.buyers.length} buyers`}
    >
      {data.lots.map((lot, index) => {
        const { x, y } = toMap(lot)
        return (
          <g key={lot.id} transform={`translate(${x} ${y})`}>
            <title>{`${lot.id}, ${lot.village}, ${lot.tonnes} t`}</title>
            <LotMark state={states[index]} />
          </g>
        )
      })}
      <g className={names}>
        {data.villages.map((village) => (
          <VillageName key={village.name} village={village} />
        ))}
      </g>
      {data.buyers.map((buyer) => (
        <g key={buyer.id}>
          <Marker place={buyer} className="fill-white stroke-ink" icon={Factory} iconClass="text-ink" />
          <g className={names}>
            <Name place={buyer} text={buyer.name} dy={-20} />
          </g>
        </g>
      ))}
      {data.balers.map((baler, index) => (
        <g
          key={baler.id}
          onClick={onChooseBaler && (() => onChooseBaler(baler.id))}
          className={onChooseBaler && 'cursor-pointer'}
        >
          <Marker
            place={balerPlaces[index]}
            className={`stroke-white ${stoppedBalers.includes(baler.id) ? 'fill-vermilion' : 'fill-plum'}`}
            icon={stoppedBalers.includes(baler.id) ? OctagonX : Tractor}
            iconClass="text-white"
          />
          <g className={names}>
            <Name place={balerPlaces[index]} text={stoppedBalers.includes(baler.id) ? `${baler.id} stopped` : baler.id} dy={29} />
          </g>
        </g>
      ))}
      {selected && <SelectedRing place={selected} />}
    </svg>
  )
}

type Place = { x: number; y: number }

/** Drawn last, so nothing covers it. The dark edge keeps it clear on any colour. */
function SelectedRing({ place }: { place: Place }) {
  const { x, y } = toMap(place)
  return (
    <g className="fill-none">
      <circle cx={x} cy={y} r={16} className="stroke-ink stroke-[6]" />
      <circle cx={x} cy={y} r={16} className="stroke-straw stroke-[3.5]" />
    </g>
  )
}

function Marker(props: { place: Place; className: string; icon: typeof Factory; iconClass: string }) {
  const { x, y } = toMap(props.place)
  const Icon = props.icon
  return (
    <>
      <circle cx={x} cy={y} r={14} strokeWidth={1.5} className={props.className} />
      <Icon x={x - 9} y={y - 9} width={18} height={18} className={props.iconClass} />
    </>
  )
}

/**
 * The drawing shrinks on a phone, so the text starts larger there.
 * The thin pale edge keeps a name readable on top of dark lots.
 */
const NAME_STYLE = 'text-[20px] sm:text-[15px] fill-ink stroke-sand stroke-[3] [paint-order:stroke]'

function VillageName({ village }: { village: Village }) {
  const { x, y } = toMap(village)
  return (
    <g className="fill-ink">
      <circle cx={x} cy={y} r={3} />
      <text x={x + 7} y={y + 5} className={NAME_STYLE}>
        {village.name}
      </text>
    </g>
  )
}

/** The name of a baler or buyer. dy moves it above or below the marker. */
function Name({ place, text, dy }: { place: Place; text: string; dy: number }) {
  const { x, y } = toMap(place)
  return (
    <text x={x} y={y + dy} textAnchor="middle" className={`font-bold ${NAME_STYLE}`}>
      {text}
    </text>
  )
}
