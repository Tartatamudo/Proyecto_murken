export interface Cerveza {
  id: number
  nombre: string
  estilo: string | null
  stockLitros: number
  activo: boolean
  createdAt: string
  updatedAt: string
}

export interface CervezaPayload {
  nombre: string
  estilo?: string | null
}

export interface CervezasFilter {
  activo?: boolean
  q?: string
}

export interface EstadoPayload {
  activo: boolean
}
