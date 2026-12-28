import { create } from 'zustand'
import type { AuthUser } from '@/types'

type AuthState = {
  accessToken: string | null
  refreshToken: string | null
  user: AuthUser | null
}

type AuthActions = {
  setAuth: (payload: AuthState) => void
  clearAuth: () => void
}

const STORAGE_KEY = 'audit-client:auth'

const loadPersisted = (): AuthState => {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return { accessToken: null, refreshToken: null, user: null }
    const parsed = JSON.parse(raw) as AuthState
    return parsed
  } catch {
    return { accessToken: null, refreshToken: null, user: null }
  }
}

const persist = (state: AuthState) => {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(state))
}

export const useAuthStore = create<AuthState & AuthActions>((set) => ({
  ...loadPersisted(),
  setAuth: (payload) =>
    set(() => {
      persist(payload)
      return payload
    }),
  clearAuth: () =>
    set(() => {
      const empty = { accessToken: null, refreshToken: null, user: null }
      persist(empty)
      return empty
    }),
}))
