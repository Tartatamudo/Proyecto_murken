import { nextTick, onBeforeUnmount, watch, type Ref } from 'vue'

/**
 * Maneja accesibilidad básica de modales:
 * - Cierre con tecla Escape.
 * - Enfoque inicial al abrir y restauración del foco al elemento disparador al cerrar.
 */
export function useModalA11y(
  isOpen: Ref<boolean>,
  onClose: () => void,
  initialFocusRef?: Ref<HTMLElement | null>,
): { onBackdropClick: (event: MouseEvent) => void } {
  let previousActiveElement: HTMLElement | null = null

  function handleKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape' && isOpen.value) {
      event.preventDefault()
      onClose()
    }
  }

  function onBackdropClick(event: MouseEvent): void {
    if (event.target === event.currentTarget) {
      onClose()
    }
  }

  watch(
    isOpen,
    async (open) => {
      if (typeof document === 'undefined' || typeof window === 'undefined') {
        return
      }
      if (open) {
        previousActiveElement =
          document.activeElement instanceof HTMLElement ? document.activeElement : null
        window.addEventListener('keydown', handleKeydown)
        await nextTick()
        initialFocusRef?.value?.focus()
      } else {
        window.removeEventListener('keydown', handleKeydown)
        previousActiveElement?.focus()
        previousActiveElement = null
      }
    },
    { immediate: true },
  )

  onBeforeUnmount(() => {
    if (typeof window !== 'undefined') {
      window.removeEventListener('keydown', handleKeydown)
    }
  })

  return { onBackdropClick }
}
