<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { Bell, LogOut, Menu } from 'lucide-vue-next'
import { useAlertasStore } from '@/modules/alertas/store'
import { useAuthStore } from '@/stores/auth'

const props = defineProps<{
  sidebarCollapsed: boolean
  mobileMenuOpen: boolean
}>()

const isMobile = ref(typeof window !== 'undefined' ? window.innerWidth < 1024 : false)

function updateViewport(): void {
  if (typeof window !== 'undefined') {
    isMobile.value = window.innerWidth < 1024
  }
}

onMounted(() => {
  updateViewport()
  if (typeof window !== 'undefined') {
    window.addEventListener('resize', updateViewport)
  }
})

onBeforeUnmount(() => {
  if (typeof window !== 'undefined') {
    window.removeEventListener('resize', updateViewport)
  }
})

const sidebarExpanded = computed(() =>
  isMobile.value ? props.mobileMenuOpen : !props.sidebarCollapsed,
)

const emit = defineEmits<{
  toggleSidebar: []
}>()

const route = useRoute()
const alertasStore = useAlertasStore()
const authStore = useAuthStore()

const FALLBACK_TITLES: Record<string, string> = {
  '/': 'Inicio',
  '/stock': 'Inventario',
  '/alertas': 'Alertas',
  '/kardex': 'Movimientos',
  '/compras': 'Compras',
  '/produccion': 'Producción',
  '/barriles': 'Barriles',
  '/ventas': 'Ventas',
  '/insumos': 'Insumos',
  '/cervezas': 'Cervezas',
  '/recetas': 'Recetas',
}

const activeTitle = computed(() => {
  const metaTitle = route.meta?.title
  if (typeof metaTitle === 'string' && metaTitle.trim().length > 0) {
    return metaTitle
  }
  return FALLBACK_TITLES[route.path] ?? 'Inicio'
})
</script>

<template>
  <header class="sticky top-0 z-30 h-14 border-b border-stone-200 bg-white">
    <div class="flex h-full items-center justify-between gap-3 px-4 sm:px-6">
      <div class="flex min-w-0 items-center gap-3">
        <button
          type="button"
          data-testid="sidebar-toggle"
          :aria-expanded="sidebarExpanded"
          aria-label="Alternar menú lateral"
          title="Alternar menú lateral"
          class="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-stone-200 bg-white text-stone-600 transition hover:bg-stone-100 hover:text-stone-900"
          @click="emit('toggleSidebar')"
        >
          <Menu :size="18" :stroke-width="1.75" aria-hidden="true" />
        </button>

        <RouterLink to="/" class="flex shrink-0 items-center gap-2.5">
          <span
            class="flex h-8 w-8 items-center justify-center rounded-lg bg-amber-600 text-sm font-bold text-white"
          >
            M
          </span>
          <span class="hidden text-sm font-semibold tracking-tight text-stone-900 sm:inline">
            Murken
          </span>
        </RouterLink>

        <span class="hidden text-stone-300 sm:inline" aria-hidden="true">/</span>

        <h1
          data-testid="topbar-route-title"
          class="truncate text-sm font-semibold text-stone-800"
        >
          {{ activeTitle }}
        </h1>
      </div>

      <div class="flex shrink-0 items-center gap-2.5">
        <RouterLink
          to="/alertas"
          aria-label="Ver alertas de inventario"
          title="Ver alertas de inventario"
          class="inline-flex items-center gap-1.5 rounded-lg border border-stone-200 bg-white px-2.5 py-1.5 text-xs font-medium text-stone-700 transition hover:bg-stone-100"
        >
          <Bell :size="16" :stroke-width="1.75" aria-hidden="true" />
          <span
            data-testid="alertas-badge"
            class="inline-flex min-w-5 items-center justify-center rounded-full px-1.5 py-0.5 text-xs font-semibold tabular-nums"
            :class="
              alertasStore.totalActivas > 0
                ? 'bg-red-600 text-white'
                : 'bg-stone-200 text-stone-700'
            "
          >
            {{ alertasStore.totalActivas }}
          </span>
        </RouterLink>

        <template v-if="authStore.isAuthenticated">
          <span
            data-testid="topbar-username"
            class="hidden max-w-36 truncate text-xs font-medium text-stone-600 sm:inline"
          >
            {{ authStore.username }}
          </span>

          <button
            type="button"
            data-testid="logout-btn"
            aria-label="Cerrar sesión"
            title="Cerrar sesión"
            class="inline-flex items-center gap-1.5 rounded-lg border border-stone-200 bg-white px-2.5 py-1.5 text-xs font-medium text-stone-700 transition hover:bg-stone-100 hover:text-stone-900"
            @click="authStore.logout()"
          >
            <LogOut :size="15" :stroke-width="1.75" aria-hidden="true" />
            <span class="hidden sm:inline">Cerrar sesión</span>
          </button>
        </template>
      </div>
    </div>
  </header>
</template>
