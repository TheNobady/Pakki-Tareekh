import * as THREE from 'three'
import type { Buyer, Lot } from '../api/types'

export type Spot = { x: number; z: number }

/** A small random generator with a fixed start, so the block looks the same on every visit. */
export function seededRandom(seed = 7) {
  let state = seed
  return () => (state = (state * 16807) % 2147483647) / 2147483647
}

/** Kilometres on the map to units in the scene. North is away from the viewer. */
export const toScene = (place: { x: number; y: number }): Spot => ({
  x: (place.x - 22) * 1.12,
  z: -(place.y - 23) * 0.98,
})

/** Fields in one village are close together, so push them apart until none overlap. */
export function spreadFields(lots: Lot[]): Spot[] {
  const spots = lots.map(toScene)
  for (let round = 0; round < 160; round++) {
    for (let a = 0; a < spots.length; a++) {
      for (let b = 0; b < a; b++) {
        const p = spots[a]
        const q = spots[b]
        const overlapX = 4.1 - Math.abs(p.x - q.x)
        const overlapZ = 3.7 - Math.abs(p.z - q.z)
        if (overlapX <= 0 || overlapZ <= 0) continue
        if (overlapX < overlapZ) {
          const push = (p.x < q.x ? -1 : 1) * overlapX * 0.26
          p.x += push
          q.x -= push
        } else {
          const push = (p.z < q.z ? -1 : 1) * overlapZ * 0.26
          p.z += push
          q.z -= push
        }
      }
    }
  }
  return spots
}

export const paint = (color: string) => new THREE.MeshLambertMaterial({ color })

type Size = [width: number, height: number, depth: number]
type At = [x: number, y: number, z: number]

export function addBox(parent: THREE.Object3D, size: Size, at: At, color: string, castShadow = true) {
  const box = new THREE.Mesh(new THREE.BoxGeometry(...size), paint(color))
  box.position.set(...at)
  box.castShadow = castShadow
  box.receiveShadow = true
  parent.add(box)
  return box
}

/** A name that always faces the viewer and is never hidden behind something. */
export function addLabel(scene: THREE.Scene, text: string, at: At, height = 1.5) {
  const canvas = document.createElement('canvas')
  canvas.width = 512
  canvas.height = 96
  const pen = canvas.getContext('2d')!
  pen.font = '700 58px Mukta, sans-serif'
  pen.textAlign = 'center'
  pen.lineJoin = 'round'
  pen.lineWidth = 12
  pen.strokeStyle = '#fffaf0'
  pen.fillStyle = '#2a1026'
  pen.strokeText(text, 256, 66)
  pen.fillText(text, 256, 66)
  const material = new THREE.SpriteMaterial({
    map: new THREE.CanvasTexture(canvas),
    depthTest: false,
    transparent: true,
    fog: false,
  })
  const label = new THREE.Sprite(material)
  label.scale.set(height * 5.33, height, 1)
  label.position.set(...at)
  label.renderOrder = 9
  scene.add(label)
  return label
}

const PATCH_COLORS = ['#d9a441', '#cf9a3e', '#e0b458', '#bd8b3a', '#d3a94e', '#a9973f']
const TREE_COLORS = ['#8fc46a', '#b4cf62', '#74b56e']
const TREES = 150

/** Everything that never moves: the land, the canal and the trees. */
export function addLand(scene: THREE.Scene, fields: Spot[], random: () => number) {
  addBox(scene, [260, 1, 200], [0, -0.62, -20], '#c98f3b', false)
  const placer = new THREE.Object3D()
  const color = new THREE.Color()

  const patches: Spot[] = []
  for (let x = -66; x < 66; x += 5.4) {
    for (let z = -62; z < 36; z += 4.4) patches.push({ x: x + random(), z: z + random() * 0.6 })
  }
  const land = new THREE.InstancedMesh(new THREE.BoxGeometry(5.1, 0.1, 4.1), paint('#ffffff'), patches.length)
  patches.forEach((patch, i) => {
    placer.position.set(patch.x, -0.1, patch.z)
    placer.updateMatrix()
    land.setMatrixAt(i, placer.matrix)
    land.setColorAt(i, color.set(PATCH_COLORS[Math.floor(random() * PATCH_COLORS.length)]))
  })
  land.receiveShadow = true
  scene.add(land)

  addBox(scene, [170, 0.08, 1.5], [0, 0, 2], '#5b93b5', false).rotation.y = 0.22

  const crowns = new THREE.InstancedMesh(new THREE.IcosahedronGeometry(0.9, 1), paint('#ffffff'), TREES)
  const trunks = new THREE.InstancedMesh(new THREE.CylinderGeometry(0.12, 0.16, 1.2, 5), paint('#5a3423'), TREES)
  for (let i = 0; i < TREES; ) {
    const spot = { x: random() * 120 - 60, z: random() * 86 - 54 }
    if (!isFree(fields, spot, 3.1)) continue
    const size = 0.6 + random() * 0.7
    placer.scale.setScalar(size)
    placer.position.set(spot.x, 1.5 * size, spot.z)
    placer.updateMatrix()
    crowns.setMatrixAt(i, placer.matrix)
    crowns.setColorAt(i, color.set(TREE_COLORS[i % TREE_COLORS.length]))
    placer.position.y = 0.6 * size
    placer.updateMatrix()
    trunks.setMatrixAt(i, placer.matrix)
    i++
  }
  crowns.castShadow = true
  scene.add(crowns, trunks)
}

const BUYER_COLORS = ['#7a2f6d', '#4f6fa0', '#8a5a34']

/** Draws the buyers and returns where they ended up, by ID. A buyer on top of a field moves aside. */
export function addBuyers(scene: THREE.Scene, buyers: Buyer[], fields: Spot[]): Map<string, Spot> {
  return new Map(
    buyers.map((buyer, i) => {
      const { x, z } = moveAside(toScene(buyer), fields)
      const color = BUYER_COLORS[i % BUYER_COLORS.length]
      addBox(scene, [3.6, 1.8, 2.4], [x, 0.9, z], '#fff3d2')
      addBox(scene, [3.8, 0.4, 2.6], [x, 1.95, z], color)
      addBox(scene, [1.4, 1.2, 2.2], [x + 2.3, 0.6, z], color)
      const chimney = new THREE.Mesh(new THREE.CylinderGeometry(0.24, 0.34, 4, 10), paint('#fff3d2'))
      chimney.position.set(x - 1.2, 3.4, z - 0.5)
      chimney.castShadow = true
      scene.add(chimney)
      addLabel(scene, buyer.name, [x, 6.3, z])
      return [buyer.id, { x, z }]
    }),
  )
}

const distance = (a: Spot, b: Spot) => Math.hypot(a.x - b.x, a.z - b.z)
const isFree = (fields: Spot[], spot: Spot, room: number) => fields.every((field) => distance(field, spot) > room)

function moveAside(start: Spot, fields: Spot[]): Spot {
  const spot = { ...start }
  for (let step = 0; step < 60 && !isFree(fields, spot, 4.6); step++) {
    const nearest = fields.reduce((a, b) => (distance(b, spot) < distance(a, spot) ? b : a))
    const away = distance(nearest, spot) || 1
    const x = ((spot.x - nearest.x) / away) * 0.4
    const z = ((spot.z - nearest.z) / away) * 0.4
    // The small sideways step helps it out from between two fields.
    spot.x += x + 0.2
    spot.z += z
  }
  return spot
}
