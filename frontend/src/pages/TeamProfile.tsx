import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api, type Team, type Player, type Match, type Tournament } from '../api/client'
import { computeAge } from '../utils/age'
import { MARQUEE_PLAYERS } from '../data/marqueePlayers'

export function TeamProfile() {
  const { id } = useParams<{ id: string }>()
  const teamId = Number(id)

  const { data: squadData, isLoading: squadLoading } = useQuery({
    queryKey: ['squad', teamId],
    queryFn: () => api.squad(teamId),
    enabled: !!teamId,
    refetchInterval: 5000,
  })
  const { data: allTeams } = useQuery({ queryKey: ['teams'], queryFn: api.teams })
  const { data: groups } = useQuery({ queryKey: ['groups'], queryFn: api.groups })
  const { data: tournament } = useQuery({ queryKey: ['tournament'], queryFn: api.tournament })
  const { data: matches } = useQuery({
    queryKey: ['matches', { teamId }],
    queryFn: () => api.matches({ teamId }),
    enabled: !!teamId,
    refetchInterval: 5000,
  })

  if (squadLoading || !squadData) return <div>Loading…</div>
  const { team, players } = squadData

  const marquee = pickMarquee(players, team.code)
  const rankedSquad = [...players].sort((a, b) => overallRating(b) - overallRating(a))
  const upcoming = (matches ?? [])
    .filter((m) => m.status === 'PENDING')
    .sort(
      (a, b) =>
        (a.matchday ?? 99) - (b.matchday ?? 99) || a.kickoffOrder - b.kickoffOrder,
    )
    .slice(0, 3)
  const stageLabel = tournament ? STAGE_LABEL[tournament.stage] : 'FIXTURES'

  const fifaRank = computeFifaRank(team, allTeams ?? [])
  const groupLetter = groups?.find((g) => g.id === team.groupId)?.name ?? '—'

  return (
    <div className="space-y-6 lg:space-y-8">
      <Hero team={team} fifaRank={fifaRank} groupLetter={groupLetter} />

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-8">
        <div className="lg:col-span-4 space-y-6 lg:space-y-8">
          {marquee && (
            <MarqueePlayerCard
              key={`${marquee.player.id}:${marquee.photoUrl ?? ''}`}
              player={marquee.player}
              photoUrl={marquee.photoUrl}
            />
          )}
          <ScheduleCard label={stageLabel} matches={upcoming} />
        </div>
        <div className="lg:col-span-8 space-y-6 lg:space-y-8">
          <SquadTable players={rankedSquad} />
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6 lg:gap-8">
            <SlotPlaceholder label="TEAM TACTICS" />
            <SlotPlaceholder label="PREDICTED WIN %" />
          </div>
        </div>
      </div>
    </div>
  )
}

// ---------- helpers ----------

function computeFifaRank(team: Team, all: Team[]): number | null {
  if (team.rating == null) return null
  const sorted = [...all].sort((a, b) => (b.rating ?? 0) - (a.rating ?? 0))
  const idx = sorted.findIndex((t) => t.id === team.id)
  return idx >= 0 ? idx + 1 : null
}

const KEY_ATTRS: Record<Player['position'], string[]> = {
  GK: ['handling', 'reflexes', 'aerial_ability', 'positioning'],
  DEF: ['tackling', 'heading', 'positioning', 'pace'],
  MID: ['passing', 'composure', 'stamina', 'shooting'],
  ATT: ['shooting', 'finishing', 'pace', 'positioning'],
}

const POSITION_CHIP: Record<Player['position'], string> = {
  GK: 'bg-blue-500/10 text-blue-400 border-blue-500/20',
  DEF: 'bg-orange-500/10 text-orange-400 border-orange-500/20',
  MID: 'bg-primary/10 text-primary border-primary/20',
  ATT: 'bg-red-500/10 text-red-400 border-red-500/20',
}

const STAGE_LABEL: Record<Tournament['stage'], string> = {
  SETUP: 'FIXTURES',
  GROUP: 'GROUP STAGE',
  R32: 'ROUND OF 32',
  R16: 'ROUND OF 16',
  QF: 'QUARTER-FINAL',
  SF: 'SEMI-FINAL',
  FINAL: 'FINAL',
  COMPLETE: 'FIXTURES',
}

function stageShortName(stage: string): string {
  switch (stage) {
    case 'R32':
      return '32'
    case 'R16':
      return '16'
    case 'QF':
      return 'QF'
    case 'SF':
      return 'SF'
    case 'FINAL':
      return 'F'
    case 'THIRD_PLACE':
      return '3PL'
    default:
      return stage.slice(0, 3).toUpperCase()
  }
}

function matchLabel(match: Match): { line1: string; line2: string } {
  if (match.matchday != null) return { line1: 'MD', line2: String(match.matchday) }
  return { line1: 'RD', line2: stageShortName(match.stage) }
}

function avgKeyAttr(p: Player): number {
  const keys = KEY_ATTRS[p.position]
  let sum = 0
  let n = 0
  for (const k of keys) {
    if (p.attributes[k] != null) {
      sum += p.attributes[k]
      n++
    }
  }
  return n === 0 ? 0 : sum / n
}

