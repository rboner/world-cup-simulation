import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AppShell } from './components/AppShell'
import { Dashboard } from './pages/Dashboard'
import { Bracket } from './pages/Bracket'
import { Groups } from './pages/Groups'
import { TeamProfile } from './pages/TeamProfile'
import { MatchSim } from './pages/MatchSim'

const queryClient = new QueryClient({
  defaultOptions: { queries: { staleTime: 5_000, retry: 1 } },
})

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route element={<AppShell />}>
            <Route index element={<Dashboard />} />
            <Route path="bracket" element={<Bracket />} />
            <Route path="groups" element={<Groups />} />
            <Route path="teams/:id" element={<TeamProfile />} />
            <Route path="match/:id" element={<MatchSim />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  )
}
