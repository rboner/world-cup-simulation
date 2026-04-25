import { useParams } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { motion, AnimatePresence } from 'framer-motion'
import { api } from '../api/client'
import { useMatchStream } from '../hooks/useMatchStream'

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

  const stream = useMatchStream(data?.match.homeTeamId ?? null, data?.match.awayTeamId ?? null)

  if (isLoading || !data) return <div>Loading…</div>
  const { match } = data
  const isStreaming = stream.status !== 'IDLE'

  const events =
    isStreaming && stream.events.length > 0
      ? stream.events.map((e, idx) => ({
          id: -idx - 1,
          minute: e.minute,
          type: e.type,
          primaryPlayerId: e.primaryPlayerId,
          primaryPlayerName: null as string | null,
          secondaryPlayerId: e.secondaryPlayerId,
          secondaryPlayerName: null as string | null,
          teamId: e.teamId,
          description: e.description,
        }))
      : data.events

  const homeScore = isStreaming ? stream.homeScore : match.homeScore ?? 0
  const awayScore = isStreaming ? stream.awayScore : match.awayScore ?? 0

  const startWatching = () => {
    stream.start(matchId)
    setTimeout(() => {
      refetch()
      qc.invalidateQueries({ queryKey: ['tournament'] })
    }, 200)
  }

  return (
    <div className="space-y-6">
      <div className="sticky top-0 -mx-8 px-8 py-6 bg-surface-container/80 backdrop-blur-xl border-b border-white/5 z-10">
        <div className="flex items-center justify-between gap-4">
          <Side code={match.homeCode} name={match.homeName} score={homeScore} />
          <div className="text-center min-w-[140px]">
            <div className="text-label-caps uppercase text-on-surface-variant">
              {match.stage}{match.matchday != null && ` · MD${match.matchday}`}
            </div>
            <div className="text-stat-value font-display tabular-nums">
              {isStreaming ? stream.minute : match.status === 'COMPLETED' ? 90 : 0}'
            </div>
            {stream.status === 'LIVE' && <div className="live-badge mt-1">live · {stream.speed}×</div>}
            {stream.status === 'FINISHED' && (
              <div className="text-label-caps uppercase text-primary mt-1">finished</div>
            )}
            {match.status === 'COMPLETED' && stream.status === 'IDLE' && (
              <div className="text-label-caps uppercase text-on-surface-variant mt-1">full-time</div>
            )}
          </div>
          <Side code={match.awayCode} name={match.awayName} score={awayScore} reverse />
        </div>
      </div>

      <div className="flex flex-wrap gap-3">
        {match.status === 'PENDING' && stream.status === 'IDLE' && (
          <>
            <button
              onClick={startWatching}
              className="rounded-md bg-primary text-on-primary font-semibold px-4 py-2 hover:bg-primary/90"
            >
              ▶ Watch Live
            </button>
            <button
              onClick={async () => {
                await api.simInstant(matchId)
                refetch()
                qc.invalidateQueries()
              }}
              className="rounded-md border border-white/10 px-4 py-2 hover:bg-surface-container text-on-surface-variant"
            >
              Sim instantly
            </button>
          </>
        )}
        {stream.status === 'LIVE' && (
          <>
            <button
              onClick={() => stream.setSpeed(stream.speed === 1 ? 2 : 1)}
              className="rounded-md border border-white/10 px-4 py-2 hover:bg-surface-container"
            >
              {stream.speed}× — switch to {stream.speed === 1 ? '2×' : '1×'}
            </button>
            <button
              onClick={stream.skip}
              className="rounded-md border border-tertiary/40 text-tertiary px-4 py-2 hover:bg-tertiary/10"
            >
              ⏭ Skip to End
            </button>
          </>
        )}
        {stream.status === 'CONNECTING' && (
          <div className="text-on-surface-variant text-body-md">Connecting to live stream…</div>
        )}
        {stream.status === 'ERROR' && (
          <div className="text-error text-body-md">Stream error — try again or use "Sim instantly".</div>
        )}
      </div>

      <div className="glass-card">
        <div className="text-label-caps uppercase text-on-surface-variant mb-3">Match Timeline</div>
        <ul className="space-y-2 text-body-md">
          {events.length === 0 && (
            <li className="text-on-surface-variant">
              {match.status === 'PENDING'
                ? 'Click "Watch Live" or "Sim instantly" to start.'
                : 'No events.'}
            </li>
          )}
          <AnimatePresence initial={false}>
            {events.map((e) => (
              <motion.li
                key={e.id}
                layout
                initial={{ opacity: 0, x: -8 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ duration: 0.2 }}
                className="flex gap-3 items-start border-l-2 pl-3 py-1"
                style={{
                  borderColor:
                    e.type === 'GOAL'
                      ? 'rgb(0 255 65)'
                      : e.type === 'YELLOW'
                        ? 'rgb(255 215 0)'
                        : e.type === 'RED'
                          ? 'rgb(255 100 100)'
                          : 'rgba(255, 255, 255, 0.1)',
                }}
              >
                <span className="font-display text-primary tabular-nums w-12">{e.minute}'</span>
                <span className="text-label-caps uppercase text-on-surface-variant w-28 truncate">
                  {e.type}
                </span>
                <span className="flex-1">{e.description}</span>
              </motion.li>
            ))}
          </AnimatePresence>
        </ul>
      </div>
    </div>
  )
}

function Side({
  code,
  name,
  score,
  reverse,
}: {
  code: string | null
  name: string | null
  score: number
  reverse?: boolean
}) {
  return (
    <div className={`flex items-center gap-4 flex-1 ${reverse ? 'flex-row-reverse text-right' : ''}`}>
      <div className="text-display-hero font-display">{code ?? '?'}</div>
      <div className="flex flex-col">
        <div className="text-body-md text-on-surface-variant truncate">{name ?? '-'}</div>
        <div className="text-stat-value font-display text-primary">{score}</div>
      </div>
    </div>
  )
}
