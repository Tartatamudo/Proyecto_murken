export const CAPACIDADES_BARRIL = [20, 30, 50] as const

export type CapacidadBarril = (typeof CAPACIDADES_BARRIL)[number]
