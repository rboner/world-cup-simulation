import { NavLink, Outlet } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '../api/client'

const navItems = [
  { to: '/', label: 'Dashboard' },
  { to: '/bracket', label: 'Bracket' },
  { to: '/groups', label: 'Groups' },
]

export function AppShell() {
  const qc = useQueryClient()
  const { data: tournament } = useQuery({ queryKey: ['tournament'], queryFn: api.tournament })
  const reset = useMutation({
    mutationFn: api.resetTournament,
    onSuccess: () => qc.invalidateQueries(),
  })
  const matchday = useMutation({
    mutationFn: api.simMatchday,
    onSuccess: () => qc.invalidateQueries(),
  })
  const nextRound = useMutation({
    mutationFn: api.simToNextRound,
    onSuccess: () => qc.invalidateQueries(),
  })

  return (
    <div className="grid h-full grid-cols-[240px_1fr] gap-0 bg-surface text-on-surface">
      <aside className="bg-surface-container-lowest border-r border-white/5 p-6 flex flex-col gap-6">
        <div>
          <div className="text-label-caps text-on-surface-variant uppercase">wcsim</div>
          <div className="text-headline-md font-display tracking-tight">WC 2026</div>
        </div>
        <nav className="flex flex-col gap-1">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/'}
              className={({ isActive }) =>
                [
                  'rounded-md px-3 py-2 text-body-md transition',
                  isActive
                    ? 'bg-primary/15 text-primary'
                    : 'text-on-surface hover:bg-surface-container',
                ].join(' ')
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto flex flex-col gap-2 text-body-md">
          <button
            className="rounded-md bg-primary text-on-primary font-semibold py-2 hover:bg-primary/90"
            onClick={() => matchday.mutate()}
            disabled={matchday.isPending}
          >
            Sim Matchday
          </button>
          <button
            className="rounded-md border border-primary/40 text-primary font-semibold py-2 hover:bg-primary/10"
            onClick={() => nextRound.mutate()}
            disabled={nextRound.isPending}
          >
            Sim to Next Round
          </button>
          <button
            className="rounded-md border border-white/10 text-on-surface-variant font-semibold py-2 text-body-md hover:bg-surface-container"
            onClick={() => reset.mutate()}
            disabled={reset.isPending}
          >
            Reset Tournament
          </button>
        </div>
      </aside>
      <main className="overflow-auto">
        <header className="sticky top-0 z-10 backdrop-blur bg-surface/80 border-b border-white/5 px-8 py-4 flex items-center justify-between">
          <div>
            <div className="text-label-caps uppercase text-on-surface-variant">Stage</div>
            <div className="text-headline-md font-display">{tournament?.stage ?? '—'}</div>
          </div>
          <div className="text-body-md text-on-surface-variant">
            {tournament
              ? `${tournament.matchesPlayed} / ${tournament.matchesPlayed + tournament.matchesRemaining} matches played`
              : 'Loading…'}
          </div>
        </header>
        <div className="p-8">
          <Outlet />
        </div>
      </main>
    </div>
  )
}
