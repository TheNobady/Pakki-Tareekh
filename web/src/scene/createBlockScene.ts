import * as THREE from 'three'
import type { LotPlan, MockData, Stop } from '../api/types'
import type { Face } from './face'
import { FULL_HAZE } from './fieldState'
import { Fields } from './fields'
import { addBuyers, addLand, seededRandom, type Spot, spreadFields } from './ground'
import { Machines } from './machines'

const PUFFS = 84
const PUFFS_PER_PLACE = 9
const CLEAR_AIR = new THREE.Color('#fbdd9a')
const SMOKE = new THREE.Color('#b7a08e')

type Options = {
  data: MockData
  /** With reduced motion, nothing glides, turns or drifts. */
  still: boolean
  onPick: (lotId: string) => void
  /** The browser took the graphics card away. */
  onLost: () => void
}

export type BlockScene = ReturnType<typeof createBlockScene>

/**
 * The block in 3D. It is plain Three.js: React only tells it what to show, through the functions at the end.
 * It draws its own frames, so a slow page does not slow the picture.
 */
export function createBlockScene(container: HTMLElement, { data, still, onPick, onLost }: Options) {
  const canvas = document.createElement('canvas')
  canvas.className = 'block h-full w-full cursor-pointer touch-pan-y'
  canvas.setAttribute('role', 'img')
  canvas.setAttribute('aria-label', `Block of ${data.lots.length} fields. Each field carries a calendar page.`)

  const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 1.6))
  renderer.shadowMap.enabled = true
  renderer.shadowMap.type = THREE.PCFSoftShadowMap
  container.append(canvas)

  const scene = new THREE.Scene()
  const fog = new THREE.Fog(CLEAR_AIR.getHex(), 76, 130)
  scene.fog = fog
  const camera = new THREE.PerspectiveCamera(30, 1, 1, 260)
  addLights(scene)

  const random = seededRandom()
  const spots = spreadFields(data.lots)
  addLand(scene, spots, random)
  const buyers = addBuyers(scene, data.buyers, spots)
  const fields = new Fields(scene, data.lots, spots, random)
  const machines = new Machines(scene, data.balers, data.lots, spots, buyers)
  const puffs = addPuffs(scene)
  const ring = addRing(scene)

  let day = 0
  let work = new Map<string, LotPlan>()
  let stops: Stop[] = []

  // The pages need the calendar font. Without it they still work, just less pretty.
  let gone = false
  Promise.all([document.fonts.load('118px "Yatra One"', '1'), document.fonts.load('700 36px Mukta', 'O')])
    .then(() => !gone && fields.redrawPages())
    .catch(() => {})

  const resize = () => {
    const { clientWidth: width, clientHeight: height } = canvas
    if (width === 0 || height === 0) return
    const wide = window.innerWidth >= 1024
    renderer.setSize(width, height, false)
    camera.aspect = width / height
    camera.fov = wide ? 30 : 34
    // Step back on a narrow screen, so the whole block stays in view.
    const back = Math.max(1, (wide ? 1.75 : 1.35) / camera.aspect)
    camera.position.set(0, 35 * back, (wide ? 64 : 60) * back)
    camera.lookAt(0, wide ? 8.2 : 2, 0)
    camera.updateProjectionMatrix()
    fog.near = 78 * back
    fog.far = 132 * back
    fields.setPageSize(window.innerWidth < 640 ? 1.6 : 1)
  }
  const sizes = new ResizeObserver(resize)
  sizes.observe(canvas)

  const pick = (event: MouseEvent) => {
    const box = canvas.getBoundingClientRect()
    const point = new THREE.Vector2(
      ((event.clientX - box.left) / box.width) * 2 - 1,
      -((event.clientY - box.top) / box.height) * 2 + 1,
    )
    const ray = new THREE.Raycaster()
    ray.setFromCamera(point, camera)
    const hit = ray.intersectObjects(fields.targets)[0]
    if (hit) onPick(hit.object.name)
  }
  canvas.addEventListener('click', pick)

  const lost = (event: Event) => {
    event.preventDefault()
    onLost()
  }
  canvas.addEventListener('webglcontextlost', lost)

  // Draw nothing while the block is scrolled out of view.
  let visible = true
  const views = new IntersectionObserver((entries) => (visible = entries[0].isIntersecting))
  views.observe(canvas)

  let frame = 0
  let last = performance.now()
  const draw = (now: number) => {
    frame = requestAnimationFrame(draw)
    const seconds = still ? 1 : Math.min(0.05, Math.max(0, now - last) / 1000)
    last = now
    if (!visible) return
    const late = fields.update(work, day, seconds)
    const broken = machines.update(day, stops)
    movePuffs(puffs, [...late, ...broken], still ? 0 : now)
    fog.color.copy(CLEAR_AIR).lerp(SMOKE, Math.min(1, late.length / FULL_HAZE) * 0.8)
    renderer.render(scene, camera)
  }
  frame = requestAnimationFrame(draw)

  return {
    setDay: (value: number) => {
      day = value
    },
    setPlan: (plan: Map<string, LotPlan>, stopped: Stop[]) => {
      work = plan
      stops = stopped
      machines.setPlan(plan)
    },
    setFaces: (faces: Map<string, Face>) => fields.setFaces(faces, still),
    select: (lotId: string | null) => {
      const index = data.lots.findIndex((lot) => lot.id === lotId)
      ring.visible = index >= 0
      if (index >= 0) ring.position.set(spots[index].x, 0.24, spots[index].z)
    },
    dispose: () => {
      gone = true
      cancelAnimationFrame(frame)
      sizes.disconnect()
      views.disconnect()
      canvas.removeEventListener('click', pick)
      canvas.removeEventListener('webglcontextlost', lost)
      fields.dispose()
      disposeAll(scene)
      renderer.dispose()
      renderer.forceContextLoss()
      canvas.remove()
    },
  }
}

