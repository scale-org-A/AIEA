import { create } from 'zustand'
import type { UserRole } from '@/types'

type AppState = {
  appName: string
  isSidebarOpen: boolean
  role: UserRole | null
}

type AppActions = {
  toggleSidebar: () => void
  setAppName: (name: string) => void
  setRole: (role: UserRole) => void
  clearRole: () => void
}

export const useAppStore = create<AppState & AppActions>((set) => ({
  appName: 'Audit Client',
  isSidebarOpen: false,
  role: null,
  toggleSidebar: () => set((state) => ({ isSidebarOpen: !state.isSidebarOpen })),
  setAppName: (name) => set({ appName: name }),
  setRole: (role) => set({ role }),
  clearRole: () => set({ role: null }),
}))
