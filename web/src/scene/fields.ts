import * as THREE from 'three'
import type { Lot, LotPlan } from '../api/types'
import { ASK, type Face } from './face'
import { type FieldState, fieldState } from './fieldState'
import { paint, type Spot } from './ground'

const STALKS = 40
const BALES = 6

/** Soil colour, and how much straw, how many bales and how much new wheat a field shows, from 0 to 1. */
const LOOKS: Record<FieldState, { soil: string; stalk: string; straw: number; bales: number; wheat: number }> = {
  STANDING: { soil: '#aeb040', stalk: '#a7ad3c', straw: 0.95, bales: 0, wheat: 0 },
  READY: { soil: '#e9c46a', stalk: '#f7d777', straw: 0.3, bales: 0, wheat: 0 },
  BALED: { soil: '#dcae55', stalk: '#f7d777', straw: 0.05, bales: 1, wheat: 0 },
  CLEARED: { soil: '#6b3a24', stalk: '#f7d777', straw: 0, bales: 0, wheat: 0 },
  GREEN: { soil: '#6b3a24', stalk: '#f7d777', straw: 0, bales: 0, wheat: 1 },
  LATE: { soil: '#2b1d1a', stalk: '#4a332c', straw: 0.1, bales: 0, wheat: 0 },
}

const HEADS: Record<Face['kind'], { back: string; text: string }> = {
  ASK: { back: '#2a1026', text: '#fffaf0' },
  PAKKI: { back: '#0b6e6a', text: '#fffaf0' },
  KACCHI: { back: '#f6b01e', text: '#2a1026' },
  NO: { back: '#d9341a', text: '#fffaf0' },
}

type Field = {
  lot: Lot
  spot: Spot
  width: number
  ground: THREE.Mesh<THREE.BoxGeometry, THREE.MeshLambertMaterial>
  page: THREE.Mesh<THREE.PlaneGeometry, THREE.MeshBasicMaterial>
  shown: Face
  next: Face
  /** From 0 to 1 while the page turns. Below 0 it still waits for its turn. Null when it rests. */
  turn: number | null
  state: FieldState | null
  straw: number
  bales: number
  wheat: number
  /** A little disorder for each stalk. */
  stalks: { twist: number; height: number }[]
}

/** The 44 fields: soil, stalks, bales, new wheat, and one calendar page each. */
export class Fields {
  private readonly fields: Field[]
  private readonly stalks: THREE.InstancedMesh
  private readonly bales: THREE.InstancedMesh
  private readonly wheat: THREE.InstancedMesh
  private readonly pages = new Map<string, THREE.Texture>()
  private readonly placer = new THREE.Object3D()
  private readonly color = new THREE.Color()

  constructor(scene: THREE.Scene, lots: Lot[], spots: Spot[], random: () => number) {
    const count = lots.length
    this.stalks = new THREE.InstancedMesh(new THREE.BoxGeometry(0.13, 1, 0.34), paint('#ffffff'), count * STALKS)
    this.bales = new THREE.InstancedMesh(new THREE.CylinderGeometry(0.3, 0.3, 0.62, 12), paint('#f2c95c'), count * BALES)
    this.wheat = new THREE.InstancedMesh(new THREE.ConeGeometry(0.07, 0.4, 4), paint('#3f9a4f'), count * STALKS)
    this.stalks.castShadow = true
    this.bales.castShadow = true
    for (const mesh of [this.stalks, this.bales, this.wheat]) {
      mesh.frustumCulled = false
      scene.add(mesh)
    }
    const pole = new THREE.CylinderGeometry(0.05, 0.05, 2.6, 5)
    const sheet = new THREE.PlaneGeometry(1.6, 1.87)
    this.fields = lots.map((lot, i) => {
      const spot = spots[i]
      const width = 2.7 + lot.tonnes / 60
      const ground = new THREE.Mesh(new THREE.BoxGeometry(width, 0.22, 2.7), paint('#e9c46a'))
      ground.position.set(spot.x, 0.05, spot.z)
      ground.receiveShadow = true
      const stand = new THREE.Mesh(pole, paint('#5a3423'))
      stand.position.set(spot.x, 1.2, spot.z - 0.9)
      stand.castShadow = true
      const page = new THREE.Mesh(
        sheet,
        new THREE.MeshBasicMaterial({ map: this.picture(ASK), side: THREE.DoubleSide, fog: false, transparent: true }),
      )
      page.position.set(spot.x, 2.9, spot.z - 0.9)
      page.rotation.x = -0.32
      page.castShadow = true
      // A click on the soil or on the page finds the lot by this name.
      ground.name = page.name = lot.id
      scene.add(ground, stand, page)
      const stalks = Array.from({ length: STALKS }, () => ({ twist: random() - 0.5, height: random() * 0.35 + 0.85 }))
      return {
        lot, spot, width, ground, page, stalks,
        shown: ASK, next: ASK, turn: null, state: null, straw: 0.9, bales: 0, wheat: 0,
      }
    })
  }

  /** The things that can be clicked. */
  get targets(): THREE.Object3D[] {
    return this.fields.flatMap((field) => [field.ground, field.page])
  }

  /** Turns every page that has to say something new, from west to east. */
  setFaces(faces: Map<string, Face>, still: boolean) {
    for (const field of this.fields) {
      const face = faces.get(field.lot.id) ?? ASK
      if (pageKey(face) === pageKey(field.next)) continue
      field.next = face
      if (still) this.showPage(field)
      else field.turn = -(field.spot.x + 26) / 40
    }
  }

