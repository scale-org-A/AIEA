import { useCallback, useEffect, useMemo, useState } from 'react'
import type { ChangeEvent, FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import GapRateDetailExplanationCard from '@/components/instructor/GapRateDetailExplanationCard'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import {
  ATTACHMENT_FILE_MAX_SIZE,
  buildFileSizeLimitMessage,
  extractHttpErrorMessage,
  isFileSizeExceeded,
} from '@/services/httpError'
import type { UserRole } from '@/types'
import {
  createInstructorCourse,
  deleteInstructorCourse,
  deleteInstructorPost,
  fetchInstructorDeviation,
  fetchGuidelines,
  fetchInstructorCourses,
  fetchInstructorJobs,
  fetchRuntimeConfig,
  recalculateInstructorPostGapRate,
  updateInstructorCourse,
} from '@/services/instructorService'
import type {
  Guideline,
  InstructorCourse,
  InstructorDeviationResponse,
  InstructorDeviationSeriesItem,
  InstructorJob,
  InstructorSttInspectionResult,
} from '@/types/instructor'

const roleTitle: Record<UserRole, string> = {
  STUDENT: '강의 목록',
  INSTRUCTOR: '내 강좌',
  ADMIN: '서비스 관리',
}

const roleDescription: Record<UserRole, string> = {
  STUDENT: '수강 중인 강의를 확인하고 학습을 이어가세요.',
  INSTRUCTOR: '오늘 처리할 업무를 한 화면에서 빠르게 관리하세요.',
  ADMIN: '서비스 전반 설정과 사용자 권한을 점검하세요.',
}

const jobStatusLabel: Record<InstructorJob['status'], string> = {
  QUEUED: '대기',
  PROCESSING: '처리 중',
  STT_COMPLETE: '전사 완료',
  ANALYZING: '분석 중',
  COMPLETED: '완료',
  FAILED: '실패',
}

const jobStatusTone: Record<InstructorJob['status'], string> = {
  QUEUED: 'bg-slate-200 text-slate-700',
  PROCESSING: 'bg-sky-100/55 text-sky-500',
  STT_COMPLETE: 'bg-indigo-100 text-indigo-700',
  ANALYZING: 'bg-sky-50/55 text-sky-500',
  COMPLETED: 'bg-emerald-100 text-emerald-700',
  FAILED: 'bg-rose-100 text-rose-700',
}

const TERMINAL_STATUSES: InstructorJob['status'][] = ['COMPLETED', 'FAILED']
const DATE_WINDOW_DAYS = 30

function DashboardPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()

  const [jobs, setJobs] = useState<InstructorJob[]>([])
  const [guidelines, setGuidelines] = useState<Guideline[]>([])
  const [courses, setCourses] = useState<InstructorCourse[]>([])
  const [runtimeDemoMode, setRuntimeDemoMode] = useState(false)
  const [loading, setLoading] = useState(false)

  const [actionBusyPostId, setActionBusyPostId] = useState<number | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const [actionSuccess, setActionSuccess] = useState<string | null>(null)
  const [openDetailPostId, setOpenDetailPostId] = useState<number | null>(null)
  const [inspectionByPostId, setInspectionByPostId] = useState<Record<number, InstructorSttInspectionResult>>({})

  const [courseName, setCourseName] = useState('')
  const [syllabusFile, setSyllabusFile] = useState<File | null>(null)
  const [syllabusFileError, setSyllabusFileError] = useState<string | null>(null)
  const [courseFileInputKey, setCourseFileInputKey] = useState(0)
  const [isCreatingCourse, setIsCreatingCourse] = useState(false)
  const [courseActionError, setCourseActionError] = useState<string | null>(null)
  const [courseActionSuccess, setCourseActionSuccess] = useState<string | null>(null)
  const [editingCourseId, setEditingCourseId] = useState<number | null>(null)
  const [editingCourseName, setEditingCourseName] = useState('')
  const [courseActionBusyCourseId, setCourseActionBusyCourseId] = useState<number | null>(null)
  const [deviation, setDeviation] = useState<InstructorDeviationResponse | null>(null)
  const [deviationLoading, setDeviationLoading] = useState(false)
  const [deviationError, setDeviationError] = useState<string | null>(null)
  const [deviationCourseFilter, setDeviationCourseFilter] = useState<number | 'all'>('all')
  const [deviationFrom, setDeviationFrom] = useState(() => formatDateInput(getDateDaysAgo(DATE_WINDOW_DAYS - 1)))
  const [deviationTo, setDeviationTo] = useState(() => formatDateInput(new Date()))

  const effectiveRole = user?.role ?? role

  useDocumentTitle(`대시보드 | ${effectiveRole ? roleTitle[effectiveRole] : '역할 미설정'}`)

  useEffect(() => {
    if (!effectiveRole) {
      navigate('/', { replace: true })
      return
    }

    if (effectiveRole === 'STUDENT') {
      navigate('/student/courses', { replace: true })
    }
  }, [effectiveRole, navigate])

  const loadInstructorData = useCallback(async () => {
    if (effectiveRole !== 'INSTRUCTOR') return

    setLoading(true)
    try {
      const [jobsRes, guides, courseList, runtimeConfig] = await Promise.all([
        fetchInstructorJobs({ page: 0, size: 5 }),
        fetchGuidelines(),
        fetchInstructorCourses(),
        fetchRuntimeConfig(),
      ])
      setJobs(jobsRes.jobs)
      setGuidelines(guides)
      setCourses(courseList)
      setDeviationCourseFilter((prev) =>
        prev === 'all' || courseList.some((course) => course.courseId === prev) ? prev : 'all',
      )
      setRuntimeDemoMode(runtimeConfig.demoMode)
    } catch (error: unknown) {
      const message = extractHttpErrorMessage(error, '강사 대시보드 API 호출에 실패했습니다.')
      navigate('/error', { replace: true, state: { from: '/dashboard', message } })
    } finally {
      setLoading(false)
    }
  }, [effectiveRole, navigate])

  useEffect(() => {
    void loadInstructorData()
  }, [loadInstructorData])

  const loadDeviation = useCallback(async () => {
    if (effectiveRole !== 'INSTRUCTOR') return

    if (deviationFrom > deviationTo) {
      setDeviationError('기간 설정이 올바르지 않습니다. 시작일은 종료일보다 이전이어야 합니다.')
      setDeviation(null)
      return
    }

    setDeviationLoading(true)
    setDeviationError(null)
    try {
      const response = await fetchInstructorDeviation({
        from: deviationFrom,
        to: deviationTo,
        courseId: deviationCourseFilter === 'all' ? undefined : deviationCourseFilter,
      })
      setDeviation(response)
    } catch (error: unknown) {
      setDeviation(null)
      setDeviationError(extractHttpErrorMessage(error, '괴리율 데이터를 불러오지 못했습니다.'))
    } finally {
      setDeviationLoading(false)
    }
  }, [effectiveRole, deviationCourseFilter, deviationFrom, deviationTo])

  useEffect(() => {
    void loadDeviation()
  }, [loadDeviation])

  const deleteJob = useCallback(
    async (job: InstructorJob) => {
      const ok = window.confirm(`"${job.title ?? '제목 없음'}" 작업을 삭제할까요?`)
      if (!ok) return

      setActionError(null)
      setActionSuccess(null)
      setActionBusyPostId(job.postId)
      try {
        await deleteInstructorPost(job.postId)
        setJobs((prev) => prev.filter((item) => item.postId !== job.postId))
        setInspectionByPostId((prev) => {
          const next = { ...prev }
          delete next[job.postId]
          return next
        })
        setOpenDetailPostId((prev) => (prev === job.postId ? null : prev))
        setActionSuccess('업로드 작업이 삭제되었습니다.')
      } catch (error: unknown) {
        setActionSuccess(null)
        setActionError(extractHttpErrorMessage(error, '업로드 작업 삭제에 실패했습니다.'))
      } finally {
        setActionBusyPostId(null)
      }
    },
    [],
  )

  const recalculateGapRate = useCallback(
    async (job: InstructorJob) => {
      const ok = window.confirm(`"${job.title ?? '제목 없음'}" 강의의 괴리율을 재산출할까요?`)
      if (!ok) return

      setActionError(null)
      setActionSuccess(null)
      setActionBusyPostId(job.postId)
      try {
        const inspection = await recalculateInstructorPostGapRate(job.postId)
        setInspectionByPostId((prev) => ({
          ...prev,
          [job.postId]: inspection,
        }))
        setOpenDetailPostId(job.postId)
        const [jobsRes] = await Promise.all([
          fetchInstructorJobs({ page: 0, size: 5 }),
          loadDeviation(),
        ])
        setJobs(jobsRes.jobs)
        setActionSuccess('괴리율 재산출이 완료되었습니다.')
      } catch (error: unknown) {
        setActionSuccess(null)
        setActionError(extractHttpErrorMessage(error, '괴리율 재산출에 실패했습니다.'))
      } finally {
        setActionBusyPostId(null)
      }
    },
    [loadDeviation],
  )

  const startEditCourse = useCallback((course: InstructorCourse) => {
    setCourseActionError(null)
    setCourseActionSuccess(null)
    setEditingCourseId(course.courseId)
    setEditingCourseName(course.name)
  }, [])

  const cancelEditCourse = useCallback(() => {
    setEditingCourseId(null)
    setEditingCourseName('')
  }, [])

  const saveEditCourse = useCallback(
    async (course: InstructorCourse) => {
      const nextName = editingCourseName.trim()
      if (!nextName) {
        setCourseActionSuccess(null)
        setCourseActionError('과목명은 공백일 수 없습니다.')
        return
      }

      setCourseActionError(null)
      setCourseActionSuccess(null)
      setCourseActionBusyCourseId(course.courseId)
      try {
        const updated = await updateInstructorCourse(course.courseId, { name: nextName })
        setCourses((prev) =>
          prev.map((item) =>
            item.courseId === course.courseId
              ? {
                  ...item,
                  name: updated.name,
                }
              : item,
          ),
        )
        setEditingCourseId(null)
        setEditingCourseName('')
        setCourseActionSuccess('과목명이 수정되었습니다.')
      } catch (error: unknown) {
        setCourseActionSuccess(null)
        setCourseActionError(extractHttpErrorMessage(error, '과목 수정에 실패했습니다.'))
      } finally {
        setCourseActionBusyCourseId(null)
      }
    },
    [editingCourseName],
  )

  const removeCourse = useCallback(
    async (course: InstructorCourse) => {
      const ok = window.confirm(`"${course.name}" 과목을 삭제할까요?`)
      if (!ok) return

      setCourseActionError(null)
      setCourseActionSuccess(null)
      setCourseActionBusyCourseId(course.courseId)
      try {
        await deleteInstructorCourse(course.courseId)
        setCourses((prev) => prev.filter((item) => item.courseId !== course.courseId))
        setCourseActionError(null)
        setCourseActionSuccess('과목이 삭제되었습니다.')
        if (editingCourseId === course.courseId) {
          setEditingCourseId(null)
          setEditingCourseName('')
        }
      } catch (error: unknown) {
        setCourseActionSuccess(null)
        setCourseActionError(extractHttpErrorMessage(error, '과목 삭제에 실패했습니다.'))
      } finally {
        setCourseActionBusyCourseId(null)
      }
    },
    [editingCourseId],
  )

  const handleCourseFileChange = useCallback((event: ChangeEvent<HTMLInputElement>) => {
    const nextFile = event.target.files?.[0] ?? null
    if (nextFile && isFileSizeExceeded(nextFile, ATTACHMENT_FILE_MAX_SIZE)) {
      setSyllabusFile(null)
      setSyllabusFileError(buildFileSizeLimitMessage('강의계획서', ATTACHMENT_FILE_MAX_SIZE))
      setCourseActionError(null)
      setCourseActionSuccess(null)
      return
    }

    setSyllabusFile(nextFile)
    setSyllabusFileError(null)
    setCourseActionError(null)
    setCourseActionSuccess(null)
  }, [])

  const createCourse = useCallback(
    async (event: FormEvent<HTMLFormElement>) => {
      event.preventDefault()
      const nextName = courseName.trim()

      if (!nextName) {
        setCourseActionSuccess(null)
        setCourseActionError('과목명을 입력해 주세요.')
        return
      }

      if (!syllabusFile) {
        setCourseActionSuccess(null)
        setCourseActionError('강의계획서 파일을 첨부해 주세요.')
        return
      }

      if (syllabusFileError) {
        setCourseActionSuccess(null)
        setCourseActionError(syllabusFileError)
        return
      }

      setCourseActionError(null)
      setCourseActionSuccess(null)
      setIsCreatingCourse(true)
      try {
        const created = await createInstructorCourse({
          name: nextName,
          syllabusFile,
        })
        setCourses((prev) => [created, ...prev.filter((course) => course.courseId !== created.courseId)])
        setCourseName('')
        setSyllabusFile(null)
        setSyllabusFileError(null)
        setCourseFileInputKey((prev) => prev + 1)
        setCourseActionSuccess(
          `과목이 개설되었습니다. 코드: ${created.courseCode} · 학습목표 ${created.learningObjectives.length}개`,
        )
      } catch (error: unknown) {
        setCourseActionError(extractHttpErrorMessage(error, '과목 개설에 실패했습니다.'))
      } finally {
        setIsCreatingCourse(false)
      }
    },
    [courseName, syllabusFile, syllabusFileError],
  )

  const processingJobs = useMemo(
    () => jobs.filter((job) => !TERMINAL_STATUSES.includes(job.status)).length,
    [jobs],
  )
  const completedJobs = useMemo(() => jobs.filter((job) => job.status === 'COMPLETED').length, [jobs])
  const failedJobs = useMemo(() => jobs.filter((job) => job.status === 'FAILED').length, [jobs])
  const deviationSummary = useMemo(
    () =>
      deviation?.summary ?? {
        lectureCount: 0,
        avgAlignmentScore: 0,
        avgGapRate: 0,
      },
    [deviation],
  )
  const deviationSeries = deviation?.series ?? []

  const syllabusAccept = runtimeDemoMode
    ? '.pdf,application/pdf,.png,image/png'
    : '.pdf,application/pdf'

  if (!effectiveRole) return null
  if (effectiveRole === 'STUDENT') return null

  if (effectiveRole === 'ADMIN') {
    return (
      <div className="space-y-8 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
        <header className="rounded-[26px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-7 shadow-[0_20px_48px_-28px_rgba(15,23,42,0.18)]">
          <p className="text-xs uppercase tracking-[0.24em] text-slate-500">Overview</p>
          <h1 className="mt-3 text-3xl font-semibold text-slate-900">{roleTitle[effectiveRole]}</h1>
          <p className="mt-2 text-sm text-slate-600">{roleDescription[effectiveRole]}</p>
        </header>

        <div className="grid gap-4 md:grid-cols-3">
          {[
            { title: '강사 승인', desc: '강사 승인 요청 대기열을 검토합니다.', to: '/admin/teacher-approvals' },
            { title: '인증 로그', desc: '로그인과 인가 이벤트를 추적합니다.', to: '/admin/auth-logs' },
            { title: '스토리지 정책', desc: '업로드 파일 보관 정책을 확인합니다.', to: '/dashboard' },
          ].map((item) => (
            <article
              key={item.title}
              className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-[0_16px_36px_-24px_rgba(15,23,42,0.14)] backdrop-blur"
            >
              <h3 className="text-lg font-semibold text-slate-900">{item.title}</h3>
              <p className="mt-2 text-sm text-slate-600">{item.desc}</p>
              <button
                type="button"
                onClick={() => navigate(item.to)}
                className="mt-4 inline-flex items-center justify-center rounded-full border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 transition hover:border-slate-400 hover:bg-slate-100"
              >
                열람하기
              </button>
            </article>
          ))}
        </div>
      </div>
    )
  }

  return (
    <div className="space-y-7 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="relative overflow-hidden rounded-[28px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-6 shadow-[0_24px_60px_-34px_rgba(15,23,42,0.2)] sm:p-8">
        <div className="pointer-events-none absolute -right-24 -top-20 h-60 w-60 rounded-full bg-sky-400/10 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-24 left-12 h-56 w-56 rounded-full bg-sky-400/10 blur-3xl" />

        <div className="relative flex flex-col gap-6">
          <div>
            <p className="text-xs uppercase tracking-[0.24em] text-slate-500">Instructor Workspace</p>
            <h1 className="mt-3 text-3xl font-semibold text-slate-900 sm:text-4xl">{roleTitle[effectiveRole]}</h1>
            <p className="mt-3 max-w-2xl text-sm leading-6 text-slate-600">{roleDescription[effectiveRole]}</p>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => navigate('/instructor/enrollments')}
              className="inline-flex items-center justify-center rounded-full bg-sky-400/70 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85"
            >
              수강 승인 바로가기
            </button>
            <button
              type="button"
              onClick={() => navigate('/instructor/qna')}
              className="inline-flex items-center justify-center rounded-full border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 transition hover:border-slate-300 hover:bg-slate-100"
            >
              Q&A 처리 바로가기
            </button>
            <button
              type="button"
              disabled={loading || deviationLoading}
              onClick={() => {
                void loadInstructorData()
                void loadDeviation()
              }}
              className="inline-flex items-center justify-center rounded-full border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 transition hover:border-slate-400 hover:bg-slate-100 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {loading || deviationLoading ? '새로고침 중...' : '데이터 새로고침'}
            </button>
          </div>
        </div>
      </header>

      <section className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        <MetricCard
          label="운영 과목"
          value={`${courses.length}개`}
          hint={courses.length > 0 ? `가장 최근 생성: ${formatDateTime(courses[0].createdAt)}` : '개설된 과목이 없습니다.'}
        />
        <MetricCard
          label="처리 중 작업"
          value={`${processingJobs}건`}
          hint={processingJobs > 0 ? '업로드/분석 프로세스가 진행 중입니다.' : '현재 대기 중인 작업이 없습니다.'}
        />
        <MetricCard
          label="완료 작업"
          value={`${completedJobs}건`}
          hint={completedJobs > 0 ? '완료된 작업 제목을 점검해 최신성을 유지하세요.' : '아직 완료된 작업이 없습니다.'}
        />
        <MetricCard
          label="실패 작업"
          value={`${failedJobs}건`}
          hint={failedJobs > 0 ? '실패 작업은 제목/파일 상태를 확인해 재등록하세요.' : '실패 작업이 없습니다.'}
          tone={failedJobs > 0 ? 'warning' : 'default'}
        />
      </section>

      <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] backdrop-blur sm:p-6">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div>
            <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Syllabus Deviation</p>
            <h2 className="mt-2 text-xl font-semibold text-slate-900">강의계획서 일치율 추이</h2>
            <p className="mt-2 text-sm text-slate-500">강의계획서 학습목표 대비 수업 일치율/괴리율을 기간별로 확인합니다.</p>
          </div>
          <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-4">
            <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
              과목
              <select
                value={String(deviationCourseFilter)}
                onChange={(event) => {
                  const next = event.target.value
                  setDeviationCourseFilter(next === 'all' ? 'all' : Number(next))
                  setDeviationError(null)
                }}
                className="mt-1 block w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 focus:border-slate-400 focus:outline-none"
              >
                <option value="all">전체 과목</option>
                {courses.map((course) => (
                  <option key={course.courseId} value={course.courseId}>
                    {course.name}
                  </option>
                ))}
              </select>
            </label>

            <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
              시작일
              <input
                type="date"
                value={deviationFrom}
                onChange={(event) => {
                  setDeviationFrom(event.target.value)
                  setDeviationError(null)
                }}
                className="mt-1 block w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 focus:border-slate-400 focus:outline-none"
              />
            </label>

            <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
              종료일
              <input
                type="date"
                value={deviationTo}
                onChange={(event) => {
                  setDeviationTo(event.target.value)
                  setDeviationError(null)
                }}
                className="mt-1 block w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 focus:border-slate-400 focus:outline-none"
              />
            </label>

            <button
              type="button"
              onClick={() => void loadDeviation()}
              disabled={deviationLoading}
              className="mt-[18px] inline-flex h-[42px] items-center justify-center rounded-xl border border-slate-300 px-4 text-sm font-semibold text-slate-700 transition hover:border-slate-400 hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {deviationLoading ? '조회 중...' : '괴리율 조회'}
            </button>
          </div>
        </div>

        {deviationError && (
          <p className="mt-4 rounded-xl bg-amber-100 px-3 py-2 text-sm text-amber-700">{deviationError}</p>
        )}

        <div className="mt-5 grid gap-3 sm:grid-cols-3">
          <MetricCard
            label="분석 강의 수"
            value={`${deviationSummary.lectureCount}건`}
            hint="선택한 기간/과목 조건에서 분석된 강의 수"
          />
          <MetricCard
            label="평균 일치율"
            value={`${deviationSummary.avgAlignmentScore}%`}
            hint="강의계획서 학습목표와의 평균 일치 수준"
          />
          <MetricCard
            label="평균 괴리율"
            value={`${deviationSummary.avgGapRate}%`}
            hint="일치율과 반대 지표 (100 - 일치율)"
            tone={deviationSummary.avgGapRate >= 50 ? 'warning' : 'default'}
          />
        </div>

        <div className="mt-5">
          <DeviationTrendChart series={deviationSeries} loading={deviationLoading} />
        </div>
      </section>

      <section className="grid gap-5 xl:grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)]">
        <article className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] backdrop-blur sm:p-6">
          <div className="flex items-center justify-between gap-4">
            <div>
              <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Course Setup</p>
              <h2 className="mt-2 text-xl font-semibold text-slate-900">과목 개설</h2>
            </div>
            {loading && <span className="text-xs text-slate-500">동기화 중...</span>}
          </div>

          <form className="mt-5 space-y-4" onSubmit={createCourse}>
            <label className="block space-y-2 text-sm font-medium text-slate-700">
              과목명
              <input
                value={courseName}
                onChange={(event) => {
                  setCourseName(event.target.value)
                  setCourseActionError(null)
                  setCourseActionSuccess(null)
                }}
                placeholder="예) 데이터 시각화 입문"
                className="w-full rounded-2xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none"
              />
            </label>

            <label className="block space-y-2 text-sm font-medium text-slate-700">
              강의계획서
              <input
                key={courseFileInputKey}
                type="file"
                accept={syllabusAccept}
                onChange={handleCourseFileChange}
                className="w-full rounded-2xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-700 file:mr-3 file:rounded-full file:border-0 file:bg-sky-100/55 file:px-3 file:py-1.5 file:text-xs file:font-semibold file:text-sky-500"
              />
            </label>

            <p className="text-xs text-slate-500">강의계획서는 10MB 이하만 업로드할 수 있습니다.</p>
            {syllabusFileError && <p className="text-xs text-amber-700">{syllabusFileError}</p>}
            <p className="text-xs text-slate-500">
              {runtimeDemoMode ? '데모 모드: PDF 또는 PNG 업로드 가능' : 'PDF 파일만 업로드 가능'}
            </p>
            <p className="text-xs text-slate-500">
              업로드 후에는 courseCode, name, learningObjectives 기준으로 과목이 바로 표시됩니다.
            </p>

            <button
              type="submit"
              disabled={isCreatingCourse}
              className="inline-flex w-full items-center justify-center rounded-full bg-sky-400/70 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {isCreatingCourse ? '과목 개설 중...' : '과목 개설하기'}
            </button>
          </form>

          {courseActionError && <p className="mt-4 text-sm text-amber-700">{courseActionError}</p>}
          {courseActionSuccess && <p className="mt-4 text-sm text-emerald-700">{courseActionSuccess}</p>}

          <div className="mt-6 space-y-3">
            <div className="flex items-center justify-between">
              <p className="text-sm font-semibold text-slate-700">내 과목 목록</p>
              <p className="text-xs text-slate-500">총 {courses.length}개</p>
            </div>

            {courses.length > 0 ? (
              <div className="max-h-[340px] space-y-2 overflow-y-auto pr-1">
                {courses.map((course) => {
                  const isEditingCourse = editingCourseId === course.courseId
                  const isCourseBusy = courseActionBusyCourseId === course.courseId

                  if (isEditingCourse) {
                    return (
                      <div
                        key={course.courseId}
                        className="rounded-2xl border border-slate-200 bg-slate-50 px-4 py-3"
                      >
                        <label className="block space-y-2 text-xs font-semibold uppercase tracking-wide text-slate-500">
                          과목명 수정
                          <input
                            value={editingCourseName}
                            onChange={(event) => {
                              setEditingCourseName(event.target.value)
                              setCourseActionError(null)
                              setCourseActionSuccess(null)
                            }}
                            className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-900 focus:border-slate-400 focus:outline-none"
                          />
                        </label>
                        <p className="mt-2 text-xs text-slate-500">
                          코드: {course.courseCode} · 학습목표 {course.learningObjectives.length}개
                        </p>
                        <div className="mt-3 flex flex-wrap gap-2">
                          <button
                            type="button"
                            onClick={() => void saveEditCourse(course)}
                            disabled={isCourseBusy}
                            className="rounded-full bg-sky-400/70 px-4 py-1.5 text-xs font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-60"
                          >
                            {isCourseBusy ? '저장 중...' : '저장'}
                          </button>
                          <button
                            type="button"
                            onClick={cancelEditCourse}
                            disabled={isCourseBusy}
                            className="rounded-full border border-slate-300 px-4 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 disabled:cursor-not-allowed disabled:opacity-60"
                          >
                            취소
                          </button>
                        </div>
                      </div>
                    )
                  }

                  return (
                    <div
                      key={course.courseId}
                      className="rounded-2xl border border-slate-200 bg-slate-50 px-4 py-3"
                    >
                      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                        <button
                          type="button"
                          onClick={() => navigate(`/instructor/recording?courseId=${course.courseId}`)}
                          className="min-w-0 flex-1 text-left transition focus:outline-none focus-visible:rounded-xl focus-visible:ring-2 focus-visible:ring-sky-300/70"
                        >
                          <p className="truncate text-sm font-semibold text-slate-900">{course.name}</p>
                          <div className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-slate-500">
                            <span>코드: {course.courseCode}</span>
                            <span>개설일: {formatDateTime(course.createdAt)}</span>
                          </div>
                          <p className="mt-2 line-clamp-2 text-xs text-slate-500">
                            {course.learningObjectives.length > 0
                              ? `학습목표: ${summarizeLearningObjectives(course.learningObjectives)}`
                              : '학습목표가 아직 없습니다.'}
                          </p>
                        </button>

                        <div className="flex shrink-0 flex-wrap items-center gap-2">
                          <button
                            type="button"
                            onClick={() => startEditCourse(course)}
                            disabled={isCourseBusy}
                            className="rounded-full border border-slate-300 px-4 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 disabled:cursor-not-allowed disabled:opacity-60"
                          >
                            수정
                          </button>
                          <button
                            type="button"
                            onClick={() => void removeCourse(course)}
                            disabled={isCourseBusy}
                            className="rounded-full border border-rose-400/50 px-4 py-1.5 text-xs font-semibold text-rose-700 transition hover:border-rose-300 hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-60"
                          >
                            삭제
                          </button>
                        </div>
                      </div>
                    </div>
                  )
                })}
              </div>
            ) : (
              !loading && (
                <p className="rounded-2xl border border-dashed border-slate-200 px-4 py-6 text-center text-sm text-slate-500">
                  개설된 과목이 없습니다.
                </p>
              )
            )}
          </div>
        </article>

        <article className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] backdrop-blur sm:p-6">
          <div className="flex items-start justify-between gap-4">
            <div>
              <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Post Pipeline</p>
              <h2 className="mt-2 text-xl font-semibold text-slate-900">최근 업로드 작업</h2>
              <p className="mt-2 text-sm text-slate-500">수정과 삭제를 한 화면에서 처리할 수 있습니다.</p>
            </div>
            {loading && <span className="text-xs text-slate-500">동기화 중...</span>}
          </div>

          {actionError && <p className="mt-4 rounded-xl bg-amber-100 px-3 py-2 text-sm text-amber-700">{actionError}</p>}
          {actionSuccess && <p className="mt-4 rounded-xl bg-emerald-100 px-3 py-2 text-sm text-emerald-700">{actionSuccess}</p>}

          <div className="mt-5 space-y-3">
            {jobs.map((job) => {
              const isBusy = actionBusyPostId === job.postId

              return (
                <div
                  key={job.postId}
                  className="rounded-2xl border border-slate-200 bg-slate-50 px-4 py-4"
                >
                  <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-semibold text-slate-900">{job.title ?? '제목 없음'}</p>

                      <div className="mt-2 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                        <span className={["rounded-full px-2.5 py-1 font-semibold", jobStatusTone[job.status]].join(' ')}>
                          {jobStatusLabel[job.status]}
                        </span>
                        <span>postId: {job.postId}</span>
                        <span>등록: {formatDateTime(job.createdAt ?? '')}</span>
                        {job.completedAt && <span>완료: {formatDateTime(job.completedAt)}</span>}
                      </div>

                      {typeof job.progress === 'number' && (
                        <div className="mt-3 space-y-1">
                          <div className="h-1.5 overflow-hidden rounded-full bg-slate-200">
                            <div
                              className="h-full rounded-full bg-sky-300/85"
                              style={{ width: `${Math.max(0, Math.min(100, job.progress))}%` }}
                            />
                          </div>
                          <p className="text-xs text-slate-500">진행률 {Math.max(0, Math.min(100, job.progress))}%</p>
                        </div>
                      )}
                    </div>

                    <div className="flex shrink-0 flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={() => void recalculateGapRate(job)}
                        disabled={isBusy}
                        className="rounded-full border border-indigo-300 px-4 py-1.5 text-xs font-semibold text-indigo-700 transition hover:border-indigo-400 hover:bg-indigo-50 disabled:cursor-not-allowed disabled:opacity-60"
                      >
                        괴리율 재산출
                      </button>
                      <button
                        type="button"
                        onClick={() => setOpenDetailPostId((prev) => (prev === job.postId ? null : job.postId))}
                        disabled={isBusy}
                        className="rounded-full border border-slate-300 px-4 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
                      >
                        {openDetailPostId === job.postId ? '세부사항 닫기' : '세부사항'}
                      </button>
                      <button
                        type="button"
                        onClick={() => navigate(`/instructor/posts/${job.postId}/edit`)}
                        disabled={isBusy}
                        className="rounded-full border border-slate-300 px-4 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 disabled:cursor-not-allowed disabled:opacity-60"
                      >
                        수정
                      </button>
                      <button
                        type="button"
                        onClick={() => void deleteJob(job)}
                        disabled={isBusy}
                        className="rounded-full border border-rose-400/50 px-4 py-1.5 text-xs font-semibold text-rose-700 transition hover:border-rose-300 hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-60"
                      >
                        삭제
                      </button>
                    </div>
                  </div>

                  {openDetailPostId === job.postId && (
                    <GapRateDetailExplanationCard
                      inspection={inspectionByPostId[job.postId] ?? null}
                      isLoading={isBusy}
                    />
                  )}
                </div>
              )
            })}

            {jobs.length === 0 && !loading && (
              <p className="rounded-2xl border border-dashed border-slate-200 px-4 py-8 text-center text-sm text-slate-500">
                최근 업로드 작업이 없습니다.
              </p>
            )}
          </div>
        </article>
      </section>

      <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] backdrop-blur sm:p-6">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Guide Library</p>
            <h2 className="mt-2 text-xl font-semibold text-slate-900">가이드라인</h2>
          </div>
          <span className="text-xs text-slate-500">총 {guidelines.length}개</span>
        </div>

        <div className="mt-5 grid gap-3 md:grid-cols-2 xl:grid-cols-3">
          {guidelines.map((guide) => (
            <article
              key={guide.id}
              className="rounded-2xl border border-slate-200 bg-slate-50 p-4"
            >
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{guide.category}</p>
              <p className="mt-2 text-sm font-semibold text-slate-900">{guide.title}</p>
              <p className="mt-2 text-xs text-slate-500">체크포인트 {guide.checkpointCount ?? 0}개</p>
              {guide.requiredTopics && guide.requiredTopics.length > 0 && (
                <p className="mt-2 line-clamp-2 text-xs text-slate-500">
                  핵심 주제: {guide.requiredTopics.slice(0, 3).join(', ')}
                </p>
              )}
              {guide.isDefault && (
                <span className="mt-3 inline-flex rounded-full bg-sky-100/55 px-2.5 py-1 text-[11px] font-semibold text-sky-500">
                  기본 가이드
                </span>
              )}
            </article>
          ))}

          {guidelines.length === 0 && !loading && (
            <p className="rounded-2xl border border-dashed border-slate-200 px-4 py-8 text-center text-sm text-slate-500 md:col-span-2 xl:col-span-3">
              등록된 가이드라인이 없습니다.
            </p>
          )}
        </div>
      </section>
    </div>
  )
}

