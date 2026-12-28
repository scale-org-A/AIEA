import { useCallback, useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { Navigate, useNavigate, useParams } from 'react-router-dom'
import LearningObjectiveEditor from '@/components/instructor/LearningObjectiveEditor'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { extractHttpErrorMessage } from '@/services/httpError'
import {
  fetchInstructorCourses,
  fetchInstructorPostDetail,
  updateInstructorPost,
} from '@/services/instructorService'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { InstructorCourse, InstructorPostDetail } from '@/types/instructor'

function InstructorPostEditPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()
  const { postId } = useParams<{ postId: string }>()

  const effectiveRole = user?.role ?? role
  const canUsePage = effectiveRole === 'INSTRUCTOR'
  const parsedPostId = useMemo(() => Number(postId), [postId])
  const hasValidPostId = Number.isInteger(parsedPostId) && parsedPostId > 0

  useDocumentTitle('포스팅 수정 | Audit Client')

  const [post, setPost] = useState<InstructorPostDetail | null>(null)
  const [courses, setCourses] = useState<InstructorCourse[]>([])
  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [courseId, setCourseId] = useState('')
  const [learningObjectives, setLearningObjectives] = useState<string[]>([''])

  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [submitError, setSubmitError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [reloadToken, setReloadToken] = useState(0)

  useEffect(() => {
    if (!canUsePage || !hasValidPostId) return

    let cancelled = false
    const loadFormData = async () => {
      setLoading(true)
      setLoadError(null)
      setSubmitError(null)
      try {
        const [postDetail, nextCourses] = await Promise.all([
          fetchInstructorPostDetail(parsedPostId),
          fetchInstructorCourses(),
        ])
        if (cancelled) return

        setPost(postDetail)
        setCourses(nextCourses)
        setTitle(postDetail.title ?? '')
        setContent(postDetail.content ?? '')
        setLearningObjectives(postDetail.learningObjectives?.length ? postDetail.learningObjectives : [''])

        const postCourseExists = nextCourses.some((course) => course.courseId === postDetail.courseId)
        if (postCourseExists) {
          setCourseId(String(postDetail.courseId))
        } else if (nextCourses.length > 0) {
          setCourseId(String(nextCourses[0].courseId))
        } else {
          setCourseId('')
        }
      } catch (error: unknown) {
        if (cancelled) return
        setLoadError(extractHttpErrorMessage(error, '포스팅 정보를 불러오지 못했습니다.'))
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    void loadFormData()
    return () => {
      cancelled = true
    }
  }, [canUsePage, hasValidPostId, parsedPostId, reloadToken])

  useEffect(() => {
    const selectedCourse = courses.find((course) => String(course.courseId) === courseId)
    if (!selectedCourse) return
    setLearningObjectives(selectedCourse.learningObjectives.length > 0 ? selectedCourse.learningObjectives : [''])
  }, [courseId, courses])

  const handleSubmit = useCallback(
    async (event: FormEvent<HTMLFormElement>) => {
      event.preventDefault()
      if (!hasValidPostId) return

      setSubmitError(null)
      const nextTitle = title.trim()
      const nextContent = content.trim()
      const nextCourseId = Number(courseId)
      const nextLearningObjectives = sanitizeLearningObjectives(learningObjectives)

      if (!nextTitle || !nextContent) {
        setSubmitError('제목과 내용은 공백만 입력할 수 없습니다.')
        return
      }
      if (!courseId) {
        setSubmitError('과목을 선택해 주세요.')
        return
      }
      if (
        !Number.isInteger(nextCourseId) ||
        nextCourseId <= 0 ||
        !courses.some((course) => course.courseId === nextCourseId)
      ) {
        setSubmitError('유효한 과목을 선택해 주세요.')
        return
      }

      if (nextLearningObjectives.length === 0) {
        setSubmitError('학습목표를 1개 이상 입력해 주세요.')
        return
      }

      setIsSubmitting(true)
      try {
        await updateInstructorPost(parsedPostId, {
          title: nextTitle,
          content: nextContent,
          courseId: nextCourseId,
          learningObjectives: nextLearningObjectives,
        })
        navigate('/dashboard', { replace: true })
      } catch (error: unknown) {
        setSubmitError(extractHttpErrorMessage(error, '포스팅 수정에 실패했습니다.'))
      } finally {
        setIsSubmitting(false)
      }
    },
    [courseId, courses, content, hasValidPostId, learningObjectives, navigate, parsedPostId, title],
  )

  if (!canUsePage || !hasValidPostId) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="relative overflow-hidden rounded-[26px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-6 shadow-[0_20px_50px_-30px_rgba(15,23,42,0.2)] sm:p-8">
        <div className="pointer-events-none absolute -right-16 top-0 h-44 w-44 rounded-full bg-sky-400/10 blur-3xl" />
        <div className="relative">
          <p className="text-xs uppercase tracking-[0.24em] text-slate-500">Post Editor</p>
          <h1 className="mt-3 text-3xl font-semibold text-slate-900">포스팅 수정</h1>
          <p className="mt-2 text-sm leading-6 text-slate-600">
            제목, 내용, 연결 과목을 한 번에 수정할 수 있습니다.
          </p>
        </div>
      </header>

      <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] backdrop-blur sm:p-6">
        {loading && <p className="text-sm text-slate-500">포스팅 정보를 불러오는 중입니다...</p>}

        {!loading && loadError && (
          <div className="space-y-4">
            <p className="rounded-xl bg-amber-100 px-3 py-2 text-sm text-amber-700">{loadError}</p>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => setReloadToken((prev) => prev + 1)}
                className="rounded-full border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700 transition hover:border-slate-400"
              >
                다시 시도
              </button>
              <button
                type="button"
                onClick={() => navigate('/dashboard')}
                className="rounded-full border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700 transition hover:border-slate-400"
              >
                대시보드로 이동
              </button>
            </div>
          </div>
        )}

        {!loading && !loadError && (
          <form className="space-y-4" onSubmit={handleSubmit}>
            <div className="grid gap-3 rounded-2xl border border-slate-200 bg-slate-50 px-4 py-3 text-xs text-slate-600 sm:grid-cols-3">
              <p>postId: {post?.postId ?? '-'}</p>
              <p>등록일: {formatDateTime(post?.createdAt ?? '')}</p>
              <p>수정일: {formatDateTime(post?.updatedAt ?? '')}</p>
            </div>

            <label className="block space-y-2 text-sm font-medium text-slate-700">
              제목
              <input
                value={title}
                onChange={(event) => {
                  setTitle(event.target.value)
                  setSubmitError(null)
                }}
                placeholder="제목을 입력해 주세요."
                className="w-full rounded-2xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none"
              />
            </label>

            <label className="block space-y-2 text-sm font-medium text-slate-700">
              내용
              <textarea
                value={content}
                onChange={(event) => {
                  setContent(event.target.value)
                  setSubmitError(null)
                }}
                rows={6}
                placeholder="포스팅 내용을 입력해 주세요."
                className="w-full rounded-2xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none"
              />
            </label>

            <div className="space-y-2">
              <label className="block text-sm font-medium text-slate-700">과목 선택</label>
              <select
                value={courseId}
                onChange={(event) => {
                  setCourseId(event.target.value)
                  setSubmitError(null)
                }}
                disabled={courses.length === 0 || isSubmitting}
                className="w-full rounded-2xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 focus:border-slate-400 focus:outline-none disabled:cursor-not-allowed disabled:opacity-60"
              >
                <option value="">과목 선택</option>
                {courses.map((course) => (
                  <option key={course.courseId} value={course.courseId}>
                    {course.name} ({course.courseCode})
                  </option>
                ))}
              </select>
              {courses.length === 0 && <p className="text-xs text-slate-500">수정 가능한 과목이 없습니다.</p>}
            </div>

            <LearningObjectiveEditor
              objectives={learningObjectives}
              onChange={(nextObjectives) => {
                setLearningObjectives(nextObjectives)
                setSubmitError(null)
              }}
              disabled={isSubmitting}
              title="학습목표 수정"
              helperText="저장 시 선택 과목의 학습목표도 함께 업데이트됩니다."
            />

            {submitError && <p className="rounded-xl bg-amber-100 px-3 py-2 text-sm text-amber-700">{submitError}</p>}

            <div className="flex flex-wrap gap-2">
              <button
                type="submit"
                disabled={isSubmitting}
                className="rounded-full bg-sky-400/70 px-5 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {isSubmitting ? '저장 중...' : '수정 저장'}
              </button>
              <button
                type="button"
                onClick={() => navigate('/dashboard')}
                disabled={isSubmitting}
                className="rounded-full border border-slate-300 px-5 py-2 text-sm font-semibold text-slate-700 transition hover:border-slate-400 disabled:cursor-not-allowed disabled:opacity-60"
              >
                취소
              </button>
            </div>
          </form>
        )}
      </section>
    </div>
  )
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

function sanitizeLearningObjectives(objectives: string[]) {
  return objectives.map((item) => item.trim()).filter(Boolean)
}

export default InstructorPostEditPage