  /** Pages drawn before the fonts were ready look wrong, so draw them again. */
  redrawPages() {
    this.pages.forEach((page) => page.dispose())
    this.pages.clear()
    this.fields.forEach((field) => this.setPicture(field, field.shown))
  }

  setPageSize(scale: number) {
    for (const { page } of this.fields) {
      page.scale.setScalar(scale)
      page.position.y = 2 + 0.9 * scale
    }
  }

  /** Moves every field towards how it should look now. Returns the fields that ran out of time. */
  update(work: Map<string, LotPlan>, day: number, seconds: number): Spot[] {
    const speed = Math.min(1, seconds * 7)
    const late: Spot[] = []
    let changed = false
    this.fields.forEach((field, i) => {
      const state = fieldState(field.lot, work.get(field.lot.id), day)
      if (state === 'LATE') late.push(field.spot)
      const look = LOOKS[state]
      const straw = glide(field.straw, look.straw, speed)
      const bales = glide(field.bales, look.bales, speed)
      const wheat = glide(field.wheat, look.wheat, speed / 2)
      if (state !== field.state || straw !== field.straw || bales !== field.bales || wheat !== field.wheat) {
        Object.assign(field, { state, straw, bales, wheat })
        this.placeCrop(field, i)
        changed = true
      }
      field.ground.material.color.lerp(this.color.set(look.soil), speed)
      this.turnPage(field, seconds)
      field.page.material.opacity = glide(field.page.material.opacity, state === 'GREEN' ? 0.35 : 1, speed)
    })
    if (changed) {
      for (const mesh of [this.stalks, this.bales, this.wheat]) mesh.instanceMatrix.needsUpdate = true
      this.stalks.instanceColor!.needsUpdate = true
    }
    return late
  }

  dispose() {
    this.pages.forEach((page) => page.dispose())
  }

  private placeCrop(field: Field, index: number) {
    const { placer, color } = this
    const { spot, straw, bales, wheat } = field
    color.set(LOOKS[field.state!].stalk)
    field.stalks.forEach((stalk, n) => {
      const column = ((n % 8) + 0.5) / 8 - 0.5
      const row = (Math.floor(n / 8) + 0.5) / 5 - 0.5
      const x = spot.x + column * (field.width - 0.3) + stalk.twist * 0.12
      const z = spot.z + row * 2.5
      const height = Math.max(0.001, straw * stalk.height)
      placer.rotation.set(0, stalk.twist, 0)
      placer.position.set(x, 0.16 + height / 2, z)
      placer.scale.set(field.state === 'STANDING' ? 1.3 : 1, height, straw < 0.02 ? 0.001 : 1)
      placer.updateMatrix()
      this.stalks.setMatrixAt(index * STALKS + n, placer.matrix)
      this.stalks.setColorAt(index * STALKS + n, color)
      placer.position.set(x, 0.16 + wheat * 0.2, z)
      placer.scale.setScalar(Math.max(0.001, wheat))
      placer.updateMatrix()
      this.wheat.setMatrixAt(index * STALKS + n, placer.matrix)
    })
    for (let n = 0; n < BALES; n++) {
      placer.rotation.set(Math.PI / 2, 0, n * 0.7)
      placer.position.set(spot.x + ((n % 3) - 1) * 0.9, 0.16 + 0.3 * bales, spot.z + (n < 3 ? -0.55 : 0.65))
      placer.scale.setScalar(Math.max(0.001, bales))
      placer.updateMatrix()
      this.bales.setMatrixAt(index * BALES + n, placer.matrix)
    }
  }

  /** The page turns to its edge, changes its picture there, and turns back. */
  private turnPage(field: Field, seconds: number) {
    if (field.turn === null) return
    field.turn += seconds * 2.6
    const part = Math.min(1, Math.max(0, field.turn))
    field.page.rotation.y = (part < 0.5 ? part : part - 1) * Math.PI
    if (part >= 0.5) this.showPage(field)
    if (part >= 1) field.turn = null
  }

  private showPage(field: Field) {
    if (field.shown === field.next) return
    field.shown = field.next
    this.setPicture(field, field.next)
  }

  private setPicture(field: Field, face: Face) {
    field.page.material.map = this.picture(face)
    field.page.material.needsUpdate = true
  }

  /** Fields with the same date share one picture. */
  private picture(face: Face): THREE.Texture {
    const known = this.pages.get(pageKey(face))
    if (known) return known
    const canvas = document.createElement('canvas')
    canvas.width = 168
    canvas.height = 196
    const pen = canvas.getContext('2d')!
    const head = HEADS[face.kind]
    pen.fillStyle = '#fffaf0'
    pen.fillRect(0, 0, 168, 196)
    pen.fillStyle = head.back
    pen.fillRect(0, 0, 168, 56)
    pen.textAlign = 'center'
    pen.fillStyle = head.text
    pen.font = '700 36px Mukta, sans-serif'
    pen.fillText(face.head, 84, 41)
    pen.fillStyle = '#2a1026'
    pen.font = `400 ${face.kind === 'NO' ? 90 : 118}px "Yatra One", Mukta, serif`
    pen.fillText(face.big, 84, face.kind === 'NO' ? 156 : 168)
    const picture = new THREE.CanvasTexture(canvas)
    this.pages.set(pageKey(face), picture)
    return picture
  }
}

const pageKey = (face: Face) => `${face.kind} ${face.head} ${face.big}`
/** One step from a to b. It lands on b exactly, so a field that is done needs no more work. */
const glide = (a: number, b: number, speed: number) => (Math.abs(a - b) < 0.004 ? b : a + (b - a) * speed)
