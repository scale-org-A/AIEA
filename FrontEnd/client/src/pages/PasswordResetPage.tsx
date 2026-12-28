import { useMemo, useState } from 'react'
import type { ChangeEvent, FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { resetPassword } from '@/services/authService'
import { hasSqlInjectionRisk, validatePasswordComplexity } from '@/services/security'

function PasswordResetPage() {
  const [formError, setFormError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [passwordValue, setPasswordValue] = useState('')
  const [confirmValue, setConfirmValue] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)

  useDocumentTitle('비밀번호 재설정 | Audit Client')

  const passwordChecklist = useMemo(() => {
    const val = passwordValue || ''
    return [
      { label: '10자 이상', ok: val.length >= 10 },
      { label: '대문자 1자 이상', ok: /[A-Z]/.test(val) },
      { label: '소문자 1자 이상', ok: /[a-z]/.test(val) },
      { label: '숫자 1자 이상', ok: /[0-9]/.test(val) },
      { label: '특수문자 1자 이상', ok: /[^A-Za-z0-9\s]/.test(val) },
      { label: '공백 없음', ok: !/\s/.test(val) },
      { label: '같은 문자 3회 연속 금지', ok: !/(.)\1\1/.test(val) },
    ]
  }, [passwordValue])

  const handlePasswordChange = (e: ChangeEvent<HTMLInputElement>) => {
    setPasswordValue(e.target.value)
  }

  const handleConfirmChange = (e: ChangeEvent<HTMLInputElement>) => {
    setConfirmValue(e.target.value)
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setFormError(null)
    setSuccessMessage(null)

    const form = event.currentTarget
    const data = new FormData(form)
    const email = (data.get('email') as string | null)?.trim() ?? ''
    const newPassword = (data.get('newPassword') as string | null) ?? ''
    const confirmPassword = (data.get('confirmPassword') as string | null) ?? ''

    if (!email) {
      setFormError('이메일을 입력하세요.')
      return
    }

    if (hasSqlInjectionRisk(email) || hasSqlInjectionRisk(newPassword)) {
      setFormError('입력에 위험한 패턴이 감지되었습니다. 다시 확인해주세요.')
      return
    }

    const complexity = validatePasswordComplexity(newPassword)
    if (!complexity.ok) {
      setFormError(`비밀번호 조건 미충족: ${complexity.reasons.join(', ')}`)
      return
    }

    if (newPassword !== confirmPassword) {
      setFormError('비밀번호와 확인 값이 일치하지 않습니다.')
      return
    }

    setIsSubmitting(true)
    try {
      const message = await resetPassword({ email, newPassword })
      setSuccessMessage(message)
    } catch (error: unknown) {
      setFormError(extractErrorMessage(error, '비밀번호 재설정 중 오류가 발생했습니다.'))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <div className="mx-auto flex min-h-screen max-w-xl flex-col justify-center px-6 py-10">
      <header className="space-y-2 text-center">
        <p className="text-sm uppercase tracking-[0.2em] text-slate-400">Auth</p>
        <h1 className="text-3xl font-semibold text-white">비밀번호 재설정</h1>
        <p className="text-slate-400">가입한 이메일로 새 비밀번호를 설정합니다.</p>
      </header>

      <div className="mt-6 rounded-2xl border border-slate-800 bg-slate-900/40 p-6 shadow-sm">
        <form className="space-y-4" onSubmit={handleSubmit}>
          <div className="space-y-2">
            <label className="block text-sm font-medium text-slate-200" htmlFor="email">
              이메일
            </label>
            <input
              id="email"
              name="email"
              type="email"
              required
              placeholder="you@example.com"
              className="w-full rounded-lg border border-slate-800 bg-slate-900 px-3 py-2 text-sm text-white outline-none ring-accent/20 transition focus:ring-2"
            />
          </div>

          <div className="space-y-2">
            <label className="block text-sm font-medium text-slate-200" htmlFor="newPassword">
              새 비밀번호
            </label>
            <input
              id="newPassword"
              name="newPassword"
              type="password"
              required
              placeholder="••••••••"
              className="w-full rounded-lg border border-slate-800 bg-slate-900 px-3 py-2 text-sm text-white outline-none ring-accent/20 transition focus:ring-2"
              value={passwordValue}
              onChange={handlePasswordChange}
            />
          </div>

          <div className="space-y-2">
            <label
              className="block text-sm font-medium text-slate-200"
              htmlFor="confirmPassword"
            >
              새 비밀번호 확인
            </label>
            <input
              id="confirmPassword"
              name="confirmPassword"
              type="password"
              required
              placeholder="••••••••"
              className="w-full rounded-lg border border-slate-800 bg-slate-900 px-3 py-2 text-sm text-white outline-none ring-accent/20 transition focus:ring-2"
              value={confirmValue}
              onChange={handleConfirmChange}
            />
          </div>

          <div className="space-y-2 rounded-xl border border-slate-800 bg-slate-900/50 p-3 text-xs text-slate-300">
            <p className="font-semibold text-slate-100">비밀번호 복잡도 체크</p>
            <ul className="space-y-1">
              {passwordChecklist.map((item) => (
                <li
                  key={item.label}
                  className={[
                    'flex items-center gap-2',
                    item.ok ? 'text-emerald-300' : 'text-slate-400',
                  ].join(' ')}
                >
                  <span
                    className={[
                      'inline-block h-2.5 w-2.5 rounded-full',
                      item.ok ? 'bg-emerald-400' : 'bg-slate-700',
                    ].join(' ')}
                  />
                  {item.label}
                </li>
              ))}
            </ul>
          </div>

          {formError && <p className="text-sm font-medium text-amber-300">{formError}</p>}
          {successMessage && <p className="text-sm font-medium text-emerald-300">{successMessage}</p>}

          <button
            className="inline-flex w-full items-center justify-center rounded-lg bg-accent px-4 py-2 text-sm font-semibold text-white transition hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-70"
            type="submit"
            disabled={isSubmitting}
          >
            {isSubmitting ? '처리 중...' : '비밀번호 재설정'}
          </button>

          <p className="text-center text-sm text-slate-400">
            <Link to="/auth" className="transition hover:text-slate-200">
              로그인 화면으로 돌아가기
            </Link>
          </p>
        </form>
      </div>
    </div>
  )
}

type HttpError = {
  response?: {
    data?: { error?: { message?: string }; message?: string }
  }
  message?: string
}

const extractErrorMessage = (error: unknown, fallback: string) => {
  const maybe = error as HttpError
  const message =
    maybe.response?.data?.error?.message ??
    maybe.response?.data?.message ??
    maybe.message
  return typeof message === 'string' && message.trim().length > 0 ? message : fallback
}

export default PasswordResetPage
