import { useCallback, useEffect, useMemo, useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import {
  decideInstructorEnrollment,
  fetchInstructorCourses,
  fetchInstructorPendingEnrollments,
} from '@/services/instructorService'
import { extractHttpErrorMessage } from '@/services/httpError'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { InstructorCourse, InstructorEnrollmentItem } from '@/types/instructor'

function InstructorEnrollmentPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()

  const effectiveRole = user?.role ?? role
  const canUsePage = effectiveRole === 'INSTRUCTOR'

  useDocumentTitle('수강신청 승인 | Audit Client')

  const [courses, setCourses] = useState<InstructorCourse[]>([])
  const [selectedCourseId, setSelectedCourseId] = useState<number | ''>('')
  const [items, setItems] = useState<InstructorEnrollmentItem[]>([])
  const [loading, setLoading] = useState(false)
  const [actioningId, setActioningId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)

  const loadCourses = useCallback(async () => {
    try {
      const data = await fetchInstructorCourses()
      setCourses(data)
      if (data.length > 0 && selectedCourseId === '') {
        setSelectedCourseId(data[0].courseId)
      } else if (data.length === 0) {
        setSelectedCourseId('')
        setItems([])
      }
    } catch (err: unknown) {
      const message = extractHttpErrorMessage(err, '강사 과목 목록 API 호출에 실패했습니다.')
      navigate('/error', { replace: true, state: { from: '/instructor/enrollments', message } })
    }
  }, [navigate, selectedCourseId])

  const loadPending = useCallback(
    async (courseId: number) => {
      setLoading(true)
      try {
        const data = await fetchInstructorPendingEnrollments(courseId)
        setItems(data.items)
      } catch (err: unknown) {
        const message = extractHttpErrorMessage(err, '수강신청 대기목록 API 호출에 실패했습니다.')
        navigate('/error', { replace: true, state: { from: '/instructor/enrollments', message } })
      } finally {
        setLoading(false)
      }
    },
    [navigate],
  )

  useEffect(() => {
    void loadCourses()
  }, [loadCourses])

  useEffect(() => {
    if (typeof selectedCourseId === 'number') {
      void loadPending(selectedCourseId)
    }
  }, [loadPending, selectedCourseId])

  const handleDecision = async (enrollmentId: number, action: 'APPROVE' | 'REJECT') => {
    if (typeof selectedCourseId !== 'number') {
      return
    }

    setActioningId(enrollmentId)
    setError(null)
    try {
      await decideInstructorEnrollment(selectedCourseId, enrollmentId, action)
      setItems((prev) => prev.filter((item) => item.enrollmentId !== enrollmentId))
    } catch (err: unknown) {
      setError(extractHttpErrorMessage(err, '승인/거절 처리에 실패했습니다.'))
    } finally {
      setActioningId(null)
    }
  }

  const selectedCourse = useMemo(
    () => courses.find((course) => course.courseId === selectedCourseId) ?? null,
    [courses, selectedCourseId],
  )

  if (!canUsePage) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="relative overflow-hidden rounded-[26px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-6 shadow-[0_20px_50px_-30px_rgba(15,23,42,0.2)] sm:p-8">
        <div className="pointer-events-none absolute -right-20 -top-20 h-56 w-56 rounded-full bg-sky-400/10 blur-3xl" />
        <div className="relative flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-xs uppercase tracking-[0.24em] text-slate-500">Enrollment Control</p>
            <h1 className="mt-3 text-3xl font-semibold text-slate-900">수강신청 승인</h1>
            <p className="mt-2 text-sm leading-6 text-slate-600">
              과목별 신청 대기 학생을 확인하고 승인 또는 거절을 빠르게 처리하세요.
            </p>
          </div>

          <div className="grid grid-cols-2 gap-2 sm:min-w-[220px]">
            <SummaryChip label="대기 신청" value={`${items.length}건`} />
            <SummaryChip label="운영 과목" value={`${courses.length}개`} />
          </div>
        </div>
      </header>

      <section className="grid gap-4 lg:grid-cols-[320px_minmax(0,1fr)]">
        <aside className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] backdrop-blur">
          <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Course Scope</p>
          <h2 className="mt-2 text-lg font-semibold text-slate-900">검토 대상 과목</h2>

          <label className="mt-4 block text-xs font-semibold uppercase tracking-wide text-slate-500">
            과목 선택
            <select
              value={selectedCourseId}
              onChange={(event) => {
                const value = Number(event.target.value)
                const nextCourseId = Number.isFinite(value) && value > 0 ? value : ''
                setSelectedCourseId(nextCourseId)
                if (nextCourseId === '') {
                  setItems([])
                }
              }}
              className="mt-2 w-full rounded-2xl border border-slate-200 bg-white px-3 py-2.5 text-sm text-slate-900 focus:border-slate-400 focus:outline-none"
            >
              <option value="">과목을 선택하세요</option>
              {courses.map((course) => (
                <option key={course.courseId} value={course.courseId}>
                  {course.name} ({course.courseCode})
                </option>
              ))}
            </select>
          </label>

          {selectedCourse ? (
            <div className="mt-4 rounded-2xl border border-slate-200 bg-slate-50 p-4">
              <p className="text-sm font-semibold text-slate-900">{selectedCourse.name}</p>
              <p className="mt-1 text-xs text-slate-500">코드: {selectedCourse.courseCode}</p>
              <p className="mt-1 text-xs text-slate-500">개설일: {formatDateTime(selectedCourse.createdAt)}</p>
            </div>
          ) : (
            <p className="mt-4 rounded-2xl border border-dashed border-slate-200 px-3 py-4 text-xs text-slate-500">
              과목을 선택하면 해당 과목의 신청 대기 목록이 표시됩니다.
            </p>
          )}

          {courses.length === 0 && (
            <div className="mt-4 rounded-2xl border border-dashed border-slate-200 px-3 py-4 text-xs text-slate-500">
              <p>운영 중인 과목이 없습니다. 먼저 과목을 개설해 주세요.</p>
              <button
                type="button"
                onClick={() => navigate('/dashboard')}
                className="mt-3 inline-flex rounded-full border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400"
              >
                대시보드로 이동
              </button>
            </div>
          )}
        </aside>

        <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] backdrop-blur sm:p-6">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Pending Queue</p>
              <h2 className="mt-2 text-lg font-semibold text-slate-900">승인 대기 목록</h2>
            </div>
            <button
              type="button"
              disabled={typeof selectedCourseId !== 'number' || loading}
              onClick={() => {
                if (typeof selectedCourseId === 'number') {
                  void loadPending(selectedCourseId)
                }
              }}
              className="rounded-full border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {loading ? '불러오는 중...' : '목록 새로고침'}
            </button>
          </div>

          {error && <p className="mt-4 rounded-xl bg-amber-100 px-3 py-2 text-sm text-amber-700">{error}</p>}

          {loading && <p className="mt-4 text-sm text-slate-500">대기 목록을 불러오는 중입니다...</p>}

          {!loading && items.length === 0 && (
            <p className="mt-5 rounded-2xl border border-dashed border-slate-200 px-4 py-8 text-center text-sm text-slate-500">
              대기 중인 신청이 없습니다.
            </p>
          )}

          {!loading && items.length > 0 && (
            <div className="mt-5 space-y-3">
              {items.map((item) => {
                const isActioning = actioningId === item.enrollmentId
                return (
                  <article
                    key={item.enrollmentId}
                    className="rounded-2xl border border-slate-200 bg-white px-4 py-4"
                  >
                    <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                      <div>
                        <p className="text-base font-semibold text-slate-900">{item.studentName}</p>
                        <div className="mt-2 flex flex-wrap gap-x-3 gap-y-1 text-xs text-slate-500">
                          <span>학교: {item.studentSchool ?? '-'}</span>
                          <span>학급: {item.studentClassInfo ?? '-'}</span>
                          <span>신청일: {formatDateTime(item.requestedAt)}</span>
                        </div>
                      </div>

                      <div className="flex shrink-0 flex-wrap gap-2">
                        <button
                          type="button"
                          disabled={isActioning}
                          onClick={() => void handleDecision(item.enrollmentId, 'APPROVE')}
                          className="rounded-full bg-sky-400/70 px-4 py-1.5 text-xs font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          {isActioning ? '처리 중...' : '승인'}
                        </button>
                        <button
                          type="button"
                          disabled={isActioning}
                          onClick={() => void handleDecision(item.enrollmentId, 'REJECT')}
                          className="rounded-full border border-rose-400/60 px-4 py-1.5 text-xs font-semibold text-rose-700 transition hover:border-rose-300 hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          거절
                        </button>
                      </div>
                    </div>
                  </article>
                )
              })}
            </div>
          )}
        </section>
      </section>
    </div>
  )
}

type SummaryChipProps = {
  label: string
  value: string
}

function SummaryChip({ label, value }: SummaryChipProps) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white px-3 py-2">
      <p className="text-[11px] uppercase tracking-[0.12em] text-slate-500">{label}</p>
      <p className="mt-1 text-base font-semibold text-slate-900">{value}</p>
    </div>
  )
}

const formatDateTime = (value: string): string => {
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

export default InstructorEnrollmentPage
