<script setup lang="ts">
withDefaults(
  defineProps<{
    message: string | null
    testId?: string
  }>(),
  {
    testId: 'page-error',
  },
)
</script>

<template>
  <p
    v-if="message"
    :data-testid="testId"
    role="alert"
    class="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
  >
    {{ message }}
  </p>
</template>
