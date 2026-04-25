import { useParams } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { motion, AnimatePresence } from 'framer-motion'
import { useMemo } from 'react'
import { api, type Team } from '../api/client'
import { useMatchStream } from '../hooks/useMatchStream'

type FeedEvent = {
  id: number
  minute: number
  type: string
  primaryPlayerId: number | null
  primaryPlayerName: string | null
  secondaryPlayerId: number | null
  secondaryPlayerName: string | null
  teamId: number | null
  description: string
}

export function MatchSim() {
  const { id } = useParams<{ id: string }>()
  const matchId = Number(id)
  const qc = useQueryClient()

  const { data, isLoading, refetch } = useQuery({
    queryKey: ['match', matchId],
    queryFn: () => api.match(matchId),
    enabled: !!matchId,
    refetchInterval: (q) => (q.state.data?.match.status === 'LIVE' ? 2000 : false),
  })

  const { data: teams } = useQuery({ queryKey: ['teams'], queryFn: api.teams })
  const teamById = useMemo(
    () => new Map<number, Team>((teams ?? []).map((t) => [t.id, t])),
    [teams],
  )

  const stream = useMatchStream(data?.match.homeTeamId ?? null, data?.match.awayTeamId ?? null)

  if (isLoading || !data) return <div className="text-on-surface-variant">Loading…</div>
  const { match } = data

  const isStreaming = stream.status !== 'IDLE'

  const events: FeedEvent[] =
    isStreaming && stream.events.length > 0
      ? stream.events.map((e, idx) => ({
          id: -idx - 1,
          minute: e.minute,
          type: e.type,
          primaryPlayerId: e.primaryPlayerId,
          primaryPlayerName: null,
          secondaryPlayerId: e.secondaryPlayerId,
          secondaryPlayerName: null,
          teamId: e.teamId,
          description: e.description,
        }))
      : data.events

  const homeScore = isStreaming ? stream.homeScore : match.homeScore ?? 0
  const awayScore = isStreaming ? stream.awayScore : match.awayScore ?? 0

  const homeTeam = match.homeTeamId != null ? teamById.get(match.homeTeamId) : undefined
  const awayTeam = match.awayTeamId != null ? teamById.get(match.awayTeamId) : undefined

  const stats = computeStats(events, match.homeTeamId, match.awayTeamId)

  const minute = isStreaming ? stream.minute : match.status === 'COMPLETED' ? 90 : 0
  const statusLabel = computeStatusLabel(match.status, stream.status, minute)

  const startWatching = () => {
    stream.start(matchId)
    setTimeout(() => {
      refetch()
      qc.invalidateQueries({ queryKey: ['tournament'] })
    }, 200)
  }

  return (
    <div className="space-y-6">
      <Scoreboard
        homeName={match.homeName ?? '—'}
        homeCode={match.homeCode ?? '?'}
        homeFlag={homeTeam?.flagEmoji ?? null}
        homeScore={homeScore}
        awayName={match.awayName ?? '—'}
        awayCode={match.awayCode ?? '?'}
        awayFlag={awayTeam?.flagEmoji ?? null}
        awayScore={awayScore}
        stage={match.stage}
        matchday={match.matchday}
        statusLabel={statusLabel}
        statusVariant={statusVariant(match.status, stream.status)}
      />

      <Controls
        match={match}
        stream={stream}
        onWatch={startWatching}
        onSimInstant={async () => {
          await api.simInstant(matchId)
          refetch()
          qc.invalidateQueries()
        }}
      />

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-7">
          <Feed events={events} matchStatus={match.status} streamStatus={stream.status} />
        </div>
        <div className="lg:col-span-5 flex flex-col gap-6">
          <PossessionCard
            homeName={match.homeName ?? '—'}
            awayName={match.awayName ?? '—'}
            homeShare={stats.possessionHome}
          />
          <MatchMetricsCard stats={stats} />
        </div>
      </div>
    </div>
  )
}

