import { useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { motion } from 'framer-motion'
import { api, type Player } from '../api/client'
import { computeAge } from '../utils/age'

const POS_LABEL: Record<Player['position'], string> = {
  GK: 'Goalkeepers',
  DEF: 'Defenders',
  MID: 'Midfielders',
  ATT: 'Forwards',
}

const ORDER: Player['position'][] = ['GK', 'DEF', 'MID', 'ATT']

const KEY_ATTRS: Record<Player['position'], string[]> = {
  GK: ['handling', 'reflexes', 'aerial_ability', 'positioning'],
  DEF: ['tackling', 'heading', 'positioning', 'pace'],
  MID: ['passing', 'composure', 'stamina', 'shooting'],
  ATT: ['shooting', 'finishing', 'pace', 'positioning'],
}

export function TeamProfile() {
  const { id } = useParams<{ id: string }>()
  const teamId = Number(id)
  const { data, isLoading } = useQuery({
    queryKey: ['squad', teamId],
    queryFn: () => api.squad(teamId),
    enabled: !!teamId,
    refetchInterval: 5000,
  })

  if (isLoading || !data) return <div>Loading…</div>
  const { team, players } = data

  const grouped: Record<Player['position'], Player[]> = { GK: [], DEF: [], MID: [], ATT: [] }
  for (const p of players) grouped[p.position].push(p)
  for (const pos of ORDER) {
    grouped[pos].sort((a, b) => avgAttr(b, KEY_ATTRS[pos]) - avgAttr(a, KEY_ATTRS[pos]))
  }

  return (
    <div className="space-y-8">
      <div
        className="relative overflow-hidden rounded-xl border border-white/10 p-8 bg-surface-container"
      >
        <div className="absolute inset-0 text-[12rem] leading-none opacity-10 select-none flex items-center justify-end pr-8">
          {team.flagEmoji}
        </div>
        <div className="relative">
          <div className="text-label-caps uppercase text-on-surface-variant">
            {team.confederation} • {team.code}
          </div>
          <div className="text-display-hero font-display tracking-tight">{team.name}</div>
          <div className="flex items-baseline gap-3 mt-2">
            <div className="text-label-caps uppercase text-on-surface-variant">Rating</div>
            <div className="text-stat-value font-display text-primary">
              {team.rating?.toFixed(0) ?? '—'}
            </div>
          </div>
        </div>
      </div>

      <motion.div
        className="space-y-6"
        initial="hidden"
        animate="visible"
        transition={{ staggerChildren: 0.05 }}
        variants={{}}
      >
        {ORDER.map((pos) => (
          <motion.section
            key={pos}
            variants={{
              hidden: { opacity: 0, y: 6 },
              visible: { opacity: 1, y: 0 },
            }}
            transition={{ duration: 0.3 }}
          >
            <div className="text-label-caps uppercase text-on-surface-variant mb-3">
              {POS_LABEL[pos]} ({grouped[pos].length})
            </div>
            <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-3">
              {grouped[pos].map((p) => (
                <PlayerCard key={p.id} player={p} keyAttrs={KEY_ATTRS[pos]} />
              ))}
            </div>
          </motion.section>
        ))}
      </motion.div>
    </div>
  )
}

function avgAttr(p: Player, keys: string[]): number {
  let sum = 0
  let n = 0
  for (const k of keys) {
    if (p.attributes[k] != null) {
      sum += p.attributes[k]
      n++
    }
  }
  return n === 0 ? 0 : sum / n
}

function PlayerCard({ player, keyAttrs }: { player: Player; keyAttrs: string[] }) {
  return (
    <div className="glass-card !p-4 !rounded-md">
      <div className="flex items-baseline justify-between mb-2">
        <div className="font-semibold text-body-lg truncate pr-2">{player.name}</div>
        <div className="text-label-caps uppercase text-on-surface-variant">{player.subPosition}</div>
      </div>
      <div className="text-body-md text-on-surface-variant mb-3">
        Age {computeAge(player.birthDate) ?? '—'}
        {player.jerseyNumber != null && ` • #${player.jerseyNumber}`}
      </div>
      <div className="space-y-1.5">
        {keyAttrs.map((k) => (
          <StatBar key={k} label={k} value={player.attributes[k] ?? 0} />
        ))}
      </div>
    </div>
  )
}

function StatBar({ label, value }: { label: string; value: number }) {
  const pct = Math.max(0, Math.min(100, (value / 20) * 100))
  return (
    <div className="flex items-center gap-2 text-body-md">
      <span className="text-label-caps uppercase text-on-surface-variant w-20 truncate">
        {label.replace('_', ' ')}
      </span>
      <div className="flex-1 h-1.5 rounded-full bg-surface-container-low overflow-hidden">
        <div
          className="h-full bg-gradient-to-r from-primary to-tertiary"
          style={{ width: `${pct}%` }}
        />
      </div>
      <span className="font-display tabular-nums w-6 text-right">{value || '-'}</span>
    </div>
  )
}