function addLights(scene: THREE.Scene) {
  scene.add(new THREE.HemisphereLight('#fff3d6', '#a8643c', 0.62))
  const sun = new THREE.DirectionalLight('#ffe2b0', 0.62)
  sun.position.set(34, 38, -14)
  sun.castShadow = true
  sun.shadow.mapSize.set(2048, 2048)
  Object.assign(sun.shadow.camera, { left: -42, right: 42, top: 42, bottom: -42, far: 130 })
  sun.shadow.bias = -0.0008
  scene.add(sun)
}

/** Marks the chosen field. */
function addRing(scene: THREE.Scene) {
  const material = new THREE.MeshBasicMaterial({ color: '#2a1026', side: THREE.DoubleSide })
  const ring = new THREE.Mesh(new THREE.RingGeometry(2.2, 2.55, 40), material)
  ring.rotation.x = -Math.PI / 2
  ring.visible = false
  scene.add(ring)
  return ring
}

function addPuffs(scene: THREE.Scene) {
  const canvas = document.createElement('canvas')
  canvas.width = canvas.height = 64
  const pen = canvas.getContext('2d')!
  const blur = pen.createRadialGradient(32, 32, 2, 32, 32, 32)
  blur.addColorStop(0, 'rgba(74, 56, 56, 0.75)')
  blur.addColorStop(1, 'rgba(74, 56, 56, 0)')
  pen.fillStyle = blur
  pen.fillRect(0, 0, 64, 64)
  const map = new THREE.CanvasTexture(canvas)
  return Array.from({ length: PUFFS }, () => {
    const puff = new THREE.Sprite(new THREE.SpriteMaterial({ map, transparent: true, depthWrite: false }))
    puff.visible = false
    scene.add(puff)
    return puff
  })
}

/** Smoke over the fields that ran out of time, and over broken balers. */
function movePuffs(puffs: THREE.Sprite[], places: Spot[], now: number) {
  puffs.forEach((puff, i) => {
    puff.visible = i < places.length * PUFFS_PER_PLACE
    if (!puff.visible) return
    const place = places[i % places.length]
    const age = (now * 0.00016 + i * 0.137) % 1
    puff.position.set(
      place.x + age * 3 + Math.sin(i * 9) * 0.7,
      0.5 + age * 8,
      place.z - age * 1.5 + Math.cos(i * 7) * 0.6,
    )
    puff.scale.setScalar(1.2 + age * 5)
    puff.material.opacity = (1 - age) * Math.min(1, age * 6) * 0.85
  })
}

function disposeAll(scene: THREE.Scene) {
  scene.traverse((object) => {
    if (!(object instanceof THREE.Mesh || object instanceof THREE.Sprite)) return
    object.geometry.dispose()
    for (const material of [object.material].flat() as (THREE.Material & { map?: THREE.Texture | null })[]) {
      material.map?.dispose()
      material.dispose()
    }
  })
}
