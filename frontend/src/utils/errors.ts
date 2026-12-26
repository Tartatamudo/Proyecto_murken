import type { Ref } from 'vue'
import { ApiError } from '@/api/client'

export function extractErrorMessage(err: unknown, fallbackMessage: string): string {
  if (err instanceof ApiError) {
    return err.problem?.detail || err.problem?.title || err.message
  }
  if (err instanceof Error) {
    return err.message
  }
  return fallbackMessage
}

export function applyStoreError(
  err: unknown,
  fallbackMessage: string,
  errorRef: Ref<string | null>,
  fieldErrorsRef?: Ref<Record<string, string>>,
): void {
  errorRef.value = extractErrorMessage(err, fallbackMessage)
  if (fieldErrorsRef) {
    fieldErrorsRef.value =
      err instanceof ApiError && err.problem?.errors ? { ...err.problem.errors } : {}
  }
}
