// These types have the same names and fields as the Java records.

export type Level = 'FEW' | 'TIGHT' | 'ENOUGH'
export type SeasonState = 'DRAFT' | 'PLANNED' | 'ISSUED'
export type PlanKind = 'PHONE' | 'URGENT' | 'OURS' | 'REPAIR'

export type Village = { name: string; x: number; y: number }

export type Lot = {
  id: string
  village: string
  x: number
  y: number
  tonnes: number
  readyDay: number
  sowByDay: number
  callRank: number
}

export type Baler = { id: string; x: number; y: number }

export type Buyer = { id: string; name: string; x: number; y: number; dailyTonnes: number; totalTonnes: number }

export type MockData = {
  seed: number
  level: Level
  villages: Village[]
  lots: Lot[]
  buyers: Buyer[]
  balers: Baler[]
  trucks: number
}

export type LotPlan = {
  lotId: string
  balerId: string | null
  baleDay: number | null
  buyerId: string | null
  liftDay: number | null
}

export type Plan = {
  kind: PlanKind
  lots: LotPlan[]
  strawLeftTonnes: number
  travelKm: number
  provenBest: boolean
  /** How the solver found it. Null for the plans that no solver made. */
  search: SolverSearch | null
}

export type SolverSearch = {
  decisions: number
  goals: { kind: 'STRAW_LEFT' | 'TRUCK_KM' | 'THIN_MARGINS'; seconds: number; found: { seconds: number; value: number }[] }[]
}

export type Stop = { balerId: string; fromDay: number; days: number }

export type DateStatus = 'PROMISED' | 'HELD' | 'MOVED' | 'REFUSED'
export type EarlyNo = 'NO_BALER' | 'NO_TRUCK' | 'BUYER_FULL' | 'NO_TIME'

export type LotDate = {
  lotId: string
  token: string
  status: DateStatus
  clearByDay: number | null
  /** True if the date held in enough test seasons. If not, it is kacchi: provisional. */
  pakki: boolean
  /** In how many of 100 test seasons the field was empty by the date. */
  percent: number | null
  /** How many test seasons emptied the field on each day, from 0 to 15. */
  dayCounts: number[]
  earlyNo: EarlyNo | null
  /** The date before the last repair. */
  oldClearByDay: number | null
}

export type Farmer = {
  lotId: string
  village: string
  tonnes: number
  status: DateStatus
  clearByDay: number | null
  pakki: boolean
  percent: number | null
  baleDay: number | null
  liftDay: number | null
  earlyNo: EarlyNo | null
  /** The day the season is on. */
  currentDay: number
}

/** One job on a driver's page. buyer is null for a baler. canDo is false while a truck waits for the baler. */
export type Job = { lotId: string; village: string; tonnes: number; buyer: string | null; done: boolean; canDo: boolean }

/** balerId is null on the page that all truck drivers share. */
export type Driver = { balerId: string | null; currentDay: number; today: Job[]; tomorrow: Job[]; stop: Stop | null; replanning: boolean }

export type DriverLink = { token: string; balerId: string | null }

/** What can go wrong in a test season. Chances are percentages. All of them are assumptions. */
export type BadDays = {
  seasons: number
  breakdownChance: number
  breakdownMaxDays: number
  wetDayChance: number
  lateLotChance: number
  lateMaxDays: number
  missingTruckChance: number
  firmPercent: number
}

export type Season = {
  id: string
  /** Goes up by one with every change. */
  version: number
  state: SeasonState
  data: MockData
  plans: Plan[]
  dates: LotDate[]
  stops: Stop[]
  /** Breakdowns whose repair still runs. */
  openStops: Stop[]
  currentDay: number
  /** The day each lot was tapped as done by a driver, by lot ID. */
  taps: { baled: Record<string, number>; lifted: Record<string, number> }
  drivers: DriverLink[]
  badDays: BadDays
  /** First call first, with the same broken balers. Null before there is a plan. */
  todayPlan: Plan | null
}
