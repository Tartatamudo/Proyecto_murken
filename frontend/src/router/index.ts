import { createRouter, createWebHistory } from 'vue-router'
import DashboardView from '@/modules/dashboard/views/DashboardView.vue'
import AlertasView from '@/modules/alertas/views/AlertasView.vue'
import BarrilesView from '@/modules/barriles/views/BarrilesView.vue'
import CervezasView from '@/modules/cervezas/views/CervezasView.vue'
import ComprasView from '@/modules/compras/views/ComprasView.vue'
import InsumosView from '@/modules/insumos/views/InsumosView.vue'
import KardexView from '@/modules/kardex/views/KardexView.vue'
import ProduccionView from '@/modules/produccion/views/ProduccionView.vue'
import RecetasView from '@/modules/recetas/views/RecetasView.vue'
import StockView from '@/modules/stock/views/StockView.vue'
import VentasView from '@/modules/ventas/views/VentasView.vue'

export type NavGroup = 'Resumen' | 'Día a día' | 'Productos y recetas'

declare module 'vue-router' {
  interface RouteMeta {
    title: string
    group: NavGroup
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'dashboard',
      component: DashboardView,
      meta: { title: 'Inicio', group: 'Resumen' },
    },
    {
      path: '/stock',
      name: 'stock',
      component: StockView,
      meta: { title: 'Inventario', group: 'Resumen' },
    },
    {
      path: '/alertas',
      name: 'alertas',
      component: AlertasView,
      meta: { title: 'Alertas', group: 'Resumen' },
    },
    {
      path: '/kardex',
      name: 'kardex',
      component: KardexView,
      meta: { title: 'Movimientos', group: 'Resumen' },
    },
    {
      path: '/compras',
      name: 'compras',
      component: ComprasView,
      meta: { title: 'Compras', group: 'Día a día' },
    },
    {
      path: '/produccion',
      name: 'produccion',
      component: ProduccionView,
      meta: { title: 'Producción', group: 'Día a día' },
    },
    {
      path: '/barriles',
      name: 'barriles',
      component: BarrilesView,
      meta: { title: 'Barriles', group: 'Día a día' },
    },
    {
      path: '/ventas',
      name: 'ventas',
      component: VentasView,
      meta: { title: 'Ventas', group: 'Día a día' },
    },
    {
      path: '/insumos',
      name: 'insumos',
      component: InsumosView,
      meta: { title: 'Insumos', group: 'Productos y recetas' },
    },
    {
      path: '/cervezas',
      name: 'cervezas',
      component: CervezasView,
      meta: { title: 'Cervezas', group: 'Productos y recetas' },
    },
    {
      path: '/recetas',
      name: 'recetas',
      component: RecetasView,
      meta: { title: 'Recetas', group: 'Productos y recetas' },
    },
  ],
})

export default router
