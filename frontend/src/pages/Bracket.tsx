import { useQuery } from '@tanstack/react-query'
import { api, type Match } from '../api/client'

export function Bracket() {
  const { data, isLoading } = useQuery({ queryKey: ['bracket'], queryFn: api.bracket })

  if (isLoading) return <div>Loading bracket…</div>
  if (!data) return null

  const rounds: { label: string; matches: Match[] }[] = [
    { label: 'Round of 32', matches: data.r32 },
    { label: 'Round of 16', matches: data.r16 },
    { label: 'Quarter-finals', matches: data.qf },
    { label: 'Semi-finals', matches: data.sf },
    { label: 'Final', matches: data.finalMatch ? [data.finalMatch] : [] },
  ]

  if (rounds.every((r) => r.matches.length === 0)) {
    return (
      <div className="glass-card text-on-surface-variant">
        Bracket isn't drawn yet — finish the group stage to populate it.
      </div>
    )
  }

  return (
    <div className="grid grid-cols-5 gap-4">
      {rounds.map((round) => (
        <div key={round.label} className="space-y-3">
          <div className="text-label-caps uppercase text-on-surface-variant">{round.label}</div>
          {round.matches.map((m) => (
            <BracketCard key={m.id} m={m} />
          ))}
        </div>
      ))}
    </div>
  )
}

function BracketCard({ m }: { m: Match }) {
  const home = m.homeCode ?? m.homeSource ?? '?'
  const away = m.awayCode ?? m.awaySource ?? '?'
  return (
    <div className="glass-card !p-3 !rounded-md text-body-md">
      <Row label={home} score={m.homeScore} winning={(m.homeScore ?? 0) > (m.awayScore ?? -1)} />
      <Row label={away} score={m.awayScore} winning={(m.awayScore ?? 0) > (m.homeScore ?? -1)} />
    </div>
  )
}

function Row({ label, score, winning }: { label: string; score: number | null; winning: boolean }) {
  return (
    <div className={`flex justify-between items-center py-1 ${winning ? 'text-primary font-semibold' : ''}`}>
      <span className="truncate">{label}</span>
      <span className="font-display">{score ?? '-'}</span>
    </div>
  )
}
