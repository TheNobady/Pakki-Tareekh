// These types have the same names and fields as the Java records.

export type Level = 'FEW' | 'ENOUGH'
export type SeasonState = 'DRAFT' | 'PLANNED' | 'ISSUED'
export type PlanKind = 'PHONE' | 'URGENT' | 'OURS'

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

export type Season = { id: string; state: SeasonState; data: MockData; plans: Plan[] }
