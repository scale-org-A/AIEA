import { useCallback, useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { createStudentQna, fetchStudentCoursePosts, fetchStudentCourses } from '@/services/studentService'
import {
  ATTACHMENT_FILE_MAX_SIZE,
  buildFileSizeLimitMessage,
  extractHttpErrorMessage,
  isFileSizeExceeded,
} from '@/services/httpError'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { StudentCourse, StudentPostSummary } from '@/types/student'

function StudentQnaCreateWindowPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()

  const effectiveRole = user?.role ?? role
  const canUsePage = effectiveRole === 'STUDENT'

  useDocumentTitle('질문 등록 | Audit Client')

  const [courses, setCourses] = useState<StudentCourse[]>([])
  const [lecturesByCourse, setLecturesByCourse] = useState<Record<number, StudentPostSummary[]>>({})

  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [courseId, setCourseId] = useState<number | ''>('')
  const [lectureId, setLectureId] = useState<number | ''>('')
  const [targetType, setTargetType] = useState<'AI' | 'INSTRUCTOR'>('INSTRUCTOR')
  const [visibility, setVisibility] = useState<'PUBLIC' | 'PRIVATE'>('PUBLIC')
  const [attachmentFile, setAttachmentFile] = useState<File | null>(null)
  const [attachmentError, setAttachmentError] = useState<string | null>(null)
  const [creating, setCreating] = useState(false)
  const [createError, setCreateError] = useState<string | null>(null)

  const loadCourses = useCallback(async () => {
    try {
      const data = await fetchStudentCourses({ page: 0, size: 100 })
      setCourses(data.courses)
    } catch (error: unknown) {
      const message = extractHttpErrorMessage(error, '수강 강좌 목록 API 호출에 실패했습니다.')
      navigate('/error', { replace: true, state: { from: '/student/qna/new', message } })
    }
  }, [navigate])

  const ensureLecturesLoaded = useCallback(
    async (selectedCourseId: number) => {
      if (lecturesByCourse[selectedCourseId]) {
        return
      }
      try {
        const data = await fetchStudentCoursePosts(selectedCourseId)
        setLecturesByCourse((prev) => ({ ...prev, [selectedCourseId]: data.posts }))
      } catch (error: unknown) {
        const message = extractHttpErrorMessage(error, '강의 목록 API 호출에 실패했습니다.')
        navigate('/error', { replace: true, state: { from: '/student/qna/new', message } })
      }
    },
    [lecturesByCourse, navigate],
  )

  useEffect(() => {
    void loadCourses()
  }, [loadCourses])

  useEffect(() => {
    if (typeof courseId === 'number' && courseId > 0) {
      void ensureLecturesLoaded(courseId)
    }
  }, [courseId, ensureLecturesLoaded])

  const lectureOptions = useMemo(
    () => (typeof courseId === 'number' && courseId > 0 ? lecturesByCourse[courseId] ?? [] : []),
    [courseId, lecturesByCourse],
  )

  const closeWindowOrBack = () => {
    if (window.opener && !window.opener.closed) {
      window.close()
      return
    }
    navigate('/student/qna')
  }

  const handleCreate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const nextTitle = title.trim()
    const nextContent = content.trim()
    if (!nextTitle || !nextContent || typeof courseId !== 'number') {
      setCreateError('과목, 제목, 내용을 모두 입력해 주세요.')
      return
    }
    if (attachmentError) {
      setCreateError(attachmentError)
      return
    }

    setCreating(true)
    setCreateError(null)
    try {
      await createStudentQna({
        title: nextTitle,
        content: nextContent,
        courseId,
        lectureId: typeof lectureId === 'number' ? lectureId : null,
        targetType,
        visibility,
        attachmentFile,
      })

      if (window.opener && !window.opener.closed) {
        window.opener.postMessage({ type: 'student-qna-created' }, window.location.origin)
      }
        window.close()
        navigate('/student/qna', { replace: true })
    } catch (error: unknown) {
      setCreateError(extractHttpErrorMessage(error, 'Q&A 등록에 실패했습니다.'))
    } finally {
      setCreating(false)
    }
  }

  if (!canUsePage) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-50 via-slate-100 to-sky-50 px-4 py-6 text-slate-700 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <div className="mx-auto max-w-3xl rounded-2xl border border-slate-200 bg-white p-5">
        <header className="space-y-2">
          <h1 className="text-2xl font-semibold text-slate-900">새 질문 등록</h1>
          <p className="text-sm text-slate-500">등록 후 창이 자동으로 닫히고 목록이 새로고침됩니다.</p>
        </header>

        <form onSubmit={handleCreate} className="mt-5 space-y-4">
          <QnaMetaFields
            courses={courses}
            selectedCourseId={courseId}
            onChangeCourse={(value) => {
              setCourseId(value)
              setLectureId('')
            }}
            lectures={lectureOptions}
            selectedLectureId={lectureId}
            onChangeLecture={setLectureId}
            targetType={targetType}
            onChangeTargetType={setTargetType}
            visibility={visibility}
            onChangeVisibility={setVisibility}
          />

          <div>
            <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">제목</label>
            <input
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              placeholder="질문 제목을 입력하세요"
              className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
            />
          </div>

          <div>
            <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">내용</label>
            <textarea
              value={content}
              onChange={(event) => setContent(event.target.value)}
              rows={6}
              placeholder="질문 내용을 입력하세요"
              className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
            />
          </div>

          <div>
            <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">첨부파일</label>
            <input
              type="file"
              onChange={(event) => {
                const nextFile = event.target.files?.[0] ?? null
                if (nextFile && isFileSizeExceeded(nextFile, ATTACHMENT_FILE_MAX_SIZE)) {
                  setAttachmentFile(null)
                  setAttachmentError(buildFileSizeLimitMessage('첨부파일', ATTACHMENT_FILE_MAX_SIZE))
                  return
                }
                setAttachmentFile(nextFile)
                setAttachmentError(null)
              }}
              className="mt-2 block w-full cursor-pointer rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700"
            />
            <p className="mt-2 text-xs text-slate-500">첨부파일은 10MB 이하만 업로드할 수 있습니다.</p>
            {attachmentError && <p className="mt-1 text-xs text-amber-700">{attachmentError}</p>}
            {attachmentFile && <p className="mt-2 text-xs text-slate-500">선택됨: {attachmentFile.name}</p>}
          </div>

          {createError && <p className="text-sm text-amber-700">{createError}</p>}

          <div className="flex flex-wrap gap-2">
            <button
              type="submit"
              disabled={creating}
              className="rounded-lg bg-sky-400/70 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {creating ? '등록 중...' : '질문 등록'}
            </button>
            <button
              type="button"
              onClick={closeWindowOrBack}
              disabled={creating}
              className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 disabled:opacity-60"
            >
              취소
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

