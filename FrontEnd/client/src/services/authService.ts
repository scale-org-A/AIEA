import apiClient from './apiClient'
import type { ApprovalStatus, StudentSchoolLevel, UserRole } from '@/types'

const DEFAULT_API_BASE_URL = '/api'
const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? DEFAULT_API_BASE_URL).replace(/\/$/, '')
const AUTH_STORAGE_KEY = 'audit-client:auth'

type RegisterRequest = {
  email: string
  password: string
  name: string
  role: Extract<UserRole, 'INSTRUCTOR' | 'STUDENT'>
  privacyPolicyAgreed: boolean
  school?: string
  department?: string
  schoolLevel?: StudentSchoolLevel
  studentGrade?: number
  studentClass?: number
  studentNumber?: number
  studentId?: number
}

type LoginRequest = {
  email: string
  password: string
}

type AuthResponse = {
  user: {
    id: string
    email: string
    name: string
    role: UserRole
    approvalStatus?: ApprovalStatus
    school?: string | null
    department?: string | null
    studentGrade?: number | null
    studentClass?: number | null
    studentNumber?: number | null
    schoolLevel?: StudentSchoolLevel | null
    studentId?: number | null
  }
  accessToken: string | null
  refreshToken: string | null
  message?: string | null
}

type LogoutResponse = {
  message: string
}

type ResetPasswordRequest = {
  email: string
  newPassword: string
}

type ResetPasswordResponse = {
  message: string
}

export const register = async (payload: RegisterRequest): Promise<AuthResponse> => {
  const res = await apiClient.post<{ success: boolean; data: AuthResponse }>(
    '/auth/register',
    payload,
  )
  return res.data.data
}

export const login = async (payload: LoginRequest): Promise<AuthResponse> => {
  const res = await apiClient.post<{ success: boolean; data: AuthResponse }>(
    '/auth/login',
    payload,
  )
  return res.data.data
}

export const adminLogin = async (payload: LoginRequest): Promise<AuthResponse> => {
  const res = await apiClient.post<{ success: boolean; data: AuthResponse }>(
    '/admin/auth/login',
    payload,
  )
  return res.data.data
}

export const logout = async (): Promise<LogoutResponse> => {
  const res = await apiClient.post<{ success: boolean; data: LogoutResponse }>(
    '/auth/logout',
  )
  return res.data.data
}

export const logoutWithKeepalive = (accessToken: string | null | undefined) => {
  if (!accessToken || typeof window === 'undefined') {
    return
  }

  void fetch(`${apiBaseUrl}/auth/logout`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
    keepalive: true,
  }).catch(() => {
    // Page termination logout is best-effort only.
  })
}

export const getStoredAccessToken = (): string | null => {
  try {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY)
    if (!raw) {
      return null
    }
    const parsed = JSON.parse(raw) as { accessToken?: string | null }
    return parsed.accessToken ?? null
  } catch {
    return null
  }
}

export const resetPassword = async (
  payload: ResetPasswordRequest,
): Promise<string> => {
  const res = await apiClient.post<{ success: boolean; data: ResetPasswordResponse }>(
    '/auth/reset-password',
    payload,
  )
  return res.data.data.message
}

type AxiosErrorLike = { response?: { status?: number } }

export const checkEmailDuplicate = async (
  email: string,
): Promise<boolean | null> => {
  try {
    const res = await apiClient.get<{ success: boolean; data: { exists: boolean } }>(
      `/auth/check-email?email=${encodeURIComponent(email)}`,
    )
    return res.data.data.exists
  } catch (error: unknown) {
    const err = error as AxiosErrorLike
    // 404 또는 미지원 시 null 반환하여 클라이언트가 회원가입 시 서버 검증을 사용하게 함
    if (err?.response?.status === 404) return null
    throw error
  }
}