function overallRating(p: Player): number {
  return Math.min(99, Math.floor(avgKeyAttr(p) * 5))
}

function topAttrs(p: Player, n: number): Array<{ key: string; value: number }> {
  return Object.entries(p.attributes)
    .filter(([, v]) => typeof v === 'number' && Number.isFinite(v))
    .map(([key, value]) => ({ key, value: value as number }))
    .sort((a, b) => b.value - a.value)
    .slice(0, n)
}

function initials(name: string): string {
  const parts = name.trim().split(/\s+/)
  if (parts.length === 0) return '?'
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
}

function pickMarquee(
  squad: Player[],
  teamCode: string,
): { player: Player; photoUrl: string | null } | null {
  if (squad.length === 0) return null
  const curated = MARQUEE_PLAYERS[teamCode]
  if (curated) {
    const needle = curated.nameMatch.toLowerCase()
    const match = squad.find((p) => p.name.toLowerCase().includes(needle))
    if (match) return { player: match, photoUrl: curated.photoUrl }
  }
  const sorted = [...squad].sort((a, b) => overallRating(b) - overallRating(a))
  return { player: sorted[0], photoUrl: sorted[0].photoUrl ?? null }
}

// ---------- subcomponents ----------

function Hero({
  team,
  fifaRank,
  groupLetter,
}: {
  team: Team
  fifaRank: number | null
  groupLetter: string
}) {
  return (
    <section className="relative overflow-hidden rounded-3xl border border-white/10 h-72 md:h-96 flex items-end">
      <div
        aria-hidden
        className="absolute inset-0 bg-gradient-to-tr from-surface-dim via-surface-container/60 to-surface-container-low"
      />
      <div
        aria-hidden
        className="absolute inset-0 flex items-center justify-end pr-8 select-none pointer-events-none"
      >
        <span
          className="text-[14rem] md:text-[18rem] leading-none opacity-[0.08]"
          style={{ fontFamily: 'apple color emoji, segoe ui emoji, noto color emoji, sans-serif' }}
        >
          {team.flagEmoji ?? '🏳️'}
        </span>
      </div>
      <div className="relative z-10 p-6 md:p-12 w-full flex flex-col md:flex-row md:items-end justify-between gap-6">
        <div className="min-w-0">
          <div className="flex items-center gap-4 mb-3">
            <span
              aria-hidden
              className="inline-flex items-center justify-center w-12 h-8 rounded bg-white/5 text-xl leading-none border border-white/10 shrink-0"
              style={{ fontFamily: 'apple color emoji, segoe ui emoji, noto color emoji, sans-serif' }}
            >
              {team.flagEmoji ?? '🏳️'}
            </span>
            {team.groupId != null && (
              <span className="px-3 py-1 bg-primary/20 border border-primary/40 text-primary rounded text-label-caps uppercase">
                Qualified
              </span>
            )}
          </div>
          <h1 className="text-display-hero font-display tracking-tight leading-none">
            {team.code}
          </h1>
          <p className="text-headline-md text-on-surface-variant uppercase mt-2 truncate">
            {team.name}
          </p>
        </div>
        <div className="flex gap-3 md:gap-4 shrink-0">
          <StatPill label="FIFA Rank" value={fifaRank != null ? `#${fifaRank}` : '—'} accent="primary" />
          <StatPill label="Group" value={groupLetter} />
          <StatPill label="Rating" value={team.rating?.toFixed(0) ?? '—'} />
        </div>
      </div>
    </section>
  )
}

function StatPill({
  label,
  value,
  accent,
}: {
  label: string
  value: string
  accent?: 'primary'
}) {
  return (
    <div className="glass-card !rounded-xl !p-3 md:!p-4 text-center min-w-[80px] md:min-w-[100px]">
      <p className="text-label-caps uppercase text-on-surface-variant mb-1 whitespace-nowrap">
        {label}
      </p>
      <p
        className={`font-display tracking-tight tabular-nums ${
          accent === 'primary' ? 'text-primary' : 'text-on-surface'
        } text-headline-lg md:text-stat-value`}
      >
        {value}
      </p>
    </div>
  )
}

function MarqueePlayerCard({ player, photoUrl }: { player: Player; photoUrl: string | null }) {
  const [photoFailed, setPhotoFailed] = useState(false)
  const showPhoto = photoUrl != null && !photoFailed
  const top3 = topAttrs(player, 3)
  const age = computeAge(player.birthDate)

  return (
    <div className="glass-card !rounded-2xl !p-6 relative overflow-hidden group">
      <p className="text-label-caps uppercase text-primary mb-6">Marquee Player</p>
      <div
        className="w-32 h-32 rounded-2xl overflow-hidden mb-6 border-2 border-primary/30 rotate-2 group-hover:rotate-0 transition-transform bg-surface-container-high flex items-center justify-center"
      >
        {showPhoto ? (
          <img
            src={photoUrl ?? undefined}
            alt={player.name}
            className="w-full h-full object-cover"
            onError={() => setPhotoFailed(true)}
            referrerPolicy="no-referrer"
          />
        ) : (
          <span className="text-stat-value font-display text-primary">{initials(player.name)}</span>
        )}
      </div>
      <h3 className="text-headline-md font-display uppercase tracking-tight truncate">
        {player.name}
      </h3>
      <p className="text-on-surface-variant text-body-md mb-6">
        {player.subPosition}
        {age != null && ` · Age ${age}`}
        {player.jerseyNumber != null && ` · #${player.jerseyNumber}`}
      </p>
      <div className="space-y-3">
        {top3.map((a) => (
          <AttrBar key={a.key} label={a.key} value={a.value} />
        ))}
      </div>
    </div>
  )
}

