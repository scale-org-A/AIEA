import { useCallback, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { createStudentEnrollment, fetchStudentEnrollments } from '@/services/studentService'
import { extractHttpErrorMessage } from '@/services/httpError'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { StudentEnrollmentItem } from '@/types/student'

function StudentEnrollmentPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()

  const effectiveRole = user?.role ?? role
  const canUsePage = effectiveRole === 'STUDENT'

  useDocumentTitle('수강신청 | Audit Client')

  const [courseCode, setCourseCode] = useState('')
  const [items, setItems] = useState<StudentEnrollmentItem[]>([])
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)

  const loadEnrollments = useCallback(async () => {
    setLoading(true)
    try {
      const data = await fetchStudentEnrollments()
      setItems(data.items)
    } catch (err: unknown) {
      const message = extractHttpErrorMessage(err, '수강신청 현황 API 호출에 실패했습니다.')
      navigate('/error', { replace: true, state: { from: '/student/enrollments', message } })
    } finally {
      setLoading(false)
    }
  }, [navigate])

  useEffect(() => {
    void loadEnrollments()
  }, [loadEnrollments])

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const normalized = courseCode.trim().toUpperCase()
    if (!normalized) {
      setError('과목코드를 입력해 주세요.')
      return
    }

    setSubmitting(true)
    setError(null)
    setSuccess(null)
    try {
      await createStudentEnrollment(normalized)
      setCourseCode('')
      setSuccess('수강신청이 등록되었습니다.')
      await loadEnrollments()
    } catch (err: unknown) {
      setError(extractHttpErrorMessage(err, '수강신청 등록에 실패했습니다.'))
    } finally {
      setSubmitting(false)
    }
  }

  if (!canUsePage) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="space-y-2 rounded-[24px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] sm:p-6">
        <p className="text-sm uppercase tracking-[0.2em] text-slate-500">Student</p>
        <h1 className="text-3xl font-semibold text-slate-900">수강신청</h1>
        <p className="text-sm text-slate-500">과목코드를 입력해 수강을 신청하고 승인 상태를 확인합니다.</p>
      </header>

      <section className="rounded-2xl border border-slate-200 bg-white p-5">
        <h2 className="text-lg font-semibold text-slate-900">과목코드 입력</h2>
        <form onSubmit={handleSubmit} className="mt-4 flex flex-wrap gap-2">
          <input
            value={courseCode}
            onChange={(event) => setCourseCode(event.target.value)}
            placeholder="예: AB12CD34"
            className="w-60 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm uppercase text-slate-900"
          />
          <button
            type="submit"
            disabled={submitting}
            className="rounded-lg bg-sky-400/70 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:opacity-60"
          >
            {submitting ? '신청 중...' : '수강신청'}
          </button>
        </form>
        {error && <p className="mt-3 text-sm text-amber-700">{error}</p>}
        {success && <p className="mt-3 text-sm text-emerald-700">{success}</p>}
      </section>

      <section className="rounded-2xl border border-slate-200 bg-white p-5">
        <h2 className="text-lg font-semibold text-slate-900">신청 현황</h2>
        {loading && <p className="mt-3 text-sm text-slate-500">불러오는 중...</p>}
        {!loading && items.length === 0 && <p className="mt-3 text-sm text-slate-500">신청 내역이 없습니다.</p>}

        {!loading && items.length > 0 && (
          <div className="mt-4 space-y-3">
            {items.map((item) => (
              <article key={item.enrollmentId} className="rounded-xl border border-slate-200 bg-white p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <p className="text-sm font-semibold text-slate-900">{item.courseName}</p>
                    <p className="text-xs text-slate-500">코드: {item.courseCode} · 강사: {item.instructorName}</p>
                  </div>
                  <span className={statusBadgeClass(item.status)}>{statusLabel(item.status)}</span>
                </div>
                <p className="mt-2 text-xs text-slate-500">신청일: {formatDateTime(item.requestedAt)}</p>
                {item.decidedAt && (
                  <p className="mt-1 text-xs text-slate-500">처리일: {formatDateTime(item.decidedAt)}</p>
                )}
                {item.decisionReason && (
                  <p className="mt-2 text-xs text-slate-600">사유: {item.decisionReason}</p>
                )}
              </article>
            ))}
          </div>
        )}
      </section>
    </div>
  )
}

const statusLabel = (status: StudentEnrollmentItem['status']) => {
  if (status === 'APPROVED') return '승인'
  if (status === 'REJECTED') return '거절'
  return '대기'
}

const statusBadgeClass = (status: StudentEnrollmentItem['status']) => {
  if (status === 'APPROVED') return 'rounded-full bg-emerald-100 px-2 py-1 text-xs font-semibold text-emerald-700'
  if (status === 'REJECTED') return 'rounded-full bg-rose-100 px-2 py-1 text-xs font-semibold text-rose-700'
  return 'rounded-full bg-amber-100 px-2 py-1 text-xs font-semibold text-amber-700'
}

const formatDateTime = (value: string | null): string => {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

export default StudentEnrollmentPage
