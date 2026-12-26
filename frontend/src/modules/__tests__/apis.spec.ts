import { afterEach, describe, expect, it, vi } from 'vitest'
import * as alertasApi from '../alertas/api'
import * as kardexApi from '../kardex/api'
import * as stockApi from '../stock/api'

describe('module api helpers', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('alertas/api.ts builds query params via URLSearchParams', async () => {
    const spy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify([]), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      }),
    )

    await alertasApi.listAlertas('RESUELTA')
    expect(spy).toHaveBeenCalledWith('/api/alertas?estado=RESUELTA', expect.any(Object))
  })

  it('kardex/api.ts omits NaN/Infinity numeric ids', async () => {
    const spy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          content: [],
          page: 0,
          size: 25,
          totalElements: 0,
          totalPages: 0,
          first: true,
          last: true,
        }),
        { status: 200, headers: { 'content-type': 'application/json' } },
      ),
    )

    await kardexApi.fetchKardexPage({
      insumoId: Number.NaN,
      cervezaId: Number.POSITIVE_INFINITY,
      capacidadBarrilLitros: Number.NaN,
    })

    const url = String(spy.mock.calls[0]?.[0] ?? '')
    expect(url).toBe('/api/kardex?page=0&size=25')
  })

  it('stock/api.ts forwards AbortSignal to fetch', async () => {
    const spy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ insumos: [], cervezas: [], barriles: [] }), {
        status: 200,
        headers: { 'content-type': 'application/json' },
      }),
    )

    const controller = new AbortController()
    await stockApi.getStockGlobal({ q: 'malta' }, controller.signal)
    expect(spy).toHaveBeenCalledWith('/api/stock?q=malta', expect.any(Object))
    expect((spy.mock.calls[0]?.[1] as RequestInit | undefined)?.signal).toBeDefined()
  })
})