function AttrBar({ label, value }: { label: string; value: number }) {
  const pct = Math.max(0, Math.min(100, (value / 20) * 100))
  return (
    <div>
      <div className="flex justify-between text-label-caps uppercase mb-1">
        <span className="text-on-surface tracking-widest">{label.replace(/_/g, ' ')}</span>
        <span className="text-primary tabular-nums">{value}</span>
      </div>
      <div className="h-1.5 w-full bg-white/5 rounded-full overflow-hidden">
        <div
          className="h-full bg-gradient-to-r from-primary to-tertiary"
          style={{ width: `${pct}%` }}
        />
      </div>
    </div>
  )
}

function ScheduleCard({ label, matches }: { label: string; matches: Match[] }) {
  return (
    <div className="glass-card !rounded-2xl !p-6">
      <div className="flex items-center justify-between mb-5">
        <h4 className="text-label-caps uppercase">{label}</h4>
      </div>
      {matches.length === 0 ? (
        <p className="text-on-surface-variant text-body-md text-center py-6">
          No upcoming matches
        </p>
      ) : (
        <div className="space-y-3">
          {matches.map((m) => (
            <ScheduleRow key={m.id} match={m} />
          ))}
        </div>
      )}
    </div>
  )
}

function ScheduleRow({ match }: { match: Match }) {
  const { line1, line2 } = matchLabel(match)
  const home = match.homeCode ?? match.homeSource ?? '?'
  const away = match.awayCode ?? match.awaySource ?? '?'
  return (
    <Link
      to={`/match/${match.id}`}
      aria-label={`Match details: ${home} versus ${away}, ${line1} ${line2}`}
      className="flex items-center gap-4 p-3 rounded-xl bg-white/5 hover:bg-white/10 transition-colors"
    >
      <div className="text-center min-w-[44px]">
        <p className="text-label-caps uppercase text-on-surface-variant">{line1}</p>
        <p className="text-headline-md font-display tracking-tight">{line2}</p>
      </div>
      <div className="flex-1 flex items-center justify-between gap-2 min-w-0">
        <span className="text-body-md font-bold uppercase truncate">{home}</span>
        <span className="text-label-caps uppercase text-on-surface-variant">VS</span>
        <span className="text-body-md font-bold uppercase truncate text-right">{away}</span>
      </div>
    </Link>
  )
}

function SquadTable({ players }: { players: Player[] }) {
  return (
    <div className="glass-card !rounded-2xl !p-0 overflow-hidden">
      <div className="px-6 md:px-8 py-5 border-b border-white/10 bg-white/5">
        <h4 className="text-headline-md font-display tracking-tight">
          {players.length}-MAN SQUAD LIST
        </h4>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse">
          <thead>
            <tr className="text-label-caps uppercase text-on-surface-variant border-b border-white/5">
              <th className="px-6 md:px-8 py-3">Player</th>
              <th className="px-3 py-3">Pos</th>
              <th className="px-3 py-3 text-right">OVR</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-white/5">
            {players.map((p) => (
              <SquadRow key={p.id} player={p} />
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}

function SquadRow({ player }: { player: Player }) {
  const age = computeAge(player.birthDate)
  return (
    <tr className="hover:bg-white/[0.03] transition-colors">
      <td className="px-6 md:px-8 py-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-surface-container-high border border-white/10 flex items-center justify-center text-body-md font-display text-on-surface-variant shrink-0">
            {initials(player.name)}
          </div>
          <div className="min-w-0">
            <p className="text-body-md font-bold uppercase truncate">{player.name}</p>
            <p className="text-label-caps uppercase text-on-surface-variant">
              {age != null ? `Age: ${age}` : '—'}
              {player.jerseyNumber != null && ` · #${player.jerseyNumber}`}
            </p>
          </div>
        </div>
      </td>
      <td className="px-3 py-4">
        <span
          className={`inline-block px-2 py-1 rounded text-label-caps uppercase border ${POSITION_CHIP[player.position]}`}
        >
          {player.subPosition || player.position}
        </span>
      </td>
      <td className="px-3 py-4 text-right">
        <span className="text-headline-md font-display tabular-nums">
          {overallRating(player)}
        </span>
      </td>
    </tr>
  )
}

function SlotPlaceholder({ label }: { label: string }) {
  return (
    <div className="glass-card !rounded-2xl flex items-center justify-center min-h-[160px] text-on-surface-variant">
      <span className="text-label-caps uppercase tracking-widest opacity-60">{label}</span>
    </div>
  )
}