function Scoreboard({
  homeName,
  homeCode,
  homeFlag,
  homeScore,
  awayName,
  awayCode,
  awayFlag,
  awayScore,
  stage,
  matchday,
  statusLabel,
  statusVariant,
}: {
  homeName: string
  homeCode: string
  homeFlag: string | null
  homeScore: number
  awayName: string
  awayCode: string
  awayFlag: string | null
  awayScore: number
  stage: string
  matchday: number | null
  statusLabel: string
  statusVariant: 'live' | 'final' | 'pending'
}) {
  return (
    <div className="glass-card !p-0 overflow-hidden flex flex-col md:flex-row items-stretch shadow-xl">
      <SideBlock
        name={homeName}
        code={homeCode}
        flag={homeFlag}
        align="right"
        accent="text-primary"
      />
      <div className="flex flex-col items-center justify-center px-8 py-6 bg-surface-container-low border-y md:border-x md:border-y-0 border-white/10 min-w-[220px]">
        <div className="text-label-caps uppercase text-on-surface-variant mb-2">
          {stage}
          {matchday != null && ` · MD${matchday}`}
        </div>
        <div className="flex items-center gap-3">
          <span className="text-display-hero font-display tabular-nums">{homeScore}</span>
          <span className="text-on-surface-variant font-display text-headline-lg">:</span>
          <span className="text-display-hero font-display tabular-nums">{awayScore}</span>
        </div>
        <StatusPill label={statusLabel} variant={statusVariant} />
      </div>
      <SideBlock
        name={awayName}
        code={awayCode}
        flag={awayFlag}
        align="left"
        accent="text-secondary"
      />
    </div>
  )
}

function SideBlock({
  name,
  code,
  flag,
  align,
  accent,
}: {
  name: string
  code: string
  flag: string | null
  align: 'left' | 'right'
  accent: string
}) {
  const reverse = align === 'left'
  return (
    <div
      className={[
        'flex-1 flex items-center gap-5 p-6',
        reverse ? 'justify-start bg-gradient-to-r from-white/5 to-transparent' : 'justify-end bg-gradient-to-l from-white/5 to-transparent',
      ].join(' ')}
    >
      {!reverse && (
        <div className={`text-right min-w-0 ${reverse ? '' : 'order-1'}`}>
          <div className="text-headline-md font-display uppercase tracking-tight truncate">
            {name}
          </div>
          <div className={`text-label-caps uppercase font-bold ${accent}`}>{code}</div>
        </div>
      )}
      <div
        aria-hidden
        className={[
          'w-16 h-16 rounded-xl border-2 border-white/10 bg-surface-container-highest',
          'flex items-center justify-center text-4xl leading-none shrink-0',
          reverse ? 'order-1' : 'order-2',
        ].join(' ')}
        style={{ fontFamily: 'apple color emoji, segoe ui emoji, noto color emoji, sans-serif' }}
      >
        {flag ?? '🏳️'}
      </div>
      {reverse && (
        <div className="text-left min-w-0">
          <div className="text-headline-md font-display uppercase tracking-tight truncate">
            {name}
          </div>
          <div className={`text-label-caps uppercase font-bold ${accent}`}>{code}</div>
        </div>
      )}
    </div>
  )
}

function StatusPill({ label, variant }: { label: string; variant: 'live' | 'final' | 'pending' }) {
  if (!label) return null
  const styles =
    variant === 'live'
      ? 'bg-primary/15 border-primary/40 text-primary'
      : variant === 'final'
        ? 'bg-white/5 border-white/10 text-on-surface-variant'
        : 'bg-tertiary/10 border-tertiary/30 text-tertiary'
  return (
    <div
      className={`mt-3 px-3 py-1 rounded-full border flex items-center gap-2 ${styles}`}
    >
      {variant === 'live' && (
        <span className="w-2 h-2 rounded-full bg-primary animate-pulse" />
      )}
      <span className="text-label-caps uppercase tracking-widest">{label}</span>
    </div>
  )
}

