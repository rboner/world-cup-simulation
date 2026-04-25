import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'

export function TeamProfile() {
  const { id } = useParams<{ id: string }>()
  const teamId = Number(id)
  const { data, isLoading } = useQuery({
    queryKey: ['team', teamId],
    queryFn: () => api.team(teamId),
    enabled: !!teamId,
  })

  if (isLoading || !data) return <div>Loading…</div>

  return (
    <div className="space-y-6">
      <div>
        <div className="text-label-caps uppercase text-on-surface-variant">{data.confederation}</div>
        <div className="text-display-hero font-display">
          {data.flagEmoji} {data.name}
        </div>
      </div>
      <div className="glass-card">
        <div className="text-label-caps uppercase text-on-surface-variant">Rating</div>
        <div className="text-stat-value font-display">{data.rating?.toFixed(0) ?? '—'}</div>
      </div>
      <div className="text-on-surface-variant text-body-md">
        Squad list coming in Plan 10 — once we hook up `/api/teams/{`{id}`}/squad`.
      </div>
    </div>
  )
}
