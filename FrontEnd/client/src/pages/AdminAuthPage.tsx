import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { adminLogin } from '@/services/authService'

const ROLE_STORAGE_KEY = 'audit-client:role'

function AdminAuthPage() {
  const [formError, setFormError] = useState<string | null>(null)
  const { setRole } = useAppStore()
  const { setAuth } = useAuthStore()
  const navigate = useNavigate()

  useDocumentTitle('관리자 로그인 | Audit Client')

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setFormError(null)
    const form = event.currentTarget
    const data = new FormData(form)
    const email = (data.get('email') as string | null)?.trim() ?? ''
    const password = (data.get('password') as string | null) ?? ''

    try {
      const auth = await adminLogin({ email, password })

      if (auth.user.role !== 'ADMIN') {
        setFormError('관리자 계정만 로그인할 수 있습니다.')
        return
      }

      setAuth({
        accessToken: auth.accessToken,
        refreshToken: auth.refreshToken,
        user: auth.user,
      })
      setRole('ADMIN')
      localStorage.setItem(ROLE_STORAGE_KEY, 'ADMIN')
      navigate('/admin/teacher-approvals', { replace: true })
    } catch (error) {
      const message =
        extractErrorMessage(error) ?? '관리자 로그인 중 오류가 발생했습니다.'
      setFormError(message)
    }
  }

  return (
    <div className="mx-auto flex min-h-screen max-w-lg flex-col justify-center px-6 py-10 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="space-y-2 rounded-[26px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-6 text-center shadow-[0_20px_50px_-30px_rgba(15,23,42,0.2)]">
        <p className="text-sm uppercase tracking-[0.2em] text-slate-500">Admin Auth</p>
        <h1 className="text-3xl font-semibold text-slate-900">관리자 로그인</h1>
        <p className="text-slate-500">
          관리자 계정은 공개 회원가입 없이 전용 로그인 엔드포인트로만 접근합니다.
        </p>
      </header>

      <div className="mt-6 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <form className="space-y-4" onSubmit={handleSubmit}>
          <div className="space-y-2">
            <label className="block text-sm font-medium text-slate-700" htmlFor="email">
              이메일
            </label>
            <input
              id="email"
              name="email"
              type="email"
              required
              placeholder="admin@example.com"
              className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
            />
          </div>

          <div className="space-y-2">
            <label className="block text-sm font-medium text-slate-700" htmlFor="password">
              비밀번호
            </label>
            <input
              id="password"
              name="password"
              type="password"
              required
              placeholder="••••••••"
              className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
            />
          </div>

          {formError && <p className="text-sm font-medium text-amber-700">{formError}</p>}

          <button
            className="inline-flex w-full items-center justify-center rounded-lg bg-sky-400/70 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85"
            type="submit"
          >
            관리자 로그인
          </button>
        </form>
      </div>

      <Link
        to="/auth"
        className="mt-4 text-center text-sm text-slate-500 transition hover:text-slate-700"
      >
        일반 사용자 로그인으로 돌아가기
      </Link>
    </div>
  )
}

type HttpError = {
  response?: {
    data?: { error?: { message?: string }; message?: string }
  }
  message?: string
}

const extractErrorMessage = (error: unknown): string | null => {
  const maybe = error as HttpError
  const message =
    maybe.response?.data?.error?.message ??
    maybe.response?.data?.message ??
    maybe.message
  if (typeof message === 'string' && message.trim().length > 0) return message
  return null
}

export default AdminAuthPage