function Controls({
  match,
  stream,
  onWatch,
  onSimInstant,
}: {
  match: { status: string }
  stream: ReturnType<typeof useMatchStream>
  onWatch: () => void
  onSimInstant: () => void
}) {
  const showStart = match.status === 'PENDING' && stream.status === 'IDLE'
  const showLive = stream.status === 'LIVE'
  if (!showStart && !showLive && stream.status !== 'CONNECTING' && stream.status !== 'ERROR') {
    return null
  }
  return (
    <div className="flex flex-wrap gap-3">
      {showStart && (
        <>
          <button
            onClick={onWatch}
            className="rounded-md bg-primary text-on-primary font-semibold px-5 py-2 hover:bg-primary/90 transition"
          >
            ▶ Watch Live
          </button>
          <button
            onClick={onSimInstant}
            className="rounded-md border border-white/10 text-on-surface-variant font-semibold px-5 py-2 hover:bg-surface-container transition"
          >
            Sim instantly
          </button>
        </>
      )}
      {showLive && (
        <>
          <button
            onClick={() => stream.setSpeed(stream.speed === 1 ? 2 : 1)}
            className="rounded-md border border-white/10 px-5 py-2 hover:bg-surface-container transition font-mono text-body-md"
          >
            {stream.speed}× → {stream.speed === 1 ? '2×' : '1×'}
          </button>
          <button
            onClick={stream.skip}
            className="rounded-md border border-tertiary/40 text-tertiary font-semibold px-5 py-2 hover:bg-tertiary/10 transition"
          >
            ⏭ Skip to End
          </button>
        </>
      )}
      {stream.status === 'CONNECTING' && (
        <div className="text-on-surface-variant text-body-md self-center">Connecting…</div>
      )}
      {stream.status === 'ERROR' && (
        <div className="text-error text-body-md self-center">
          Stream error — try again or use "Sim instantly".
        </div>
      )}
    </div>
  )
}

function Feed({
  events,
  matchStatus,
  streamStatus,
}: {
  events: FeedEvent[]
  matchStatus: string
  streamStatus: string
}) {
  const sorted = [...events].sort((a, b) => b.minute - a.minute || b.id - a.id)
  return (
    <div className="glass-card flex flex-col h-[600px]">
      <div className="flex justify-between items-center mb-5">
        <h3 className="text-headline-md font-display tracking-tight flex items-center gap-3">
          <span aria-hidden className="text-primary">▮</span>
          LIVE PLAY-BY-PLAY
        </h3>
        <span className="text-label-caps uppercase text-on-surface-variant">
          {streamStatus === 'LIVE' ? 'Streaming' : matchStatus === 'COMPLETED' ? 'Final' : 'Awaiting'}
        </span>
      </div>
      <div className="flex-grow overflow-y-auto pr-2 -mr-2 space-y-3">
        {sorted.length === 0 && (
          <div className="text-on-surface-variant text-body-md py-8 text-center">
            {matchStatus === 'PENDING'
              ? 'Click "Watch Live" or "Sim instantly" to start.'
              : 'No events recorded.'}
          </div>
        )}
        <AnimatePresence initial={false}>
          {sorted.map((e) => (
            <motion.div
              key={e.id}
              layout
              initial={{ opacity: 0, x: -8 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ duration: 0.2 }}
            >
              <FeedItem event={e} />
            </motion.div>
          ))}
        </AnimatePresence>
      </div>
    </div>
  )
}

function FeedItem({ event }: { event: FeedEvent }) {
  const tone = eventTone(event.type)
  const label = friendlyEventType(event.type)
  return (
    <div
      className={`flex gap-4 p-4 rounded-lg bg-white/[0.04] border-l-4 ${tone.border}`}
    >
      <span
        className={`font-display tabular-nums text-headline-md ${tone.minute} shrink-0 w-12`}
      >
        {event.minute}'
      </span>
      <div className="min-w-0">
        <p className={`font-bold text-on-surface flex items-center gap-2 ${tone.title}`}>
          <span aria-hidden>{tone.icon}</span>
          {label}
        </p>
        <p className="text-on-surface-variant text-body-md mt-1 leading-snug">
          {event.description}
        </p>
      </div>
    </div>
  )
}