type QnaMetaFieldsProps = {
  courses: StudentCourse[]
  selectedCourseId: number | ''
  onChangeCourse: (value: number | '') => void
  lectures: StudentPostSummary[]
  selectedLectureId: number | ''
  onChangeLecture: (value: number | '') => void
  targetType: 'AI' | 'INSTRUCTOR'
  onChangeTargetType: (value: 'AI' | 'INSTRUCTOR') => void
  visibility: 'PUBLIC' | 'PRIVATE'
  onChangeVisibility: (value: 'PUBLIC' | 'PRIVATE') => void
}

function QnaMetaFields({
  courses,
  selectedCourseId,
  onChangeCourse,
  lectures,
  selectedLectureId,
  onChangeLecture,
  targetType,
  onChangeTargetType,
  visibility,
  onChangeVisibility,
}: QnaMetaFieldsProps) {
  return (
    <div className="grid gap-4 md:grid-cols-2">
      <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
        과목 선택
        <select
          value={selectedCourseId}
          onChange={(event) => {
            const value = Number(event.target.value)
            onChangeCourse(Number.isFinite(value) && value > 0 ? value : '')
          }}
          className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
        >
          <option value="">과목을 선택하세요</option>
          {courses.map((course) => (
            <option key={course.courseId} value={course.courseId}>
              {course.title}
            </option>
          ))}
        </select>
      </label>

      <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
        관련 강의(선택)
        <select
          value={selectedLectureId}
          onChange={(event) => {
            const value = Number(event.target.value)
            onChangeLecture(Number.isFinite(value) && value > 0 ? value : '')
          }}
          className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
        >
          <option value="">강의를 선택하세요</option>
          {lectures.map((lecture) => (
            <option key={lecture.postId} value={lecture.postId}>
              {lecture.title}
            </option>
          ))}
        </select>
      </label>

      <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
        질문 대상
        <select
          value={targetType}
          onChange={(event) => onChangeTargetType(event.target.value === 'AI' ? 'AI' : 'INSTRUCTOR')}
          className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
        >
          <option value="INSTRUCTOR">강사 답변</option>
          <option value="AI">AI 즉시 답변</option>
        </select>
      </label>

      <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
        공개 여부
        <select
          value={visibility}
          onChange={(event) =>
            onChangeVisibility(event.target.value === 'PRIVATE' ? 'PRIVATE' : 'PUBLIC')
          }
          className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
        >
          <option value="PUBLIC">공개</option>
          <option value="PRIVATE">비공개</option>
        </select>
      </label>
    </div>
  )
}

export default StudentQnaCreateWindowPage
