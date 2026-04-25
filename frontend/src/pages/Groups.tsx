import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { useMemo } from 'react'
import { api, type Group, type GroupStandingRow } from '../api/client'

export function Groups() {
  const { data, isLoading } = useQuery({
    queryKey: ['groups'],
    queryFn: api.groups,
    refetchInterval: 2000,
  })

  const advancingThirdIds = useMemo(() => computeBestThirds(data ?? []), [data])

  if (isLoading) return <div>Loading…</div>
  if (!data) return null

  return (
    <div className="space-y-10">
      <header className="flex flex-col md:flex-row md:items-end md:justify-between gap-6">
        <div>
          <h1 className="text-display-hero font-display tracking-tight uppercase leading-none">
            Group Standings
          </h1>
          <div className="mt-3 flex items-center gap-4">
            <span className="px-3 py-1 border border-primary/60 text-primary text-label-caps uppercase rounded">
              Phase 1: Groups
            </span>
            <span className="text-on-surface-variant text-label-caps uppercase">
              Live simulation
            </span>
          </div>
        </div>
      </header>

      <motion.div
        className="grid grid-cols-1 xl:grid-cols-2 2xl:grid-cols-3 gap-6"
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
            <GroupCard group={g} advancingThirdIds={advancingThirdIds} />
          </motion.div>
        ))}
      </motion.div>

      <Legend />
    </div>
  )
}

function computeBestThirds(groups: Group[]): Set<number> {
  // Top 8 of the 12 third-placed teams advance, ranked by points → GD → GF.
  const thirds = groups
    .map((g) => g.standings[2])
    .filter((row): row is GroupStandingRow => Boolean(row))
    .slice()
    .sort((a, b) => {
      if (b.points !== a.points) return b.points - a.points
      if (b.goalDiff !== a.goalDiff) return b.goalDiff - a.goalDiff
      return b.goalsFor - a.goalsFor
    })
  return new Set(thirds.slice(0, 8).map((r) => r.teamId))
}

function GroupCard({
  group,
  advancingThirdIds,
}: {
  group: Group
  advancingThirdIds: Set<number>
}) {
  return (
    <div className="glass-card !p-0 overflow-hidden flex flex-col">
      <div className="bg-white/5 px-6 py-4 flex justify-between items-center border-b border-white/10">
        <h3 className="text-headline-md font-display tracking-tight">GROUP {group.name}</h3>
        <span className="text-label-caps uppercase text-on-surface-variant">
          Qualified: 2 + Best 3rd
        </span>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse table-fixed">
          <thead>
            <tr className="text-[10px] font-bold tracking-[0.1em] uppercase text-on-surface-variant border-b border-white/5">
              <th className="pl-4 pr-2 py-3 w-9">Pos</th>
              <th className="pl-2 pr-1 py-3">Team</th>
              <th className="px-0.5 py-3 text-center w-6">P</th>
              <th className="px-0.5 py-3 text-center w-6">W</th>
              <th className="px-0.5 py-3 text-center w-6">D</th>
              <th className="px-0.5 py-3 text-center w-6">L</th>
              <th className="px-0.5 py-3 text-center w-6">GF</th>
              <th className="px-0.5 py-3 text-center w-6">GA</th>
              <th className="px-0.5 py-3 text-center w-8">GD</th>
              <th className="pl-1 pr-4 py-3 text-right w-10">Pts</th>
            </tr>
          </thead>
          <tbody className="font-display tracking-tight">
            {group.standings.map((row, idx) => (
              <StandingsRow
                key={row.teamId}
                row={row}
                position={idx + 1}
                advancingThirdIds={advancingThirdIds}
              />
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}

function StandingsRow({
  row,
  position,
  advancingThirdIds,
}: {
  row: GroupStandingRow
  position: number
  advancingThirdIds: Set<number>
}) {
  const qualifies = position <= 2
  const bestThird = position === 3 && advancingThirdIds.has(row.teamId)
  const eliminated = !qualifies && !bestThird

  const rowClasses = [
    'border-b border-white/5 last:border-b-0 transition-colors',
    qualifies && 'bg-primary/[0.06] border-l-4 border-l-primary',
    bestThird && 'bg-tertiary/[0.05] border-l-4 border-l-tertiary',
    eliminated && 'opacity-60',
  ]
    .filter(Boolean)
    .join(' ')

  const posColor = qualifies
    ? 'text-primary'
    : bestThird
      ? 'text-tertiary'
      : 'text-on-surface-variant'

  const ptsColor = qualifies
    ? 'text-primary'
    : bestThird
      ? 'text-tertiary'
      : 'text-on-surface'

  const gdColor =
    row.goalDiff > 0 ? 'text-primary/90' : row.goalDiff < 0 ? 'text-error/90' : 'text-on-surface-variant'

  return (
    <tr className={rowClasses}>
      <td className={`pl-4 pr-2 py-3 font-bold tabular-nums text-body-md ${posColor}`}>
        {position}
      </td>
      <td className="pl-2 pr-1 py-3">
        <Link
          to={`/teams/${row.teamId}`}
          className="flex items-center gap-2 hover:text-primary transition min-w-0"
        >
          <span
            aria-hidden
            className="inline-flex items-center justify-center w-6 h-4 rounded-sm bg-white/5 text-sm leading-none shrink-0"
            style={{ fontFamily: 'apple color emoji, segoe ui emoji, noto color emoji, sans-serif' }}
          >
            {row.flagEmoji ?? '🏳️'}
          </span>
          <span className="font-sans uppercase tracking-tight text-[13px] truncate">
            {row.teamName}
          </span>
        </Link>
      </td>
      <td className="px-0.5 py-3 text-center tabular-nums text-body-md">{row.played}</td>
      <td className="px-0.5 py-3 text-center tabular-nums text-body-md">{row.won}</td>
      <td className="px-0.5 py-3 text-center tabular-nums text-body-md">{row.drawn}</td>
      <td className="px-0.5 py-3 text-center tabular-nums text-body-md">{row.lost}</td>
      <td className="px-0.5 py-3 text-center tabular-nums text-body-md">{row.goalsFor}</td>
      <td className="px-0.5 py-3 text-center tabular-nums text-body-md">{row.goalsAgainst}</td>
      <td className={`px-0.5 py-3 text-center tabular-nums text-body-md ${gdColor}`}>
        {row.goalDiff > 0 ? `+${row.goalDiff}` : row.goalDiff}
      </td>
      <td className={`pl-1 pr-4 py-3 text-right font-display tabular-nums text-headline-md ${ptsColor}`}>
        {row.points}
      </td>
    </tr>
  )
}

function Legend() {
  return (
    <div className="flex flex-wrap gap-6 text-body-md text-on-surface-variant">
      <Item color="bg-primary" label="Top 2 — direct qualification (Round of 32)" />
      <Item color="bg-tertiary" label="Best 8 of 12 third-placed — also advance" />
      <Item color="bg-on-surface-variant/60" label="Eliminated" />
    </div>
  )
}

function Item({ color, label }: { color: string; label: string }) {
  return (
    <div className="flex items-center gap-2">
      <span className={`inline-block w-2.5 h-2.5 rounded-sm ${color}`} />
      <span>{label}</span>
    </div>
  )
}
