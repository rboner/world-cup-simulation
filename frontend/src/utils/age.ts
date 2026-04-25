/**
 * Compute the current age in whole years from an ISO birth date ("YYYY-MM-DD").
 * Returns null when the date is missing or unparseable so the UI can fall back
 * to a placeholder.
 */
export function computeAge(birthDate: string | null | undefined): number | null {
  if (!birthDate) return null
  const dob = new Date(birthDate)
  if (Number.isNaN(dob.getTime())) return null
  const now = new Date()
  let age = now.getFullYear() - dob.getFullYear()
  const monthDiff = now.getMonth() - dob.getMonth()
  if (monthDiff < 0 || (monthDiff === 0 && now.getDate() < dob.getDate())) {
    age--
  }
  return age
}
