import { createRouter, createWebHistory } from 'vue-router'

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
      component: () => import('@/modules/dashboard/views/DashboardView.vue'),
      meta: { title: 'Inicio', group: 'Resumen' },
    },
    {
      path: '/stock',
      name: 'stock',
      component: () => import('@/modules/stock/views/StockView.vue'),
      meta: { title: 'Inventario', group: 'Resumen' },
    },
    {
      path: '/alertas',
      name: 'alertas',
      component: () => import('@/modules/alertas/views/AlertasView.vue'),
      meta: { title: 'Alertas', group: 'Resumen' },
    },
    {
      path: '/kardex',
      name: 'kardex',
      component: () => import('@/modules/kardex/views/KardexView.vue'),
      meta: { title: 'Movimientos', group: 'Resumen' },
    },
    {
      path: '/compras',
      name: 'compras',
      component: () => import('@/modules/compras/views/ComprasView.vue'),
      meta: { title: 'Compras', group: 'Día a día' },
    },
    {
      path: '/produccion',
      name: 'produccion',
      component: () => import('@/modules/produccion/views/ProduccionView.vue'),
      meta: { title: 'Producción', group: 'Día a día' },
    },
    {
      path: '/barriles',
      name: 'barriles',
      component: () => import('@/modules/barriles/views/BarrilesView.vue'),
      meta: { title: 'Barriles', group: 'Día a día' },
    },
    {
      path: '/ventas',
      name: 'ventas',
      component: () => import('@/modules/ventas/views/VentasView.vue'),
      meta: { title: 'Ventas', group: 'Día a día' },
    },
    {
      path: '/insumos',
      name: 'insumos',
      component: () => import('@/modules/insumos/views/InsumosView.vue'),
      meta: { title: 'Insumos', group: 'Productos y recetas' },
    },
    {
      path: '/cervezas',
      name: 'cervezas',
      component: () => import('@/modules/cervezas/views/CervezasView.vue'),
      meta: { title: 'Cervezas', group: 'Productos y recetas' },
    },
    {
      path: '/recetas',
      name: 'recetas',
      component: () => import('@/modules/recetas/views/RecetasView.vue'),
      meta: { title: 'Recetas', group: 'Productos y recetas' },
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('@/views/NotFoundView.vue'),
      meta: { title: 'Página no encontrada', group: 'Resumen' },
    },
  ],
})

export default router
