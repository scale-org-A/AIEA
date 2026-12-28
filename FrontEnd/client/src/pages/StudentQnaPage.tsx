import { useCallback, useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import {
  fetchStudentCoursePosts,
  fetchStudentCourses,
  fetchStudentQna,
  updateStudentQnaResolved,
  updateStudentQna,
} from '@/services/studentService'
import {
  ATTACHMENT_FILE_MAX_SIZE,
  buildFileSizeLimitMessage,
  extractHttpErrorMessage,
  isFileSizeExceeded,
} from '@/services/httpError'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { StudentCourse, StudentPostSummary, StudentQnaItem } from '@/types/student'

function StudentQnaPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()

  const effectiveRole = user?.role ?? role
  const canUsePage = effectiveRole === 'STUDENT'

  useDocumentTitle('학생 Q&A | Audit Client')

  const [items, setItems] = useState<StudentQnaItem[]>([])
  const [courses, setCourses] = useState<StudentCourse[]>([])
  const [lecturesByCourse, setLecturesByCourse] = useState<Record<number, StudentPostSummary[]>>({})
  const [loading, setLoading] = useState(false)

  const [editingQnaId, setEditingQnaId] = useState<number | null>(null)
  const [editTitle, setEditTitle] = useState('')
  const [editContent, setEditContent] = useState('')
  const [editCourseId, setEditCourseId] = useState<number | ''>('')
  const [editLectureId, setEditLectureId] = useState<number | ''>('')
  const [editTargetType, setEditTargetType] = useState<'AI' | 'INSTRUCTOR'>('INSTRUCTOR')
  const [editVisibility, setEditVisibility] = useState<'PUBLIC' | 'PRIVATE'>('PUBLIC')
  const [editAttachmentFile, setEditAttachmentFile] = useState<File | null>(null)
  const [editAttachmentError, setEditAttachmentError] = useState<string | null>(null)
  const [editRemoveAttachment, setEditRemoveAttachment] = useState(false)
  const [editing, setEditing] = useState(false)
  const [editError, setEditError] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const [resolvingQnaId, setResolvingQnaId] = useState<number | null>(null)

  const loadCourses = useCallback(async () => {
    try {
      const data = await fetchStudentCourses({ page: 0, size: 100 })
      setCourses(data.courses)
    } catch (error: unknown) {
      const message = extractHttpErrorMessage(error, '수강 강좌 목록 API 호출에 실패했습니다.')
      navigate('/error', { replace: true, state: { from: '/student/qna', message } })
    }
  }, [navigate])

  const loadQna = useCallback(
    async (silent = false) => {
      if (!silent) {
        setLoading(true)
      }
      try {
        const data = await fetchStudentQna()
        setItems(data.items)
      } catch (error: unknown) {
        const message = extractHttpErrorMessage(error, 'Q&A 목록 API 호출에 실패했습니다.')
        navigate('/error', { replace: true, state: { from: '/student/qna', message } })
      } finally {
        if (!silent) {
          setLoading(false)
        }
      }
    },
    [navigate],
  )

  const ensureLecturesLoaded = useCallback(
    async (courseId: number) => {
      if (lecturesByCourse[courseId]) {
        return
      }
      try {
        const data = await fetchStudentCoursePosts(courseId)
        setLecturesByCourse((prev) => ({ ...prev, [courseId]: data.posts }))
      } catch (error: unknown) {
        const message = extractHttpErrorMessage(error, '강의 목록 API 호출에 실패했습니다.')
        navigate('/error', { replace: true, state: { from: '/student/qna', message } })
      }
    },
    [lecturesByCourse, navigate],
  )

  useEffect(() => {
    void loadCourses()
    void loadQna()
  }, [loadCourses, loadQna])

  useEffect(() => {
    if (typeof editCourseId === 'number' && editCourseId > 0) {
      void ensureLecturesLoaded(editCourseId)
    }
  }, [editCourseId, ensureLecturesLoaded])

  useEffect(() => {
    const handleCreatedMessage = (event: MessageEvent) => {
      if (event.origin !== window.location.origin) {
        return
      }
      const payload = event.data as { type?: string } | null
      if (payload?.type !== 'student-qna-created') {
        return
      }
      void loadQna(true)
    }
    window.addEventListener('message', handleCreatedMessage)
    return () => window.removeEventListener('message', handleCreatedMessage)
  }, [loadQna])

  const editingItem = useMemo(
    () => items.find((item) => item.qnaId === editingQnaId) ?? null,
    [items, editingQnaId],
  )

  const editLectureOptions =
    typeof editCourseId === 'number' && editCourseId > 0
      ? lecturesByCourse[editCourseId] ?? []
      : []

  const openCreateWindow = () => {
    const width = 920
    const height = 860
    const left = Math.max(0, Math.floor((window.screen.width - width) / 2))
    const top = Math.max(0, Math.floor((window.screen.height - height) / 2))
    const popup = window.open(
      '/student/qna/new',
      'student-qna-create',
      `width=${width},height=${height},left=${left},top=${top},resizable=yes,scrollbars=yes`,
    )
    if (popup) {
      popup.focus()
      return
    }
    navigate('/student/qna/new')
  }

  const startEdit = (item: StudentQnaItem) => {
    setEditError(null)
    setEditingQnaId(item.qnaId)
    setEditTitle(item.title)
    setEditContent(item.content)
    setEditCourseId(item.courseId ?? '')
    setEditLectureId(item.lectureId ?? '')
    setEditTargetType(item.targetType)
    setEditVisibility(item.visibility)
    setEditAttachmentFile(null)
    setEditAttachmentError(null)
    setEditRemoveAttachment(false)
  }

  const cancelEdit = () => {
    setEditingQnaId(null)
    setEditTitle('')
    setEditContent('')
    setEditCourseId('')
    setEditLectureId('')
    setEditTargetType('INSTRUCTOR')
    setEditVisibility('PUBLIC')
    setEditAttachmentFile(null)
    setEditAttachmentError(null)
    setEditRemoveAttachment(false)
    setEditError(null)
  }

  const handleEdit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!editingItem) return

    const nextTitle = editTitle.trim()
    const nextContent = editContent.trim()
    if (!nextTitle || !nextContent || typeof editCourseId !== 'number') {
      setEditError('과목, 제목, 내용을 모두 입력해 주세요.')
      return
    }
    if (editAttachmentError) {
      setEditError(editAttachmentError)
      return
    }

    setEditing(true)
    setEditError(null)
    try {
      await updateStudentQna(editingItem.qnaId, {
        title: nextTitle,
        content: nextContent,
        courseId: editCourseId,
        lectureId: typeof editLectureId === 'number' ? editLectureId : null,
        targetType: editTargetType,
        visibility: editVisibility,
        attachmentFile: editAttachmentFile,
        removeAttachment: editRemoveAttachment,
      })
      await loadQna(true)
      setEditingQnaId(null)
      setEditAttachmentFile(null)
      setEditAttachmentError(null)
      setEditRemoveAttachment(false)
    } catch (error: unknown) {
      setEditError(extractHttpErrorMessage(error, 'Q&A 수정에 실패했습니다.'))
    } finally {
      setEditing(false)
    }
  }

  const handleToggleResolved = async (item: StudentQnaItem) => {
    setActionError(null)
    setResolvingQnaId(item.qnaId)
    try {
      const saved = await updateStudentQnaResolved(item.qnaId, !item.resolved)
      setItems((prev) =>
        prev.map((entry) =>
          entry.qnaId === item.qnaId
            ? {
                ...entry,
                resolved: saved.resolved,
                updatedAt: saved.updatedAt,
              }
            : entry,
        ),
      )
    } catch (error: unknown) {
      setActionError(extractHttpErrorMessage(error, '해결 상태 변경에 실패했습니다.'))
    } finally {
      setResolvingQnaId(null)
    }
  }

  if (!canUsePage) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="space-y-2 rounded-[24px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] sm:p-6">
        <p className="text-sm uppercase tracking-[0.2em] text-slate-500">Student</p>
        <h1 className="text-3xl font-semibold text-slate-900">Q&A</h1>
        <p className="text-sm text-slate-500">
          질문 대상(AI/강사), 공개 여부, 과목/강의를 선택해 질문을 등록할 수 있습니다.
        </p>
      </header>

      <section className="rounded-2xl border border-slate-200 bg-white p-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-lg font-semibold text-slate-900">내 질문 목록</h2>
          <button
            type="button"
            onClick={openCreateWindow}
            className="rounded-lg bg-sky-400/70 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85"
          >
            질문하기
          </button>
        </div>
        {actionError && <p className="mt-3 text-sm text-amber-700">{actionError}</p>}
        {loading && <p className="mt-3 text-sm text-slate-500">불러오는 중...</p>}
        {!loading && items.length === 0 && (
          <p className="mt-3 text-sm text-slate-500">등록된 질문이 없습니다.</p>
        )}

        {!loading && items.length > 0 && (
          <div className="mt-4 space-y-3">
            {items.map((item) => {
              const isEditing = editingQnaId === item.qnaId
              const isResolving = resolvingQnaId === item.qnaId
              const canToggleResolved =
                item.targetType === 'INSTRUCTOR' && !!item.answerContent?.trim()

              if (isEditing) {
                return (
                  <article
                    key={item.qnaId}
                    className="rounded-xl border border-sky-200/80 bg-white p-4"
                  >
                    <form onSubmit={handleEdit} className="space-y-4">
                      <QnaMetaFields
                        courses={courses}
                        selectedCourseId={editCourseId}
                        onChangeCourse={(value) => {
                          setEditCourseId(value)
                          setEditLectureId('')
                        }}
                        lectures={editLectureOptions}
                        selectedLectureId={editLectureId}
                        onChangeLecture={setEditLectureId}
                        targetType={editTargetType}
                        onChangeTargetType={setEditTargetType}
                        visibility={editVisibility}
                        onChangeVisibility={setEditVisibility}
                      />

                      <div>
                        <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                          제목
                        </label>
                        <input
                          value={editTitle}
                          onChange={(event) => setEditTitle(event.target.value)}
                          className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
                        />
                      </div>

                      <div>
                        <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                          내용
                        </label>
                        <textarea
                          value={editContent}
                          onChange={(event) => setEditContent(event.target.value)}
                          rows={5}
                          className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
                        />
                      </div>

                      <div>
                        <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                          현재 첨부파일
                        </p>
                        <p className="mt-1 text-sm text-slate-600">{item.attachmentName ?? '첨부파일 없음'}</p>
                        {item.attachmentName && item.attachmentUrl && (
                          <a
                            href={item.attachmentUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="mt-1 inline-flex text-xs font-semibold text-sky-500 hover:underline"
                          >
                            첨부 다운로드
                          </a>
                        )}
                      </div>

                      <div>
                        <label className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                          첨부파일 변경
                        </label>
                        <input
                          type="file"
                          onChange={(event) => {
                            const nextFile = event.target.files?.[0] ?? null
                            if (nextFile && isFileSizeExceeded(nextFile, ATTACHMENT_FILE_MAX_SIZE)) {
                              setEditAttachmentFile(null)
                              setEditAttachmentError(buildFileSizeLimitMessage('첨부파일', ATTACHMENT_FILE_MAX_SIZE))
                              setEditRemoveAttachment(false)
                              return
                            }
                            setEditAttachmentFile(nextFile)
                            setEditAttachmentError(null)
                            setEditRemoveAttachment(false)
                          }}
                          className="mt-2 block w-full cursor-pointer rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700"
                        />
                        <p className="mt-2 text-xs text-slate-500">첨부파일은 10MB 이하만 업로드할 수 있습니다.</p>
                        {editAttachmentError && <p className="mt-1 text-xs text-amber-700">{editAttachmentError}</p>}
                      </div>

                        <label className="inline-flex items-center gap-2 text-xs text-slate-600">
                          <input
                            type="checkbox"
                            checked={editRemoveAttachment}
                            onChange={(event) => {
                              setEditRemoveAttachment(event.target.checked)
                              if (event.target.checked) {
                                setEditAttachmentFile(null)
                                setEditAttachmentError(null)
                              }
                            }}
                            className="rounded border-slate-300 bg-white"
                          />
                        첨부파일 제거
                      </label>

                      {editError && <p className="text-sm text-amber-700">{editError}</p>}

                      <div className="flex flex-wrap gap-2">
                        <button
                          type="submit"
                          disabled={editing}
                          className="rounded-lg bg-sky-400/70 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:opacity-60"
                        >
                          {editing ? '수정 중...' : '수정 저장'}
                        </button>
                        <button
                          type="button"
                          onClick={cancelEdit}
                          className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700"
                        >
                          취소
                        </button>
                      </div>
                    </form>
                  </article>
                )
              }

              return (
                <article key={item.qnaId} className="rounded-xl border border-slate-200 bg-white p-4">
                  <div className="flex flex-wrap items-center gap-2 text-xs">
                    <span className="rounded-full bg-slate-100 px-2 py-1 text-slate-600">질문 #{item.qnaId}</span>
                    <span className="rounded-full bg-slate-100 px-2 py-1 text-slate-600">
                      대상: {item.targetType === 'AI' ? 'AI' : '강사'}
                    </span>
                    <span className="rounded-full bg-slate-100 px-2 py-1 text-slate-600">
                      공개: {item.visibility === 'PUBLIC' ? '공개' : '비공개'}
                    </span>
                    <span
                      className={[
                        'rounded-full px-2 py-1 font-semibold',
                        item.resolved ? 'bg-emerald-100 text-emerald-700' : 'bg-amber-100 text-amber-700',
                      ].join(' ')}
                    >
                      {item.resolved ? '해결완료' : '미해결'}
                    </span>
                  </div>
                  <h3 className="mt-3 text-base font-semibold text-slate-900">{item.title}</h3>
                  <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-slate-700">{item.content}</p>

                  <div className="mt-3 text-xs text-slate-500">
                    답변자: {item.answeredByName ?? '-'} · 답변시각: {formatDateTime(item.answeredAt)}
                  </div>

                  <div className="mt-3 text-sm text-emerald-800">
                    {item.answerContent ?? '아직 답변이 없습니다.'}
                  </div>

                  <div className="mt-4 flex flex-wrap gap-2">
                    {item.attachmentName && item.attachmentUrl && (
                      <a
                        href={item.attachmentUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-sky-500 hover:border-sky-200/80"
                      >
                        첨부 다운로드
                      </a>
                    )}
                    <button
                      type="button"
                      onClick={() => startEdit(item)}
                      className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700"
                    >
                      수정
                    </button>
                    {canToggleResolved && (
                      <button
                        type="button"
                        disabled={isResolving}
                        onClick={() => void handleToggleResolved(item)}
                        className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 disabled:opacity-60"
                      >
                        {isResolving ? '처리 중...' : item.resolved ? '미해결로 변경' : '해결 완료'}
                      </button>
                    )}
                  </div>
                </article>
              )
            })}
          </div>
        )}
      </section>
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

export default StudentQnaPage
