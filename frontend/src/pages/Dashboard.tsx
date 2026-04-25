import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { api, type Tournament } from '../api/client'

const STAGES: Tournament['stage'][] = ['SETUP', 'GROUP', 'R32', 'R16', 'QF', 'SF', 'FINAL', 'COMPLETE']

export function Dashboard() {
  const tournamentQ = useQuery({
    queryKey: ['tournament'],
    queryFn: api.tournament,
    refetchInterval: 2000,
  })
  const dashQ = useQuery({
    queryKey: ['dashboard'],
    queryFn: api.dashboard,
    refetchInterval: 2000,
  })
  const nextMatchQ = useQuery({
    queryKey: ['match', dashQ.data?.nextMatchId],
    queryFn: () => api.match(dashQ.data!.nextMatchId!),
    enabled: !!dashQ.data?.nextMatchId,
  })

  if (tournamentQ.isLoading || dashQ.isLoading) return <div>Loading…</div>
  const t = tournamentQ.data
  const d = dashQ.data
  if (!t || !d) return null

  const item = {
    hidden: { opacity: 0, y: 8 },
    visible: { opacity: 1, y: 0 },
  }

  return (
    <motion.div
      className="space-y-8"
      initial="hidden"
      animate="visible"
      transition={{ staggerChildren: 0.05 }}
      variants={{}}
    >
      <motion.div variants={item} transition={{ duration: 0.3 }}>
        <div className="text-label-caps uppercase text-on-surface-variant">{t.name}</div>
        <div className="text-display-hero font-display tracking-tight">World Cup 2026</div>
      </motion.div>

      <motion.div variants={item} transition={{ duration: 0.3 }}>
        <StageProgress current={t.stage} />
      </motion.div>

      {t.championTeamName && (
        <motion.div
          variants={item}
          transition={{ duration: 0.4 }}
          className="rounded-xl border border-tertiary/30 bg-gradient-to-br from-tertiary/15 via-surface-container to-surface-container p-8"
        >
          <div className="text-label-caps uppercase text-tertiary">🏆 Champion</div>
          <div className="text-display-hero font-display text-tertiary">
            {t.championTeamName}
          </div>
        </motion.div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <motion.div variants={item} transition={{ duration: 0.3 }} className="glass-card">
          <div className="text-label-caps uppercase text-on-surface-variant mb-4">Top scorers</div>
          {d.topScorers.length === 0 ? (
            <div className="text-on-surface-variant">No goals yet — sim some matches.</div>
          ) : (
            <ol className="space-y-2">
              {d.topScorers.map((s, idx) => (
                <li key={s.playerId} className="flex items-center gap-3">
                  <span className="text-label-caps text-on-surface-variant w-6 text-right">
                    {idx + 1}
                  </span>
                  <span className="flex-1 truncate">{s.playerName}</span>
                  <span className="text-label-caps text-on-surface-variant">{s.teamCode}</span>
                  <span className="font-display text-headline-md text-primary w-12 text-right">
                    {s.goals}
                  </span>
                </li>
              ))}
            </ol>
          )}
        </motion.div>

        <motion.div variants={item} transition={{ duration: 0.3 }} className="glass-card">
          <div className="text-label-caps uppercase text-on-surface-variant mb-4">Next match</div>
          {!d.nextMatchId || !nextMatchQ.data ? (
            <div className="text-on-surface-variant">
              {t.stage === 'COMPLETE' ? 'Tournament complete.' : 'No matches pending.'}
            </div>
          ) : (
            <Link to={`/match/${d.nextMatchId}`} className="block hover:opacity-90 transition">
              <div className="flex items-center justify-between">
                <Side
                  code={nextMatchQ.data.match.homeCode}
                  name={nextMatchQ.data.match.homeName}
                />
                <span className="text-label-caps uppercase text-on-surface-variant px-3">
                  vs
                </span>
                <Side
                  code={nextMatchQ.data.match.awayCode}
                  name={nextMatchQ.data.match.awayName}
                  reverse
                />
              </div>
              <div className="text-label-caps uppercase text-on-surface-variant mt-3 text-center">
                {nextMatchQ.data.match.stage}
                {nextMatchQ.data.match.matchday && ` • Matchday ${nextMatchQ.data.match.matchday}`}
              </div>
            </Link>
          )}
        </motion.div>
      </div>

      <motion.div
        variants={item}
        transition={{ duration: 0.3 }}
        className="grid grid-cols-3 gap-4"
      >
        <Stat label="Stage" value={t.stage} />
        <Stat label="Matches Played" value={String(t.matchesPlayed)} />
        <Stat label="Remaining" value={String(t.matchesRemaining)} />
      </motion.div>
    </motion.div>
  )
}

function StageProgress({ current }: { current: Tournament['stage'] }) {
  const currentIdx = STAGES.indexOf(current)
  return (
    <div className="flex gap-1.5">
      {STAGES.map((s, idx) => (
        <div
          key={s}
          className={[
            'flex-1 px-3 py-1.5 rounded-md text-label-caps uppercase text-center transition-all',
            idx < currentIdx
              ? 'bg-primary/20 text-primary'
              : idx === currentIdx
                ? 'bg-primary text-on-primary font-semibold'
                : 'bg-surface-container text-on-surface-variant',
          ].join(' ')}
        >
          {s}
        </div>
      ))}
    </div>
  )
}

function Side({ code, name, reverse }: { code: string | null; name: string | null; reverse?: boolean }) {
  return (
    <div className={`flex items-center gap-3 ${reverse ? 'flex-row-reverse text-right' : ''}`}>
      <div className="text-stat-value font-display">{code ?? '?'}</div>
      <div className="text-body-md text-on-surface-variant truncate">{name ?? '-'}</div>
    </div>
  )
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="glass-card">
      <div className="text-label-caps uppercase text-on-surface-variant">{label}</div>
      <div className="text-stat-value font-display">{value}</div>
    </div>
  )
}
