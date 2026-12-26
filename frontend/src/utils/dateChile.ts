const chileDateFormatter = new Intl.DateTimeFormat('en-CA', {
  timeZone: 'America/Santiago',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
})

/**
 * Convierte un timestamp ISO o Date a clave local YYYY-MM-DD en zona horaria America/Santiago.
 * Evita bugs de desfase por uso de .slice(0, 10) sobre timestamps UTC.
 */
export function toLocalDateKey(isoOrDate: string | Date): string {
  const date = typeof isoOrDate === 'string' ? new Date(isoOrDate) : isoOrDate
  if (Number.isNaN(date.getTime())) {
    return typeof isoOrDate === 'string' ? isoOrDate.trim() : ''
  }
  return chileDateFormatter.format(date)
}
