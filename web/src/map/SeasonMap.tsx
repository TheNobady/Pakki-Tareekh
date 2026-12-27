import { Factory, Tractor } from 'lucide-react'
import type { MockData, Village } from '../api/types'
import { LotMark } from './LotMark'
import type { LotState } from './lotState'
import { AREA_KM, toMap, UNITS_PER_KM } from './position'

const SIZE = AREA_KM * UNITS_PER_KM
/** Room around the area, so names at the edge are not cut off. */
const MARGIN = 28

type Props = { data: MockData; states: LotState[]; selectedLot?: string | null }

/**
 * Our own drawing. The villages are invented, so real map tiles would mislead.
 * states has one entry for each lot, in the same order as data.lots.
 */
export function SeasonMap({ data, states, selectedLot }: Props) {
  const selected = data.lots.find((lot) => lot.id === selectedLot)
  return (
    <svg
      viewBox={`${-MARGIN} ${-MARGIN} ${SIZE + 2 * MARGIN} ${SIZE + 2 * MARGIN}`}
      className="max-h-[65vh] w-full rounded bg-mist"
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
      {data.villages.map((village) => (
        <VillageName key={village.name} village={village} />
      ))}
      {data.buyers.map((buyer) => (
        <g key={buyer.id}>
          <Marker place={buyer} className="fill-white stroke-ink" icon={Factory} iconClass="text-ink" />
          <Name place={buyer} text={buyer.name} dy={-20} />
        </g>
      ))}
      {data.balers.map((baler) => (
        <g key={baler.id}>
          <Marker place={baler} className="fill-night stroke-white" icon={Tractor} iconClass="text-white" />
          <Name place={baler} text={baler.id} dy={29} />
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
const NAME_STYLE = 'text-[20px] sm:text-[15px] fill-ink stroke-mist stroke-[3] [paint-order:stroke]'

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
