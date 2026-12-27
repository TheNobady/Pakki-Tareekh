import { type ComponentType, useCallback, useEffect, useState } from 'react'
import { isStopped } from '../board/stops'
import { lotState } from '../map/lotState'
import { MapLegend } from '../map/MapLegend'
import { SeasonMap } from '../map/SeasonMap'
import type { BlockSceneProps } from '../scene/BlockScene'

type Props = Omit<BlockSceneProps, 'onFail'>

/** The block in 3D. Without WebGL, or if the 3D code can't load, the flat map takes its place. */
export function BlockView(props: Props) {
  const [Scene, setScene] = useState<ComponentType<BlockSceneProps> | null>(null)
  const [flat, setFlat] = useState(false)
  const fail = useCallback(() => setFlat(true), [])

  // The 3D code is large, so it loads on its own. The farmer page never asks for it.
  useEffect(() => {
    if (!hasWebGL()) return fail()
    let gone = false
    import('../scene/BlockScene').then((module) => !gone && setScene(() => module.BlockScene)).catch(fail)
    return () => {
      gone = true
    }
  }, [fail])

  if (flat) return <FlatBlock {...props} />
  if (!Scene) return <p className="grid h-full place-items-center">Drawing the block…</p>
  // The far edge of the block fades into the sky.
  return (
    <div className="h-115 [mask-image:linear-gradient(transparent,#000_24%)] lg:h-full lg:[mask-image:linear-gradient(transparent_24%,#000_44%)]">
      <Scene {...props} onFail={fail} />
    </div>
  )
}

function FlatBlock({ data, work, stops, day, selectedLot }: Props) {
  const today = Math.floor(day)
  const states = data.lots.map((lot) => lotState(lot, work.get(lot.id), today))
  return (
    <div className="mx-auto max-w-3xl space-y-3 p-4 lg:pt-46 lg:[&>svg]:max-h-[calc(100svh-31rem)]">
      <SeasonMap
        data={data}
        states={states}
        selectedLot={selectedLot}
        stoppedBalers={data.balers.filter(({ id }) => isStopped(stops, id, today)).map(({ id }) => id)}
      />
      <MapLegend states={states} />
    </div>
  )
}

function hasWebGL() {
  try {
    const context = document.createElement('canvas').getContext('webgl2') ?? document.createElement('canvas').getContext('webgl')
    // Browsers allow only a few of these at a time, so give this one back.
    context?.getExtension('WEBGL_lose_context')?.loseContext()
    return context !== null
  } catch {
    return false
  }
}
