import { create } from 'zustand'

type UIState = {
  playbackSpeed: 1 | 2
  setPlaybackSpeed: (s: 1 | 2) => void
}

export const useUIStore = create<UIState>((set) => ({
  playbackSpeed: 1,
  setPlaybackSpeed: (s) => set({ playbackSpeed: s }),
}))
