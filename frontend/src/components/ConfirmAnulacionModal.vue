<script setup lang="ts">
import { computed, ref, toRef } from 'vue'
import { useModalA11y } from '@/composables/useModalA11y'

const props = withDefaults(
  defineProps<{
    open: boolean
    title: string
    subtitle?: string
    motivo: string
    motivoError?: string | null
    modalError?: string | null
    saving?: boolean
    confirmLabel?: string
    savingLabel?: string
    placeholder?: string
    modalTestId?: string
    formTestId?: string
    motivoTestId?: string
    errorTestId?: string
    cancelTestId?: string
    submitTestId?: string
    titleId?: string
    inputId?: string
  }>(),
  {
    subtitle: undefined,
    motivoError: null,
    modalError: null,
    saving: false,
    confirmLabel: 'Confirmar anulación',
    savingLabel: 'Anulando...',
    placeholder: 'Ej. Registro duplicado o error de captura',
    modalTestId: 'anular-modal',
    formTestId: 'anular-form',
    motivoTestId: 'anular-motivo-input',
    errorTestId: 'anular-motivo-error',
    cancelTestId: 'anular-cancel-btn',
    submitTestId: 'anular-confirm-btn',
    titleId: 'anular-modal-title',
    inputId: 'anular-motivo',
  },
)

const emit = defineEmits<{
  'update:motivo': [value: string]
  cancel: []
  confirm: []
}>()

const motivoInputRef = ref<HTMLTextAreaElement | null>(null)
const isOpenRef = toRef(props, 'open')
const motivoErrorId = computed(() => `${props.inputId}-error`)

const { onBackdropClick } = useModalA11y(
  isOpenRef,
  () => emit('cancel'),
  motivoInputRef,
)

function handleInput(event: Event): void {
  const target = event.target as HTMLTextAreaElement
  emit('update:motivo', target.value)
}

function handleSubmit(): void {
  if (props.saving) return
  emit('confirm')
}
</script>

<template>
  <div
    v-if="open"
    :data-testid="modalTestId"
    class="fixed inset-0 z-50 flex items-center justify-center bg-stone-900/40 p-4"
    role="dialog"
    aria-modal="true"
    :aria-labelledby="titleId"
    @click="onBackdropClick"
  >
    <div class="w-full max-w-md rounded-xl border border-stone-200 bg-white p-6 shadow-lg">
      <h3 :id="titleId" class="text-base font-semibold text-stone-900">
        {{ title }}
      </h3>
      <p v-if="subtitle" class="mt-1 text-sm text-stone-600">
        {{ subtitle }}
      </p>

      <p
        v-if="modalError"
        data-testid="anular-modal-error"
        role="alert"
        class="mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700"
      >
        {{ modalError }}
      </p>

      <form :data-testid="formTestId" class="mt-4 space-y-4" @submit.prevent="handleSubmit">
        <div>
          <label :for="inputId" class="mb-1 block text-xs font-medium text-stone-700">
            Motivo de anulación *
          </label>
          <textarea
            :id="inputId"
            ref="motivoInputRef"
            :value="motivo"
            :data-testid="motivoTestId"
            rows="3"
            maxlength="255"
            :placeholder="placeholder"
            :aria-invalid="motivoError ? 'true' : undefined"
            :aria-describedby="motivoError ? motivoErrorId : undefined"
            class="w-full rounded-lg border border-stone-300 px-3 py-2 text-sm text-stone-900 focus:border-red-500 focus:ring-2 focus:ring-red-200 focus:outline-none"
            @input="handleInput"
          />
          <p
            v-if="motivoError"
            :id="motivoErrorId"
            :data-testid="errorTestId"
            role="alert"
            class="mt-1 text-xs text-red-600"
          >
            {{ motivoError }}
          </p>
        </div>

        <div class="flex justify-end gap-2">
          <button
            type="button"
            :data-testid="cancelTestId"
            class="rounded-lg border border-stone-300 bg-white px-4 py-2 text-sm font-medium text-stone-700 transition hover:bg-stone-100"
            @click="emit('cancel')"
          >
            Cancelar
          </button>
          <button
            type="submit"
            :data-testid="submitTestId"
            :disabled="saving"
            class="rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {{ saving ? savingLabel : confirmLabel }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
