<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <section
    data-testid="not-found-view"
    class="mx-auto max-w-lg rounded-xl border border-stone-200 bg-white p-8 text-center shadow-xs"
  >
    <p class="text-sm font-semibold text-amber-700">404</p>
    <h2 class="mt-2 text-xl font-semibold text-stone-900">Página no encontrada</h2>
    <p class="mt-2 text-sm text-stone-600">
      La ruta solicitada no existe dentro de los módulos disponibles del sistema.
    </p>
    <RouterLink
      to="/"
      class="mt-5 inline-flex items-center rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-amber-700"
    >
      Volver al inicio
    </RouterLink>
  </section>
</template>
