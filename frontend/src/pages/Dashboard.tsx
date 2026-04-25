import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'

export function Dashboard() {
  const { data, isLoading, error } = useQuery({ queryKey: ['tournament'], queryFn: api.tournament })

  if (isLoading) return <div className="text-body-md">Loading…</div>
  if (error) return <div className="text-error">Failed to load tournament: {String(error)}</div>
  if (!data) return null

  return (
    <div className="space-y-6">
      <div>
        <div className="text-label-caps uppercase text-on-surface-variant">Tournament</div>
        <div className="text-display-hero font-display">{data.name}</div>
      </div>

      <div className="grid grid-cols-3 gap-4">
        <Stat label="Stage" value={data.stage} />
        <Stat label="Played" value={String(data.matchesPlayed)} />
        <Stat label="Remaining" value={String(data.matchesRemaining)} />
      </div>

      {data.championTeamName && (
        <div className="glass-card border-tertiary/40 bg-tertiary/10">
          <div className="text-label-caps uppercase text-tertiary">Champion</div>
          <div className="text-display-hero font-display text-tertiary">
            {data.championTeamName}
          </div>
        </div>
      )}

      <p className="text-on-surface-variant text-body-md">
        Use the sidebar controls to advance the tournament. Bracket and group standings update live.
      </p>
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
