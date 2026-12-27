<script setup lang="ts">
import { ref, watch } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import AppSidebar from '@/components/AppSidebar.vue'
import AppTopbar from '@/components/AppTopbar.vue'
import LoginGate from '@/components/auth/LoginGate.vue'
import ToastContainer from '@/components/ToastContainer.vue'
import { useAlertasStore } from '@/modules/alertas/store'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const alertasStore = useAlertasStore()
const authStore = useAuthStore()

const sidebarCollapsed = ref(false)
const mobileMenuOpen = ref(false)

function handleToggleSidebar(): void {
  if (typeof window !== 'undefined' && window.innerWidth < 1024) {
    mobileMenuOpen.value = !mobileMenuOpen.value
    return
  }
  sidebarCollapsed.value = !sidebarCollapsed.value
}

function closeMobileMenu(): void {
  mobileMenuOpen.value = false
}

watch(
  () => route.fullPath,
  () => {
    mobileMenuOpen.value = false
  },
)

watch(
  () => authStore.isAuthenticated,
  (authenticated) => {
    if (authenticated) {
      void alertasStore.refrescarResumen()
    }
  },
  { immediate: true },
)
</script>

<template>
  <LoginGate v-if="!authStore.isAuthenticated" />

  <div v-else class="flex min-h-screen flex-col bg-stone-50 text-stone-900">
    <AppTopbar
      :sidebar-collapsed="sidebarCollapsed"
      :mobile-menu-open="mobileMenuOpen"
      @toggle-sidebar="handleToggleSidebar"
    />

    <div class="flex flex-1">
      <AppSidebar
        :collapsed="sidebarCollapsed"
        :mobile-open="mobileMenuOpen"
        @close-mobile="closeMobileMenu"
      />

      <main class="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8">
        <RouterView />
      </main>
    </div>
  </div>

  <ToastContainer />
</template>
