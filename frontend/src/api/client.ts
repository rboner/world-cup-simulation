export type Tournament = {
  id: number
  name: string
  stage: 'SETUP' | 'GROUP' | 'R32' | 'R16' | 'QF' | 'SF' | 'FINAL' | 'COMPLETE'
  championTeamId: number | null
  championTeamName: string | null
  tournamentVersion: number
  matchesPlayed: number
  matchesRemaining: number
}

export type Team = {
  id: number; code: string; name: string; flagEmoji: string | null
  confederation: string; groupId: number | null; rating: number | null
}

export type GroupStandingRow = {
  teamId: number; teamCode: string; teamName: string; flagEmoji: string | null
  played: number; won: number; drawn: number; lost: number
  goalsFor: number; goalsAgainst: number; goalDiff: number; points: number
}

export type Group = { id: number; name: string; standings: GroupStandingRow[] }

export type Match = {
  id: number; stage: string; status: 'PENDING' | 'LIVE' | 'COMPLETED'
  homeTeamId: number | null; homeCode: string | null; homeName: string | null
  awayTeamId: number | null; awayCode: string | null; awayName: string | null
  homeSource: string | null; awaySource: string | null
  matchday: number | null; kickoffOrder: number
  homeScore: number | null; awayScore: number | null
  playedAt: string | null
}

export type MatchEvent = {
  id: number; minute: number; type: string
  primaryPlayerId: number | null; primaryPlayerName: string | null
  secondaryPlayerId: number | null; secondaryPlayerName: string | null
  teamId: number | null; description: string
}

export type MatchDetail = { match: Match; events: MatchEvent[] }

export type Bracket = {
  r32: Match[]; r16: Match[]; qf: Match[]; sf: Match[]
  finalMatch: Match | null; thirdPlaceMatch: Match | null
}

export type TopScorerEntry = {
  playerId: number; playerName: string; teamCode: string; goals: number
}

export type Dashboard = {
  stage: Tournament['stage']
  championTeamId: number | null
  nextMatchId: number | null
  topScorers: TopScorerEntry[]
  matchesPlayed: number
  matchesRemaining: number
}

export type Player = {
  id: number; name: string
  position: 'GK' | 'DEF' | 'MID' | 'ATT'
  subPosition: string
  birthDate: string | null  // ISO date "YYYY-MM-DD"; age computed client-side
  jerseyNumber: number | null
  attributes: Record<string, number>
  photoUrl: string | null
}

export type Squad = { team: Team; players: Player[] }

async function http<T>(input: RequestInfo, init?: RequestInit): Promise<T> {
  const res = await fetch(input, init)
  if (!res.ok) throw new Error(`${res.status} ${res.statusText}`)
  return res.json() as Promise<T>
}

export const api = {
  tournament: () => http<Tournament>('/api/tournament'),
  resetTournament: () => http<Tournament>('/api/tournament/reset', { method: 'POST' }),
  teams: () => http<Team[]>('/api/teams'),
  team: (id: number) => http<Team>(`/api/teams/${id}`),
  squad: (id: number) => http<Squad>(`/api/teams/${id}/squad`),
  groups: () => http<Group[]>('/api/groups'),
  bracket: () => http<Bracket>('/api/bracket'),
  dashboard: () => http<Dashboard>('/api/dashboard'),
  matches: (params?: { stage?: string; status?: string; matchday?: number; teamId?: number }) => {
    const q = new URLSearchParams()
    if (params?.stage) q.set('stage', params.stage)
    if (params?.status) q.set('status', params.status)
    if (params?.matchday !== undefined) q.set('matchday', String(params.matchday))
    if (params?.teamId !== undefined) q.set('teamId', String(params.teamId))
    return http<Match[]>(`/api/matches${q.toString() ? `?${q}` : ''}`)
  },
  match: (id: number) => http<MatchDetail>(`/api/matches/${id}`),
  watch: (id: number) => http<{ streamId: string; wsUrl: string }>(
    `/api/matches/${id}/watch`, { method: 'POST' }),
  simInstant: (id: number) => http<MatchDetail>(`/api/matches/${id}/sim-instant`, { method: 'POST' }),
  simMatchday: () => http<{ simulated: number; tournament: Tournament }>(
    '/api/controls/sim-matchday', { method: 'POST' }),
  simToNextRound: () => http<{ simulated: number; tournament: Tournament }>(
    '/api/controls/sim-to-next-round', { method: 'POST' }),
}
