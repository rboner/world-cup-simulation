import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { api, type Group, type GroupStandingRow } from '../api/client'

export function Groups() {
  const { data, isLoading } = useQuery({
    queryKey: ['groups'],
    queryFn: api.groups,
    refetchInterval: 2000,
  })

  if (isLoading) return <div>Loading…</div>
  if (!data) return null

  return (
    <div className="space-y-8">
      <div>
        <div className="text-label-caps uppercase text-on-surface-variant">Standings</div>
        <div className="text-display-hero font-display tracking-tight">Group Stage</div>
      </div>

      <motion.div
        className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5"
        initial="hidden"
        animate="visible"
        transition={{ staggerChildren: 0.03 }}
        variants={{}}
      >
        {data.map((g) => (
          <motion.div
            key={g.id}
            variants={{
              hidden: { opacity: 0, y: 6 },
              visible: { opacity: 1, y: 0 },
            }}
            transition={{ duration: 0.25 }}
          >
            <GroupCard group={g} />
          </motion.div>
        ))}
      </motion.div>

      <Legend />
    </div>
  )
}

function GroupCard({ group }: { group: Group }) {
  return (
    <div className="glass-card">
      <div className="flex items-baseline gap-3 mb-4">
        <div className="text-display-hero font-display leading-none">{group.name}</div>
        <div className="text-label-caps uppercase text-on-surface-variant">Group</div>
      </div>
      <table className="w-full text-body-md">
        <thead className="text-label-caps uppercase text-on-surface-variant">
          <tr>
            <th className="text-left pb-2">Team</th>
            <th className="text-center pb-2 w-7">P</th>
            <th className="text-center pb-2 w-7">W</th>
            <th className="text-center pb-2 w-7">D</th>
            <th className="text-center pb-2 w-7">L</th>
            <th className="text-center pb-2 w-9">GD</th>
            <th className="text-center pb-2 w-9">Pts</th>
          </tr>
        </thead>
        <tbody>
          {group.standings.map((row, idx) => (
            <StandingsRow key={row.teamId} row={row} position={idx + 1} />
          ))}
        </tbody>
      </table>
    </div>
  )
}

function StandingsRow({ row, position }: { row: GroupStandingRow; position: number }) {
  const positionColor =
    position <= 2
      ? 'text-primary'
      : position === 3
        ? 'text-tertiary'
        : 'text-on-surface-variant'

  return (
    <tr className="border-t border-white/5">
      <td className="py-2">
        <Link
          to={`/teams/${row.teamId}`}
          className="flex items-center gap-2 hover:text-primary transition"
        >
          <span className={`text-label-caps tabular-nums ${positionColor}`}>
            {position}
          </span>
          <span className="font-semibold tracking-wide">{row.teamCode}</span>
        </Link>
      </td>
      <td className="text-center tabular-nums">{row.played}</td>
      <td className="text-center tabular-nums">{row.won}</td>
      <td className="text-center tabular-nums">{row.drawn}</td>
      <td className="text-center tabular-nums">{row.lost}</td>
      <td
        className={[
          'text-center tabular-nums',
          row.goalDiff > 0 ? 'text-primary/80' : row.goalDiff < 0 ? 'text-error/80' : '',
        ].join(' ')}
      >
        {row.goalDiff > 0 ? `+${row.goalDiff}` : row.goalDiff}
      </td>
      <td className="text-center font-display tabular-nums text-headline-md">
        {row.points}
      </td>
    </tr>
  )
}

function Legend() {
  return (
    <div className="flex flex-wrap gap-6 text-body-md text-on-surface-variant">
      <Item color="bg-primary" label="Top 2 — qualifies for Round of 32" />
      <Item color="bg-tertiary" label="3rd — best-eight playoff" />
      <Item color="bg-on-surface-variant" label="4th — eliminated" />
    </div>
  )
}

function Item({ color, label }: { color: string; label: string }) {
  return (
    <div className="flex items-center gap-2">
      <span className={`inline-block w-2 h-2 rounded-full ${color}`} />
      <span>{label}</span>
    </div>
  )
}