function PossessionCard({
  homeName,
  awayName,
  homeShare,
}: {
  homeName: string
  awayName: string
  homeShare: number
}) {
  const home = Math.round(homeShare * 100)
  const away = 100 - home
  return (
    <div className="glass-card">
      <h3 className="text-headline-md font-display tracking-tight mb-6 flex items-center gap-3">
        <span aria-hidden className="text-primary">◐</span>
        POSSESSION
      </h3>
      <div className="relative h-12 w-full bg-surface-container-highest rounded-full overflow-hidden flex">
        <div
          className="h-full bg-gradient-to-r from-primary to-primary/60 flex items-center px-4"
          style={{ width: `${home}%` }}
        >
          {home >= 12 && (
            <span className="text-on-primary font-display text-headline-md tabular-nums">
              {home}%
            </span>
          )}
        </div>
        <div className="h-full flex-grow flex items-center justify-end px-4">
          {away >= 12 && (
            <span className="text-on-surface-variant font-display text-headline-md tabular-nums">
              {away}%
            </span>
          )}
        </div>
        <div
          className="absolute top-0 h-full w-0.5 bg-white/80 shadow-[0_0_8px_white]"
          style={{ left: `${home}%` }}
        />
      </div>
      <div className="flex justify-between mt-4">
        <span className="text-label-caps uppercase text-on-surface truncate pr-4">{homeName}</span>
        <span className="text-label-caps uppercase text-on-surface-variant truncate pl-4">
          {awayName}
        </span>
      </div>
    </div>
  )
}

function MatchMetricsCard({ stats }: { stats: ComputedStats }) {
  return (
    <div className="glass-card flex-grow">
      <h3 className="text-headline-md font-display tracking-tight mb-6">MATCH METRICS</h3>
      <div className="space-y-5">
        <StatRow
          label="Shots on Target"
          home={stats.shotsOnTargetHome}
          away={stats.shotsOnTargetAway}
        />
        <StatRow
          label="Shots off Target"
          home={stats.shotsOffTargetHome}
          away={stats.shotsOffTargetAway}
        />
        <StatRow label="Goals" home={stats.goalsHome} away={stats.goalsAway} />
        <StatRow
          label="Yellow Cards"
          home={stats.yellowsHome}
          away={stats.yellowsAway}
          tone="muted"
        />
      </div>
    </div>
  )
}

function StatRow({
  label,
  home,
  away,
  tone = 'primary',
}: {
  label: string
  home: number
  away: number
  tone?: 'primary' | 'muted'
}) {
  const homeWeight = Math.max(home, 0.001)
  const awayWeight = Math.max(away, 0.001)
  const homeColor = tone === 'muted' ? 'bg-tertiary/60' : 'bg-primary'
  return (
    <div>
      <div className="flex justify-between text-label-caps uppercase tracking-widest mb-2">
        <span className="text-on-surface-variant">{label}</span>
        <span className="font-display tabular-nums text-on-surface">
          {home} / {away}
        </span>
      </div>
      <div className="flex gap-1 h-1.5">
        <div
          className={`${homeColor} rounded-full transition-all`}
          style={{ flexGrow: homeWeight }}
        />
        <div
          className="bg-surface-container-highest rounded-full transition-all"
          style={{ flexGrow: awayWeight }}
        />
      </div>
    </div>
  )
}

// ---------- helpers ----------

type ComputedStats = {
  shotsOnTargetHome: number
  shotsOnTargetAway: number
  shotsOffTargetHome: number
  shotsOffTargetAway: number
  goalsHome: number
  goalsAway: number
  yellowsHome: number
  yellowsAway: number
  possessionHome: number
}

function computeStats(
  events: FeedEvent[],
  homeId: number | null,
  awayId: number | null,
): ComputedStats {
  let goalsHome = 0,
    goalsAway = 0,
    savesHome = 0,
    savesAway = 0,
    offHome = 0,
    offAway = 0,
    yellowsHome = 0,
    yellowsAway = 0
  for (const e of events) {
    const isHome = e.teamId != null && e.teamId === homeId
    const isAway = e.teamId != null && e.teamId === awayId
    switch (e.type) {
      case 'GOAL':
      case 'PENALTY_GOAL':
        if (isHome) goalsHome++
        else if (isAway) goalsAway++
        break
      case 'SAVE':
        // SAVE event is tagged with the defending team; the OTHER team shot on target
        if (isHome) savesAway++
        else if (isAway) savesHome++
        break
      case 'SHOT_OFF_TARGET':
        if (isHome) offHome++
        else if (isAway) offAway++
        break
      case 'YELLOW':
        if (isHome) yellowsHome++
        else if (isAway) yellowsAway++
        break
    }
  }
  const shotsOnTargetHome = goalsHome + savesHome
  const shotsOnTargetAway = goalsAway + savesAway
  const totalShots =
    shotsOnTargetHome + shotsOnTargetAway + offHome + offAway
  // Possession proxy: if any shots, use shot share; otherwise default 50/50.
  const possessionHome =
    totalShots === 0
      ? 0.5
      : (shotsOnTargetHome + offHome) / totalShots
  return {
    shotsOnTargetHome,
    shotsOnTargetAway,
    shotsOffTargetHome: offHome,
    shotsOffTargetAway: offAway,
    goalsHome,
    goalsAway,
    yellowsHome,
    yellowsAway,
    possessionHome: Math.max(0.1, Math.min(0.9, possessionHome)),
  }
}

