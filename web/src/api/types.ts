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
}

export type Stop = { balerId: string; fromDay: number; days: number }

export type DateStatus = 'PROMISED' | 'HELD' | 'MOVED' | 'REFUSED'
export type EarlyNo = 'NO_BALER' | 'NO_TRUCK' | 'BUYER_FULL' | 'NO_TIME'

export type LotDate = {
  lotId: string
  token: string
  status: DateStatus
  clearByDay: number | null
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
  baleDay: number | null
  liftDay: number | null
  earlyNo: EarlyNo | null
}

export type Season = {
  id: string
  state: SeasonState
  data: MockData
  plans: Plan[]
  dates: LotDate[]
  stops: Stop[]
}
