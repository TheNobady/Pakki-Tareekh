import * as THREE from 'three'
import type { Baler, Lot, LotPlan, Stop } from '../api/types'
import { isStopped } from '../board/stops'
import { addBox, addLabel, paint, type Spot, toScene } from './ground'

const TRUCKS_IN_VIEW = 9
const TRUCK_LEAVES_AT = 0.6
const TRUCK_DRIVES_FOR = 0.75

type Leg = Spot & { arrives: number }
type Trip = { from: Spot; to: Spot; leaves: number }

/** The balers go from field to field, and the trucks from a field to a buyer. */
export class Machines {
  private readonly balers: { id: string; start: Spot; body: THREE.Group; label: THREE.Sprite }[]
  private readonly trucks: THREE.Group[]
  private routes = new Map<string, Leg[]>()
  private trips: Trip[] = []

  constructor(
    scene: THREE.Scene,
    balers: Baler[],
    private readonly lots: Lot[],
    private readonly fields: Spot[],
    private readonly buyers: Map<string, Spot>,
  ) {
    this.balers = balers.map((baler) => ({
      id: baler.id,
      start: toScene(baler),
      body: vehicle(scene, '#7a2f6d', '#fff3d2'),
      label: addLabel(scene, baler.id, [0, 3, 0], 1.4),
    }))
    this.trucks = Array.from({ length: TRUCKS_IN_VIEW }, () => vehicle(scene, '#4f6fa0', '#fff3d2', '#f2c95c'))
  }

  /** Works out every route again. Needed only when the plan changes. */
  setPlan(work: Map<string, LotPlan>) {
    const jobs = this.lots.map((lot, i) => ({ spot: this.fields[i], work: work.get(lot.id) }))
    this.routes = new Map(
      this.balers.map(({ id, start }) => {
        const route: Leg[] = [{ ...start, arrives: -1 }]
        const own = jobs.filter((job) => job.work?.balerId === id)
        own.sort((a, b) => a.work!.baleDay! - b.work!.baleDay!)
        own.forEach((job, i) => {
          const day = job.work!.baleDay!
          const before = own.slice(0, i).filter((other) => other.work!.baleDay === day).length
          route.push({ x: job.spot.x, z: job.spot.z + 1.7, arrives: day + 0.3 + before * 0.32 })
        })
        return [id, route]
      }),
    )
    this.trips = jobs
      .filter((job) => job.work?.liftDay != null)
      .map((job) => ({
        from: job.spot,
        to: this.buyers.get(job.work!.buyerId!)!,
        leaves: job.work!.liftDay! + TRUCK_LEAVES_AT,
      }))
  }

  /** Puts every machine where it is now. Returns the places of the stopped balers. */
  update(day: number, stops: Stop[]): Spot[] {
    const stopped: Spot[] = []
    for (const baler of this.balers) {
      const route = this.routes.get(baler.id) ?? [{ ...baler.start, arrives: -1 }]
      const at = Math.max(0, route.filter((leg) => leg.arrives <= day + 0.45).length - 1)
      const here = route[at]
      const next = route[at + 1]
      const broken = isStopped(stops, baler.id, Math.floor(day))
      let { x, z } = here
      if (next && !broken) {
        const part = Math.min(1, Math.max(0, (day - (next.arrives - 0.95)) / 0.5))
        x += (next.x - here.x) * part
        z += (next.z - here.z) * part
        baler.body.rotation.y = heading(here, next)
      }
      baler.body.position.set(x, 0.12, z)
      baler.body.rotation.z = broken ? 0.16 : 0
      baler.label.position.set(x, 2.9, z)
      baler.label.material.color.set(broken ? '#ff8c7a' : '#ffffff')
      if (broken) stopped.push({ x, z })
    }

    const driving = this.trips.filter((trip) => day > trip.leaves && day < trip.leaves + TRUCK_DRIVES_FOR)
    this.trucks.forEach((truck, i) => {
      const trip = driving[i]
      truck.visible = trip !== undefined
      if (!trip) return
      const part = (day - trip.leaves) / TRUCK_DRIVES_FOR
      truck.position.set(
        trip.from.x + (trip.to.x - trip.from.x) * part,
        0.12,
        trip.from.z + (trip.to.z - trip.from.z) * part,
      )
      truck.rotation.y = heading(trip.from, trip.to)
    })
    return stopped
  }
}

const heading = (from: Spot, to: Spot) => Math.atan2(-(to.z - from.z), to.x - from.x)

/** With a load it is a truck. Without one it is a tractor that pulls a round baler. */
function vehicle(scene: THREE.Scene, body: string, cab: string, load?: string) {
  const group = new THREE.Group()
  addBox(group, [1.1, 0.7, 0.8], [0.1, 0.6, 0], body)
  addBox(group, [0.55, 1, 0.8], [0.85, 0.75, 0], cab)
  addBox(group, [0.5, 0.32, 0.7], [0.93, 0.98, 0], '#cfe0ea')
  if (load) {
    addBox(group, [1.7, 1.05, 0.95], [-0.75, 0.85, 0], load)
  } else {
    const drum = new THREE.Mesh(new THREE.CylinderGeometry(0.55, 0.55, 0.95, 14), paint('#f2c95c'))
    drum.rotation.x = Math.PI / 2
    drum.position.set(-1.05, 0.7, 0)
    drum.castShadow = true
    group.add(drum)
  }
  for (const x of [-1.1, -0.2, 0.8]) {
    const wheels = new THREE.Mesh(new THREE.CylinderGeometry(0.26, 0.26, 1, 10), paint('#2a1026'))
    wheels.rotation.x = Math.PI / 2
    wheels.position.set(x, 0.26, 0)
    group.add(wheels)
  }
  group.scale.setScalar(1.15)
  scene.add(group)
  return group
}