type DeviationTrendChartProps = {
  series: InstructorDeviationSeriesItem[]
  loading: boolean
}

function DeviationTrendChart({ series, loading }: DeviationTrendChartProps) {
  if (loading) {
    return (
      <div className="rounded-2xl border border-slate-200 bg-slate-50 px-4 py-10 text-center text-sm text-slate-500">
        괴리율 데이터를 불러오는 중입니다...
      </div>
    )
  }

  if (series.length === 0) {
    return (
      <div className="rounded-2xl border border-dashed border-slate-200 px-4 py-10 text-center text-sm text-slate-500">
        선택한 조건에서 분석 완료된 강의가 없습니다.
      </div>
    )
  }

  const maxY = 100
  const graphHeight = 56
  const graphWidth = 100
  const x = (index: number) => (series.length === 1 ? graphWidth / 2 : (index / (series.length - 1)) * graphWidth)
  const y = (value: number) => graphHeight - (Math.max(0, Math.min(maxY, value)) / maxY) * graphHeight

  const alignmentPoints = series.map((item, index) => `${x(index)},${y(item.alignmentScore)}`).join(' ')
  const gapPoints = series.map((item, index) => `${x(index)},${y(item.gapRate)}`).join(' ')
  const latest = series[series.length - 1]

  return (
    <article className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
      <div className="flex flex-wrap items-center gap-3 text-xs text-slate-600">
        <span className="inline-flex items-center gap-1">
          <span className="h-2 w-2 rounded-full bg-emerald-500" />
          일치율
        </span>
        <span className="inline-flex items-center gap-1">
          <span className="h-2 w-2 rounded-full bg-rose-400" />
          괴리율
        </span>
        <span className="rounded-full bg-white px-2 py-1 text-slate-500 ring-1 ring-slate-200">
          최근 강의: {latest.lectureTitle || '제목 없음'} ({formatDateLabel(latest.recordedAt)})
        </span>
      </div>

      <div className="mt-4 overflow-x-auto">
        <svg viewBox={`0 0 ${graphWidth} ${graphHeight + 8}`} className="h-44 w-full min-w-[560px]">
          <line x1="0" y1={graphHeight} x2={graphWidth} y2={graphHeight} stroke="#cbd5e1" strokeWidth="0.6" />
          <line x1="0" y1={graphHeight / 2} x2={graphWidth} y2={graphHeight / 2} stroke="#e2e8f0" strokeWidth="0.4" />
          <line x1="0" y1="0" x2={graphWidth} y2="0" stroke="#e2e8f0" strokeWidth="0.4" />

          <polyline fill="none" stroke="#10b981" strokeWidth="1.5" points={alignmentPoints} />
          <polyline fill="none" stroke="#fb7185" strokeWidth="1.5" points={gapPoints} />

          {series.map((item, index) => (
            <g key={item.postId}>
              <circle cx={x(index)} cy={y(item.alignmentScore)} r="1.3" fill="#10b981" />
              <circle cx={x(index)} cy={y(item.gapRate)} r="1.3" fill="#fb7185" />
            </g>
          ))}
        </svg>
      </div>

      <div className="mt-3 grid gap-2 md:grid-cols-2 xl:grid-cols-3">
        {series.slice(Math.max(0, series.length - 6)).map((item) => (
          <div key={item.postId} className="rounded-xl bg-white px-3 py-2 text-xs text-slate-600 ring-1 ring-slate-200">
            <p className="truncate font-semibold text-slate-700">{item.lectureTitle || '제목 없음'}</p>
            <p className="mt-1">{formatDateLabel(item.recordedAt)}</p>
            <p className="mt-1">일치율 {item.alignmentScore}% / 괴리율 {item.gapRate}%</p>
          </div>
        ))}
      </div>
    </article>
  )
}

