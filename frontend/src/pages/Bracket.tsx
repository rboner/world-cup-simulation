import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { api, type Match } from '../api/client'

const ROUND_LABELS: { label: string; key: keyof RoundsBag }[] = [
  { label: 'Round of 32', key: 'r32' },
  { label: 'Round of 16', key: 'r16' },
  { label: 'Quarter-finals', key: 'qf' },
  { label: 'Semi-finals', key: 'sf' },
  { label: 'Final', key: 'finalAsList' },
]

type RoundsBag = {
  r32: Match[]
  r16: Match[]
  qf: Match[]
  sf: Match[]
  finalAsList: Match[]
}

export function Bracket() {
  const { data, isLoading } = useQuery({
    queryKey: ['bracket'],
    queryFn: api.bracket,
    refetchInterval: 2000,
  })

  if (isLoading) return <div>Loading bracket…</div>
  if (!data) return null

  const empty =
    data.r32.length === 0 &&
    data.r16.length === 0 &&
    data.qf.length === 0 &&
    data.sf.length === 0 &&
    !data.finalMatch

  if (empty) {
    return (
      <div className="glass-card text-on-surface-variant">
        Bracket isn't drawn yet — finish the group stage to populate it.
      </div>
    )
  }

  const rounds: RoundsBag = {
    r32: data.r32,
    r16: data.r16,
    qf: data.qf,
    sf: data.sf,
    finalAsList: data.finalMatch ? [data.finalMatch] : [],
  }

  return (
    <div className="space-y-8">
      <div className="text-display-hero font-display tracking-tight">Tournament Bracket</div>

      <motion.div
        className="grid grid-cols-5 gap-4 overflow-x-auto"
        initial="hidden"
        animate="visible"
        transition={{ staggerChildren: 0.04 }}
        variants={{}}
      >
        {ROUND_LABELS.map(({ label, key }) => (
          <motion.div
            key={key}
            variants={{
              hidden: { opacity: 0, y: 6 },
              visible: { opacity: 1, y: 0 },
            }}
            transition={{ duration: 0.3 }}
            className="space-y-3"
          >
            <div className="text-label-caps uppercase text-on-surface-variant">{label}</div>
            <div className="space-y-3">
              {rounds[key].map((m) => (
                <BracketCard key={m.id} match={m} />
              ))}
            </div>
          </motion.div>
        ))}
      </motion.div>

      {data.thirdPlaceMatch && (
        <motion.div
          initial={{ opacity: 0, y: 6 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.3, delay: 0.2 }}
          className="max-w-sm"
        >
          <div className="text-label-caps uppercase text-on-surface-variant mb-2">
            Third-place play-off
          </div>
          <BracketCard match={data.thirdPlaceMatch} />
        </motion.div>
      )}
    </div>
  )
}

function BracketCard({ match }: { match: Match }) {
  const homeLabel = match.homeCode ?? match.homeSource ?? '—'
  const awayLabel = match.awayCode ?? match.awaySource ?? '—'
  const homeWins =
    match.homeScore != null && match.awayScore != null && match.homeScore > match.awayScore
  const awayWins =
    match.homeScore != null && match.awayScore != null && match.awayScore > match.homeScore
  const isLive = match.status === 'LIVE'
  const isCompleted = match.status === 'COMPLETED'

  return (
    <Link
      to={`/match/${match.id}`}
      className="block glass-card !p-3 !rounded-md hover:border-primary/40 transition"
    >
      <div className="flex items-center justify-between mb-1">
        <span className="text-label-caps uppercase text-on-surface-variant text-[10px]">
          M{match.id}
        </span>
        {isLive && <span className="live-badge">live</span>}
      </div>
      <Row label={homeLabel} score={match.homeScore} winning={homeWins} />
      <Row label={awayLabel} score={match.awayScore} winning={awayWins} />
      {!isCompleted && !isLive && (
        <div className="text-[10px] text-on-surface-variant uppercase tracking-wide mt-1">
          Pending
        </div>
      )}
    </Link>
  )
}

function Row({ label, score, winning }: { label: string; score: number | null; winning: boolean }) {
  return (
    <div
      className={[
        'flex justify-between items-center py-1 text-body-md',
        winning ? 'text-primary font-semibold' : 'text-on-surface',
      ].join(' ')}
    >
      <span className="truncate pr-2">{label}</span>
      <span className="font-display tabular-nums">{score ?? '-'}</span>
    </div>
  )
}