function eventTone(type: string): {
  border: string
  minute: string
  title: string
  icon: string
} {
  switch (type) {
    case 'GOAL':
    case 'PENALTY_GOAL':
      return {
        border: 'border-l-primary',
        minute: 'text-primary',
        title: 'text-primary',
        icon: '⚽',
      }
    case 'YELLOW':
      return {
        border: 'border-l-tertiary',
        minute: 'text-tertiary',
        title: 'text-tertiary',
        icon: '🟨',
      }
    case 'RED':
      return {
        border: 'border-l-error',
        minute: 'text-error',
        title: 'text-error',
        icon: '🟥',
      }
    case 'SUB':
      return {
        border: 'border-l-secondary',
        minute: 'text-secondary',
        title: 'text-on-surface',
        icon: '⇄',
      }
    case 'SAVE':
      return {
        border: 'border-l-white/30',
        minute: 'text-on-surface',
        title: 'text-on-surface',
        icon: '🧤',
      }
    case 'EXTRA_TIME':
    case 'PENALTY_SHOOTOUT_START':
    case 'PENALTY_SHOOTOUT_END':
      return {
        border: 'border-l-tertiary',
        minute: 'text-tertiary',
        title: 'text-tertiary',
        icon: '⏱',
      }
    case 'PENALTY_MISS':
      return {
        border: 'border-l-error/60',
        minute: 'text-on-surface-variant',
        title: 'text-on-surface',
        icon: '✕',
      }
    case 'KICKOFF':
    case 'HALFTIME':
    case 'FULLTIME':
      return {
        border: 'border-l-white/10',
        minute: 'text-on-surface-variant',
        title: 'text-on-surface-variant',
        icon: '·',
      }
    default:
      return {
        border: 'border-l-white/10',
        minute: 'text-on-surface-variant',
        title: 'text-on-surface',
        icon: '·',
      }
  }
}

function friendlyEventType(type: string): string {
  switch (type) {
    case 'GOAL':
      return 'GOAL'
    case 'PENALTY_GOAL':
      return 'PENALTY GOAL'
    case 'PENALTY_MISS':
      return 'PENALTY MISS'
    case 'PENALTY_SHOOTOUT_START':
      return 'SHOOTOUT BEGINS'
    case 'PENALTY_SHOOTOUT_END':
      return 'SHOOTOUT DECIDED'
    case 'EXTRA_TIME':
      return 'EXTRA TIME'
    case 'SHOT_OFF_TARGET':
      return 'SHOT OFF TARGET'
    case 'SAVE':
      return 'SAVE'
    case 'YELLOW':
      return 'YELLOW CARD'
    case 'RED':
      return 'RED CARD'
    case 'SUB':
      return 'SUBSTITUTION'
    case 'KICKOFF':
      return 'KICK-OFF'
    case 'HALFTIME':
      return 'HALF-TIME'
    case 'FULLTIME':
      return 'FULL-TIME'
    default:
      return type
  }
}

function computeStatusLabel(matchStatus: string, streamStatus: string, minute: number): string {
  if (streamStatus === 'LIVE') return `LIVE ${minute}'`
  if (streamStatus === 'FINISHED') return 'FULL TIME'
  if (matchStatus === 'COMPLETED') return 'FULL TIME'
  if (matchStatus === 'LIVE') return `LIVE ${minute}'`
  return 'KICK-OFF PENDING'
}

function statusVariant(matchStatus: string, streamStatus: string): 'live' | 'final' | 'pending' {
  if (streamStatus === 'LIVE') return 'live'
  if (streamStatus === 'FINISHED' || matchStatus === 'COMPLETED') return 'final'
  if (matchStatus === 'LIVE') return 'live'
  return 'pending'
}
