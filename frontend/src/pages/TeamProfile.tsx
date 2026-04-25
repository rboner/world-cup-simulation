import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api, type Team } from '../api/client'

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

  if (squadLoading || !squadData) return <div>Loading…</div>
  const { team } = squadData

  const fifaRank = computeFifaRank(team, allTeams ?? [])
  const groupLetter = groups?.find((g) => g.id === team.groupId)?.name ?? '—'

  return (
    <div className="space-y-6 lg:space-y-8">
      <Hero team={team} fifaRank={fifaRank} groupLetter={groupLetter} />

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-8">
        <div className="lg:col-span-4 space-y-6 lg:space-y-8">
          <SlotPlaceholder label="MARQUEE PLAYER" />
          <SlotPlaceholder label="UPCOMING MATCHES" />
        </div>
        <div className="lg:col-span-8 space-y-6 lg:space-y-8">
          <SlotPlaceholder label="26-MAN SQUAD LIST" />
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

function SlotPlaceholder({ label }: { label: string }) {
  return (
    <div className="glass-card !rounded-2xl flex items-center justify-center min-h-[160px] text-on-surface-variant">
      <span className="text-label-caps uppercase tracking-widest opacity-60">{label}</span>
    </div>
  )
}
