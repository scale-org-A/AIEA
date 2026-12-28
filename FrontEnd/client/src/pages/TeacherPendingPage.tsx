import { useEffect } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { useAuthStore } from '@/stores/authStore'

type PendingState = {
  email?: string
  name?: string
  school?: string | null
  department?: string | null
  message?: string
}

function TeacherPendingPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const { accessToken, user } = useAuthStore()
  const state = (location.state ?? {}) as PendingState

  useDocumentTitle('승인 대기 | Audit Client')

  useEffect(() => {
    if (!accessToken || !user) return
    if (user.role !== 'INSTRUCTOR') {
      navigate('/dashboard', { replace: true })
      return
    }
    if (user.approvalStatus === 'APPROVED') {
      navigate('/dashboard', { replace: true })
    }
  }, [accessToken, navigate, user])

  return (
    <div className="mx-auto flex min-h-screen w-full max-w-2xl items-center px-6 py-10">
      <div className="w-full rounded-2xl border border-slate-800 bg-slate-900/50 p-8 shadow-sm">
        <p className="text-sm uppercase tracking-[0.2em] text-slate-400">Pending</p>
        <h1 className="mt-2 text-3xl font-semibold text-white">강사 승인 대기</h1>
        <p className="mt-3 text-slate-300">
          {state.message ?? '관리자 승인 후 로그인할 수 있습니다.'}
        </p>

        <div className="mt-6 grid gap-3 rounded-xl border border-slate-800 bg-slate-900 p-4 text-sm text-slate-300">
          <p>이름: {state.name ?? '-'}</p>
          <p>이메일: {state.email ?? '-'}</p>
          <p>학교: {state.school ?? '-'}</p>
          <p>학과: {state.department ?? '-'}</p>
          <p className="text-xs text-slate-500">
            승인 결과는 관리자 처리 후 반영됩니다.
          </p>
        </div>

        <div className="mt-6 flex gap-3">
          <button
            type="button"
            onClick={() => navigate('/', { replace: true })}
            className="rounded-lg border border-slate-700 px-4 py-2 text-sm font-semibold text-slate-200 transition hover:border-accent/50 hover:text-white"
          >
            로그인 화면으로
          </button>
        </div>
      </div>
    </div>
  )
}

export default TeacherPendingPage
