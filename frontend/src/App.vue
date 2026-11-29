<script setup lang="ts">
import { RouterView } from 'vue-router'
</script>

<template>
  <div class="min-h-screen flex flex-col bg-stone-50 text-stone-900">
    <header class="border-b border-stone-200 bg-white">
      <div class="mx-auto flex max-w-5xl items-center justify-between px-6 py-4">
        <div class="flex items-center gap-3">
          <div class="flex h-9 w-9 items-center justify-center rounded-lg bg-amber-600 text-sm font-bold text-white">
            M
          </div>
          <div>
            <h1 class="text-lg font-semibold leading-tight text-stone-900">Murken ERP</h1>
            <p class="text-xs text-stone-500">ERP cervecero reducido</p>
          </div>
        </div>
        <span class="rounded-full bg-amber-100 px-3 py-1 text-xs font-medium text-amber-800">
          Base del sistema
        </span>
      </div>
    </header>

    <main class="mx-auto w-full max-w-5xl flex-1 px-6 py-8">
      <RouterView />
    </main>
  </div>
</template>
