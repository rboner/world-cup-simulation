// frontend/src/data/marqueePlayers.ts

export type MarqueePlayer = {
  /** Substring matched (case-insensitive) against player.name to find this marquee in the squad. */
  nameMatch: string
  /** Stable image URL — Wikimedia Commons preferred. */
  photoUrl: string
}

/**
 * Curated marquee per WC2026 qualifying team. Keyed by team.code (e.g. "USA").
 *
 * Selection logic (in TeamProfile.tsx):
 *   1. Look up MARQUEE_PLAYERS[team.code]
 *   2. Find player whose name includes nameMatch (case-insensitive)
 *   3. If matched → use that player + photoUrl (with onError → initials fallback)
 *   4. Else → highest-overall computed marquee + initials avatar
 *
 * Updating: visit https://en.wikipedia.org/wiki/<player_name>, right-click the
 * lead photo → "Copy image address". The upload.wikimedia.org URL is what to
 * paste into photoUrl. If a URL ever rots, the <img onError> handler shows
 * initials, so the page never breaks.
 */
export const MARQUEE_PLAYERS: Record<string, MarqueePlayer> = {
  // Populated in Task 7. Empty here so the rest of the page can build and
  // ship with graceful initials fallbacks while curation work is pending.
}
