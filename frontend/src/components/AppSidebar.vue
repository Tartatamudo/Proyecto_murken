<script setup lang="ts">
import type { Component } from 'vue'
import { RouterLink } from 'vue-router'
import {
  Beer,
  Bell,
  BookOpen,
  Cylinder,
  FlaskConical,
  Layers,
  LayoutDashboard,
  Receipt,
  ScrollText,
  ShoppingCart,
  Wheat,
  X,
} from 'lucide-vue-next'
import { useAlertasStore } from '@/modules/alertas/store'
import type { NavGroup } from '@/router'

defineProps<{
  collapsed: boolean
  mobileOpen: boolean
}>()

const emit = defineEmits<{
  closeMobile: []
}>()

interface NavItem {
  to: string
  label: string
  icon: Component
  exact?: boolean
  showAlertsBadge?: boolean
}

interface NavSection {
  group: NavGroup
  items: NavItem[]
}

const NAV_SECTIONS: NavSection[] = [
  {
    group: 'Resumen',
    items: [
      { to: '/', label: 'Inicio', icon: LayoutDashboard, exact: true },
      { to: '/stock', label: 'Inventario', icon: Layers },
      { to: '/alertas', label: 'Alertas', icon: Bell, showAlertsBadge: true },
      { to: '/kardex', label: 'Movimientos', icon: ScrollText },
    ],
  },
  {
    group: 'Día a día',
    items: [
      { to: '/compras', label: 'Compras', icon: ShoppingCart },
      { to: '/produccion', label: 'Producción', icon: FlaskConical },
      { to: '/barriles', label: 'Barriles', icon: Cylinder },
      { to: '/ventas', label: 'Ventas', icon: Receipt },
    ],
  },
  {
    group: 'Productos y recetas',
    items: [
      { to: '/insumos', label: 'Insumos', icon: Wheat },
      { to: '/cervezas', label: 'Cervezas', icon: Beer },
      { to: '/recetas', label: 'Recetas', icon: BookOpen },
    ],
  },
]

const alertasStore = useAlertasStore()
</script>

<template>
  <div
    v-if="mobileOpen"
    data-testid="sidebar-backdrop"
    class="fixed inset-0 z-40 bg-stone-900/50 backdrop-blur-[1px] lg:hidden"
    aria-hidden="true"
    @click="emit('closeMobile')"
  />

  <aside
    data-testid="app-sidebar"
    aria-label="Navegación principal"
    :data-collapsed="collapsed ? 'true' : 'false'"
    class="fixed inset-y-0 left-0 z-50 flex flex-col border-r border-white/10 bg-[#0F1C26] text-slate-300 transition-all duration-200 lg:sticky lg:top-14 lg:z-20 lg:h-[calc(100vh-3.5rem)] lg:shrink-0 lg:translate-x-0"
    :class="[
      collapsed ? 'w-60 lg:w-16' : 'w-60',
      mobileOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0',
    ]"
  >
    <div class="flex h-14 items-center justify-between border-b border-white/10 px-4 lg:hidden">
      <div class="flex items-center gap-2.5">
        <span
          class="flex h-8 w-8 items-center justify-center rounded-lg bg-amber-500 text-sm font-extrabold text-white shadow-xs"
        >
          M
        </span>
        <span class="text-sm font-extrabold tracking-tight text-white">
          MURKEN<span class="text-amber-400">.</span>
        </span>
      </div>
      <button
        type="button"
        data-testid="sidebar-mobile-close"
        aria-label="Cerrar menú lateral"
        class="rounded-lg p-1.5 text-slate-300 hover:bg-white/10 hover:text-white"
        @click="emit('closeMobile')"
      >
        <X :size="18" :stroke-width="1.75" aria-hidden="true" />
      </button>
    </div>

    <nav class="flex-1 space-y-5 overflow-y-auto px-3 py-4">
      <div
        v-for="section in NAV_SECTIONS"
        :key="section.group"
        :data-testid="`sidebar-group-${section.group}`"
        class="space-y-1"
      >
        <p
          class="px-2.5 text-[11px] font-bold uppercase tracking-wider text-slate-400"
          :class="collapsed ? 'lg:sr-only' : ''"
        >
          {{ section.group }}
        </p>

        <RouterLink
          v-for="item in section.items"
          :key="item.to"
          :to="item.to"
          :title="item.label"
          :exact-active-class="item.exact ? 'bg-amber-500/15 text-amber-300 border border-amber-400/25' : undefined"
          :active-class="!item.exact ? 'bg-amber-500/15 text-amber-300 border border-amber-400/25' : undefined"
          class="group flex items-center justify-between rounded-lg border border-transparent px-2.5 py-2 text-sm font-medium text-slate-300 transition hover:bg-white/5 hover:text-white"
          :class="collapsed ? 'lg:justify-center lg:px-2' : ''"
          @click="emit('closeMobile')"
        >
          <span class="flex min-w-0 items-center gap-2.5">
            <component
              :is="item.icon"
              :size="18"
              :stroke-width="1.75"
              class="shrink-0"
              aria-hidden="true"
            />
            <span class="truncate" :class="collapsed ? 'lg:sr-only' : ''">
              {{ item.label }}
            </span>
          </span>

          <span
            v-if="item.showAlertsBadge"
            data-testid="sidebar-alertas-badge"
            class="inline-flex min-w-5 items-center justify-center rounded-full px-1.5 py-0.5 text-xs font-semibold tabular-nums"
            :class="[
              alertasStore.totalActivas > 0
                ? 'bg-red-600 text-white'
                : 'bg-white/10 text-slate-300',
              collapsed ? 'lg:hidden' : '',
            ]"
          >
            {{ alertasStore.totalActivas }}
          </span>
        </RouterLink>
      </div>
    </nav>
  </aside>
</template>
