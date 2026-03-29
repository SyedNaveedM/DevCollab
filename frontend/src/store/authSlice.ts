import { createSlice, PayloadAction } from '@reduxjs/toolkit'
import type { User } from '../types'

interface AuthState {
  user: User | null
  accessToken: string | null
  refreshToken: string | null
  isAuthenticated: boolean
}

const loadFromStorage = (): Partial<AuthState> => {
  try {
    const data = localStorage.getItem('devcollab_auth')
    return data ? JSON.parse(data) : {}
  } catch {
    return {}
  }
}

const saved = loadFromStorage()

const initialState: AuthState = {
  user: saved.user || null,
  accessToken: saved.accessToken || null,
  refreshToken: saved.refreshToken || null,
  isAuthenticated: !!(saved.user && saved.accessToken),
}

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    setCredentials: (state, action: PayloadAction<{ user: User; accessToken: string; refreshToken: string }>) => {
      state.user = action.payload.user
      state.accessToken = action.payload.accessToken
      state.refreshToken = action.payload.refreshToken
      state.isAuthenticated = true
      localStorage.setItem('devcollab_auth', JSON.stringify({
        user: action.payload.user,
        accessToken: action.payload.accessToken,
        refreshToken: action.payload.refreshToken,
      }))
    },
    setTokens: (state, action: PayloadAction<{ accessToken: string; refreshToken: string }>) => {
      state.accessToken = action.payload.accessToken
      state.refreshToken = action.payload.refreshToken
      const saved = loadFromStorage()
      localStorage.setItem('devcollab_auth', JSON.stringify({
        ...saved,
        accessToken: action.payload.accessToken,
        refreshToken: action.payload.refreshToken,
      }))
    },
    logout: (state) => {
      state.user = null
      state.accessToken = null
      state.refreshToken = null
      state.isAuthenticated = false
      localStorage.removeItem('devcollab_auth')
    },
  },
})

export const { setCredentials, setTokens, logout } = authSlice.actions
export default authSlice.reducer
