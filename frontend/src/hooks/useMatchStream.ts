import { useCallback, useEffect, useRef, useState } from 'react'

export type StreamEvent = {
  minute: number
  type: string
  primaryPlayerId: number | null
  secondaryPlayerId: number | null
  teamId: number | null
  description: string
}

export type StreamState = {
  events: StreamEvent[]
  minute: number
  homeScore: number
  awayScore: number
  status: 'IDLE' | 'CONNECTING' | 'LIVE' | 'FINISHED' | 'ERROR'
  speed: 1 | 2
}

export function useMatchStream(homeTeamId: number | null, awayTeamId: number | null) {
  const [state, setState] = useState<StreamState>({
    events: [],
    minute: 0,
    homeScore: 0,
    awayScore: 0,
    status: 'IDLE',
    speed: 1,
  })
  const wsRef = useRef<WebSocket | null>(null)

  const start = useCallback(
    (matchId: number) => {
      setState({
        events: [],
        minute: 0,
        homeScore: 0,
        awayScore: 0,
        status: 'CONNECTING',
        speed: 1,
      })
      ;(async () => {
        try {
          const resp = await fetch(`/api/matches/${matchId}/watch`, { method: 'POST' })
          if (!resp.ok) throw new Error(`watch ${resp.status}`)
          const { streamId } = (await resp.json()) as { streamId: string; wsUrl: string }
          const wsProto = location.protocol === 'https:' ? 'wss:' : 'ws:'
          const ws = new WebSocket(`${wsProto}//${location.host}/ws/matches/${streamId}`)
          wsRef.current = ws
          ws.onopen = () => setState((s) => ({ ...s, status: 'LIVE' }))
          ws.onerror = () => setState((s) => ({ ...s, status: 'ERROR' }))
          ws.onclose = () => setState((s) => (s.status === 'FINISHED' ? s : { ...s, status: 'FINISHED' }))
          ws.onmessage = (ev) => {
            try {
              const msg = JSON.parse(ev.data)
              if (msg.type === 'EVENT') {
                const e: StreamEvent = msg.event
                setState((s) => ({
                  ...s,
                  events: [...s.events, e],
                  minute: e.minute,
                  homeScore: e.type === 'GOAL' && e.teamId === homeTeamId ? s.homeScore + 1 : s.homeScore,
                  awayScore: e.type === 'GOAL' && e.teamId === awayTeamId ? s.awayScore + 1 : s.awayScore,
                }))
              } else if (msg.type === 'CLOCK') {
                setState((s) => ({ ...s, minute: msg.minute }))
              } else if (msg.type === 'FINISHED') {
                setState((s) => ({
                  ...s,
                  status: 'FINISHED',
                  homeScore: msg.homeScore ?? s.homeScore,
                  awayScore: msg.awayScore ?? s.awayScore,
                }))
              }
            } catch {}
          }
        } catch {
          setState((s) => ({ ...s, status: 'ERROR' }))
        }
      })()
    },
    [homeTeamId, awayTeamId],
  )

  const setSpeed = useCallback((speed: 1 | 2) => {
    setState((s) => ({ ...s, speed }))
    wsRef.current?.send(JSON.stringify({ type: 'SET_SPEED', speed }))
  }, [])

  const skip = useCallback(() => {
    wsRef.current?.send(JSON.stringify({ type: 'SKIP' }))
  }, [])

  useEffect(() => {
    return () => {
      wsRef.current?.close()
    }
  }, [])

  return { ...state, start, setSpeed, skip }
}
