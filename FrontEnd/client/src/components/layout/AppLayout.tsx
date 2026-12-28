import { useEffect, useRef } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { getStoredAccessToken, logout, logoutWithKeepalive } from '@/services/authService'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { UserRole } from '@/types'

type NavItem = {
  label: string
  to: string
}

const roleLabel: Record<UserRole, string> = {
  STUDENT: '학생',
  INSTRUCTOR: '강사',
  ADMIN: '관리자',
}

function AppLayout() {
  const navigate = useNavigate()
  const { appName, role, clearRole } = useAppStore()
  const { user, accessToken, clearAuth } = useAuthStore()
  const pageLeaveLogoutRef = useRef(false)

  const effectiveRole = (user?.role ?? role) as UserRole | null
  const navItems: NavItem[] =
    effectiveRole === 'STUDENT'
      ? [
          { label: '수강 신청', to: '/student/enrollments' },
          { label: '강의 목록', to: '/student/courses' },
          { label: 'Q&A', to: '/student/qna' },
        ]
      : [{ label: '대시보드', to: '/dashboard' }]

  if (effectiveRole === 'INSTRUCTOR') {
    navItems.push({ label: '수강 승인', to: '/instructor/enrollments' })
    navItems.push({ label: 'Q&A 관리', to: '/instructor/qna' })
  }
  if (effectiveRole === 'ADMIN') {
    navItems.push({ label: '강사 승인', to: '/admin/teacher-approvals' })
    navItems.push({ label: '인증 로그', to: '/admin/auth-logs' })
  }

  useEffect(() => {
    pageLeaveLogoutRef.current = false
  }, [accessToken])

  const clearLocalSession = () => {
    clearAuth()
    clearRole()
    localStorage.removeItem('audit-client:role')
  }

  useEffect(() => {
    const handlePageLeave = () => {
      if (pageLeaveLogoutRef.current) {
        return
      }

      const token = accessToken ?? getStoredAccessToken()
      if (!token) {
        return
      }

      pageLeaveLogoutRef.current = true
      logoutWithKeepalive(token)
      clearLocalSession()
    }

    window.addEventListener('pagehide', handlePageLeave)
    window.addEventListener('beforeunload', handlePageLeave)

    return () => {
      window.removeEventListener('pagehide', handlePageLeave)
      window.removeEventListener('beforeunload', handlePageLeave)
    }
  }, [accessToken])

  const handleLogout = async () => {
    pageLeaveLogoutRef.current = true
    try {
      await logout()
    } catch {
      // Even if logout API fails, clear local auth state for safe sign-out UX.
    }
    clearLocalSession()
    navigate('/', { replace: true })
  }

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-50 via-slate-100 to-sky-50 text-slate-900">
      <header className="sticky top-0 z-20 border-b border-slate-200/80 bg-white/80 backdrop-blur-xl">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-6 py-4">
          <div className="flex items-center gap-3">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-sky-400/70 text-lg font-semibold text-white">
              {appName.slice(0, 1).toUpperCase()}
            </span>
            <div>
              <p className="text-xs uppercase tracking-wide text-slate-500">Education Audit</p>
              <p className="text-lg font-semibold text-slate-900">{appName}</p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <nav className="flex items-center gap-2 text-sm font-medium text-slate-600">
              {navItems.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  className={({ isActive }) =>
                    [
                      'rounded-full px-3.5 py-2 transition-colors duration-150',
                      isActive
                        ? 'bg-sky-400/70 text-white'
                        : 'hover:bg-slate-100 hover:text-slate-900',
                    ].join(' ')
                  }
                >
                  {item.label}
                </NavLink>
              ))}
            </nav>

            <div className="flex items-center gap-2">
              <div className="rounded-full border border-slate-200 bg-white px-3 py-1 text-xs font-semibold text-slate-600">
                역할: {effectiveRole ? roleLabel[effectiveRole] : '미설정'}
              </div>
              <button
                type="button"
                onClick={() => void handleLogout()}
                className="rounded-full border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-100"
              >
                로그아웃
              </button>
            </div>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-6 py-8">
        <Outlet />
      </main>
    </div>
  )
}

export default AppLayout
