import { useEffect } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'

function ErrorPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const state = location.state as { from?: string; message?: string } | null
  const from = state?.from ?? '/dashboard'
  const message = state?.message ?? 'API 호출에 실패했습니다. 잠시 후 다시 시도해 주세요.'
  const isAuthRelatedError = /인증이 필요합니다|사용자를 찾을 수 없습니다|UNAUTHORIZED|USER_NOT_FOUND|유효하지 않은 토큰|토큰이 만료/.test(
    message,
  )
  const fallbackPath = isAuthRelatedError || from === '/dashboard' || from === '/student/courses' ? '/' : from

  useEffect(() => {
    if (isAuthRelatedError) {
      navigate('/', { replace: true })
    }
  }, [isAuthRelatedError, navigate])

  return (
    <div className="mx-auto max-w-2xl rounded-2xl border border-rose-900/60 bg-rose-950/20 p-8 text-center">
      <h1 className="text-3xl font-semibold text-white">오류가 발생했습니다</h1>
      <p className="mt-3 text-slate-300">{message}</p>
      <div className="mt-6 flex items-center justify-center gap-3">
        <Link
          to={fallbackPath}
          className="inline-flex items-center justify-center rounded-lg border border-slate-700 px-4 py-2 text-sm font-semibold text-slate-100 transition hover:bg-slate-800/70"
        >
          이전 페이지
        </Link>
        <Link
          to={from}
          className="inline-flex items-center justify-center rounded-lg bg-accent px-4 py-2 text-sm font-semibold text-white transition hover:brightness-110"
        >
          다시 시도
        </Link>
      </div>
    </div>
  )
}

export default ErrorPage
