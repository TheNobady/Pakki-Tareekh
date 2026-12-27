/** The map is drawn at 10 units for each km. */
export const UNITS_PER_KM = 10
export const AREA_KM = 45

/** Positions count km from the south-west corner, but SVG counts down from the top. */
export function toMap(place: { x: number; y: number }) {
  return { x: place.x * UNITS_PER_KM, y: (AREA_KM - place.y) * UNITS_PER_KM }
}
