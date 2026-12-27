import { useEffect, useRef } from 'react'
import type { LotPlan, MockData, Stop } from '../api/types'
import { type BlockScene as Scene, createBlockScene } from './createBlockScene'
import type { Face } from './face'

export type BlockSceneProps = {
  data: MockData
  work: Map<string, LotPlan>
  stops: Stop[]
  faces: Map<string, Face>
  day: number
  selectedLot: string | null
  still: boolean
  onPick: (lotId: string) => void
  onFail: () => void
}

/** Mounts the Three.js scene and passes each change on to it. React draws nothing in here. */
export function BlockScene(props: BlockSceneProps) {
  const { data, work, stops, faces, day, selectedLot, still, onPick, onFail } = props
  const container = useRef<HTMLDivElement>(null)
  const scene = useRef<Scene | null>(null)
  // The scene lives longer than one render, so it always calls the newest functions.
  const calls = useRef({ onPick, onFail })
  calls.current = { onPick, onFail }

  useEffect(() => {
    try {
      scene.current = createBlockScene(container.current!, {
        data,
        still,
        onPick: (lotId) => calls.current.onPick(lotId),
        onLost: () => calls.current.onFail(),
      })
    } catch {
      calls.current.onFail()
      return
    }
    return () => {
      scene.current?.dispose()
      scene.current = null
    }
  }, [data, still])

  // These also run right after the scene is made, so a new scene gets everything. data is there for that reason.
  useEffect(() => scene.current?.setPlan(work, stops), [work, stops, data, still])
  useEffect(() => scene.current?.setFaces(faces), [faces, data, still])
  useEffect(() => scene.current?.select(selectedLot), [selectedLot, data, still])
  useEffect(() => scene.current?.setDay(day), [day, data, still])

  return <div ref={container} className="h-full w-full" />
}
