import { useQuery } from '@tanstack/react-query'
import { api } from '../api/client'

export function Groups() {
  const { data, isLoading } = useQuery({ queryKey: ['groups'], queryFn: api.groups })
  if (isLoading) return <div>Loading…</div>
  if (!data) return null

  return (
    <div className="grid grid-cols-2 lg:grid-cols-3 gap-4">
      {data.map((g) => (
        <div key={g.id} className="glass-card">
          <div className="text-label-caps uppercase text-on-surface-variant">Group {g.name}</div>
          <table className="w-full text-body-md mt-2">
            <thead className="text-label-caps text-on-surface-variant">
              <tr>
                <th className="text-left">Team</th>
                <th>P</th>
                <th>GD</th>
                <th>Pts</th>
              </tr>
            </thead>
            <tbody>
              {g.standings.map((row) => (
                <tr key={row.teamId} className="border-t border-white/5">
                  <td className="py-1">{row.teamCode}</td>
                  <td className="text-center">{row.played}</td>
                  <td className="text-center">{row.goalDiff}</td>
                  <td className="text-center font-semibold text-primary">{row.points}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ))}
    </div>
  )
}
