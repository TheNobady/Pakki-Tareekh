import { Factory, Tractor } from 'lucide-react'
import type { MockData, Village } from '../api/types'
import { AREA_KM, toMap, UNITS_PER_KM } from './position'

const SIZE = AREA_KM * UNITS_PER_KM
/** Room around the area, so names at the edge are not cut off. */
const MARGIN = 28

/** Our own drawing. The villages are invented, so real map tiles would mislead. */
export function SeasonMap({ data }: { data: MockData }) {
  return (
    <figure>
      <svg
        viewBox={`${-MARGIN} ${-MARGIN} ${SIZE + 2 * MARGIN} ${SIZE + 2 * MARGIN}`}
        className="max-h-[75vh] w-full rounded bg-mist"
        role="img"
        aria-label={`Map of ${data.lots.length} straw lots, ${data.balers.length} balers and ${data.buyers.length} buyers`}
      >
        {data.lots.map((lot) => {
          const { x, y } = toMap(lot)
          return (
            <rect
              key={lot.id}
              x={x - 7}
              y={y - 7}
              width={14}
              height={14}
              rx={2}
              className="fill-straw/40 stroke-soil"
            >
              <title>{`${lot.id}, ${lot.village}, ${lot.tonnes} t`}</title>
            </rect>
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
      </svg>
      <Legend />
    </figure>
  )
}

type Place = { x: number; y: number }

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

/** The drawing shrinks on a phone, so the text starts larger there. */
const NAME_SIZE = 'text-[20px] sm:text-[15px]'

function VillageName({ village }: { village: Village }) {
  const { x, y } = toMap(village)
  return (
    <g className="fill-ink">
      <circle cx={x} cy={y} r={3} />
      <text x={x + 7} y={y + 5} className={NAME_SIZE}>
        {village.name}
      </text>
    </g>
  )
}

/** The name of a baler or buyer. dy moves it above or below the marker. */
function Name({ place, text, dy }: { place: Place; text: string; dy: number }) {
  const { x, y } = toMap(place)
  return (
    <text x={x} y={y + dy} textAnchor="middle" className={`fill-ink font-bold ${NAME_SIZE}`}>
      {text}
    </text>
  )
}

function Legend() {
  return (
    <figcaption className="mt-2 flex flex-wrap gap-x-5 gap-y-1 text-sm">
      <span className="flex items-center gap-2">
        <span className="size-4 rounded-xs border border-soil bg-straw/40" />
        Straw lot
      </span>
      <span className="flex items-center gap-2">
        <span className="rounded-full bg-night p-1 text-white">
          <Tractor size={14} />
        </span>
        Baler
      </span>
      <span className="flex items-center gap-2">
        <span className="rounded-full border border-ink bg-white p-1">
          <Factory size={14} />
        </span>
        Buyer
      </span>
    </figcaption>
  )
}
