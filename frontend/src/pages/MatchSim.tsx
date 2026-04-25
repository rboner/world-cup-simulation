import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'

export function MatchSim() {
  const { id } = useParams<{ id: string }>()
  const matchId = Number(id)
  const { data, isLoading } = useQuery({
    queryKey: ['match', matchId],
    queryFn: () => api.match(matchId),
    enabled: !!matchId,
  })

  if (isLoading || !data) return <div>Loading…</div>
  const { match, events } = data

  return (
    <div className="space-y-6">
      <div className="glass-card flex items-center justify-between">
        <Side code={match.homeCode} score={match.homeScore} />
        <div className="text-label-caps uppercase text-on-surface-variant">{match.status}</div>
        <Side code={match.awayCode} score={match.awayScore} reverse />
      </div>

      <div className="glass-card">
        <div className="text-label-caps uppercase text-on-surface-variant mb-3">Timeline</div>
        <ul className="space-y-2 text-body-md">
          {events.length === 0 && (
            <li className="text-on-surface-variant">No events yet — match hasn't started.</li>
          )}
          {events.map((e) => (
            <li key={e.id} className="flex gap-3 items-start">
              <span className="font-display text-primary w-12">{e.minute}'</span>
              <span className="text-label-caps uppercase text-on-surface-variant w-24">{e.type}</span>
              <span className="flex-1">{e.description}</span>
            </li>
          ))}
        </ul>
      </div>
    </div>
  )
}

function Side({ code, score, reverse }: { code: string | null; score: number | null; reverse?: boolean }) {
  return (
    <div className={`flex items-center gap-4 ${reverse ? 'flex-row-reverse text-right' : ''}`}>
      <div className="text-stat-value font-display">{code ?? '?'}</div>
      <div className="text-display-hero font-display text-primary">{score ?? '-'}</div>
    </div>
  )
}
