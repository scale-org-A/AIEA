import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { fetchStudentCourses } from '@/services/studentService'
import { extractHttpErrorMessage } from '@/services/httpError'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { StudentCourse, StudentCoursePagination } from '@/types/student'

const PAGE_SIZE = 6

function StudentCourseListPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()

  const effectiveRole = user?.role ?? role
  const canUsePage = effectiveRole === 'STUDENT'

  useDocumentTitle('강좌 리스트 | Audit Client')

  const [page, setPage] = useState(0)
  const [courses, setCourses] = useState<StudentCourse[]>([])
  const [pagination, setPagination] = useState<StudentCoursePagination | null>(null)
  const [loading, setLoading] = useState(false)

  const loadCourses = useCallback(async (nextPage: number) => {
    setLoading(true)
    try {
      const data = await fetchStudentCourses({ page: nextPage, size: PAGE_SIZE })
      setCourses(data.courses)
      setPagination(data.pagination)
    } catch (error: unknown) {
      const message = extractHttpErrorMessage(error, '강좌 목록 API 호출에 실패했습니다.')
      navigate('/error', { replace: true, state: { from: '/student/courses', message } })
    } finally {
      setLoading(false)
    }
  }, [navigate])

  useEffect(() => {
    void loadCourses(page)
  }, [loadCourses, page])

  const pageMeta = useMemo(() => {
    const currentPage = (pagination?.page ?? page) + 1
    const totalPages = Math.max(1, pagination?.totalPages ?? 1)
    const total = pagination?.total ?? courses.length
    return { currentPage, totalPages, total }
  }, [courses.length, page, pagination])

  if (!canUsePage) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="space-y-2 rounded-[24px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] sm:p-6">
        <p className="text-sm uppercase tracking-[0.2em] text-slate-500">Student</p>
        <h1 className="text-3xl font-semibold text-slate-900">수강 중인 강좌</h1>
        <p className="text-sm text-slate-500">
          강좌별 진도율, 담당 강사, 썸네일 정보를 확인할 수 있습니다.
        </p>
      </header>

      <section className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <p className="text-sm text-slate-600">
            총 <span className="font-semibold text-slate-900">{pageMeta.total}</span>개 강좌
          </p>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setPage((prev) => Math.max(prev - 1, 0))}
              disabled={loading || page <= 0}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm text-slate-700 transition hover:border-sky-200/80 disabled:cursor-not-allowed disabled:opacity-50"
            >
              이전
            </button>
            <span className="text-xs text-slate-500">
              {pageMeta.currentPage} / {pageMeta.totalPages}
            </span>
            <button
              type="button"
              onClick={() =>
                setPage((prev) => (prev + 1 < pageMeta.totalPages ? prev + 1 : prev))
              }
              disabled={loading || page + 1 >= pageMeta.totalPages}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm text-slate-700 transition hover:border-sky-200/80 disabled:cursor-not-allowed disabled:opacity-50"
            >
              다음
            </button>
          </div>
        </div>

        {loading && (
          <div className="mt-4 grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {Array.from({ length: 3 }).map((_, index) => (
              <article
                key={`skeleton-${index}`}
                className="animate-pulse rounded-xl border border-slate-200 bg-white p-4"
              >
                <div className="h-32 rounded-lg bg-slate-100" />
                <div className="mt-4 h-5 w-2/3 rounded bg-slate-100" />
                <div className="mt-2 h-4 w-1/2 rounded bg-slate-100" />
                <div className="mt-4 h-2 rounded bg-slate-100" />
              </article>
            ))}
          </div>
        )}

        {!loading && courses.length === 0 && (
          <div className="mt-6 rounded-xl border border-slate-200 bg-white p-6 text-center">
            <p className="text-sm text-slate-600">수강 중인 강좌가 없습니다.</p>
          </div>
        )}

        {!loading && courses.length > 0 && (
          <div className="mt-4 grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {courses.map((course) => (
              <CourseCard key={course.courseId} course={course} />
            ))}
          </div>
        )}
      </section>
    </div>
  )
}

function CourseCard({ course }: { course: StudentCourse }) {
  const progress = clampProgress(course.progress)

  return (
    <article className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
      <CourseThumbnail title={course.title} thumbnailUrl={course.thumbnailUrl} />

      <div className="mt-4 flex items-start justify-between gap-3">
        <div>
          <h2 className="line-clamp-2 text-base font-semibold text-slate-900">{course.title}</h2>
          <p className="mt-1 text-sm text-slate-500">강사: {course.instructorName}</p>
        </div>
        <span className="shrink-0 rounded-full bg-slate-100 px-2.5 py-1 text-xs font-semibold text-slate-700">
          {progress}%
        </span>
      </div>

      <div className="mt-4">
        <div className="h-2 w-full rounded-full bg-slate-100">
          <div className="h-2 rounded-full bg-sky-300/70 transition-all" style={{ width: `${progress}%` }} />
        </div>
      </div>

      <div className="mt-4">
        <Link
          to={`/student/courses/${course.courseId}`}
          className="inline-flex items-center rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-sky-200/80"
        >
          강좌 입장
        </Link>
      </div>
    </article>
  )
}

function CourseThumbnail({ title, thumbnailUrl }: { title: string; thumbnailUrl: string }) {
  const [isBroken, setIsBroken] = useState(false)

  if (!thumbnailUrl || isBroken) {
    return (
      <div className="flex h-36 items-center justify-center rounded-lg border border-slate-200 bg-slate-100 text-xs font-semibold uppercase tracking-wider text-slate-500">
        No Thumbnail
      </div>
    )
  }

  return (
    <img
      src={thumbnailUrl}
      alt={`${title} 썸네일`}
      onError={() => setIsBroken(true)}
      className="h-36 w-full rounded-lg border border-slate-200 object-cover"
      loading="lazy"
    />
  )
}

const clampProgress = (value: number) => {
  if (!Number.isFinite(value)) return 0
  return Math.max(0, Math.min(100, Math.round(value)))
}

export default StudentCourseListPage