type MetricCardProps = {
  label: string
  value: string
  hint: string
  tone?: 'default' | 'warning'
}

function MetricCard({ label, value, hint, tone = 'default' }: MetricCardProps) {
  return (
    <article
      className={[
        'rounded-2xl border p-4 shadow-[0_12px_30px_-18px_rgba(15,23,42,0.14)] backdrop-blur',
        tone === 'warning'
          ? 'border-rose-400/40 bg-rose-50'
          : 'border-slate-200/80 bg-white',
      ].join(' ')}
    >
      <p className="text-xs uppercase tracking-[0.18em] text-slate-500">{label}</p>
      <p className="mt-3 text-2xl font-semibold text-slate-900">{value}</p>
      <p className="mt-2 text-xs text-slate-500">{hint}</p>
    </article>
  )
}

function summarizeLearningObjectives(objectives: string[]) {
  const normalized = objectives.map((item) => item.trim()).filter(Boolean)
  if (normalized.length === 0) return '없음'
  if (normalized.length === 1) return normalized[0]
  if (normalized.length === 2) return normalized.join(' · ')
  return `${normalized.slice(0, 2).join(' · ')} 외 ${normalized.length - 2}개`
}

function getDateDaysAgo(days: number): Date {
  const base = new Date()
  base.setDate(base.getDate() - days)
  return base
}

function formatDateInput(value: Date): string {
  const adjusted = new Date(value.getTime() - value.getTimezoneOffset() * 60000)
  return adjusted.toISOString().slice(0, 10)
}

const formatDateLabel = (value: string): string => {
  if (!value) return '-'

  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value

  return date.toLocaleDateString('ko-KR', {
    month: '2-digit',
    day: '2-digit',
  })
}

const formatDateTime = (value: string): string => {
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

export default DashboardPage
