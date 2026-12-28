import { useCallback, useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import {
  answerInstructorQna,
  fetchInstructorQna,
  fetchInstructorQnaAttachmentBlob,
} from '@/services/instructorService'
import { extractHttpErrorMessage } from '@/services/httpError'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { InstructorQnaItem } from '@/types/instructor'

type ResolvedFilter = 'all' | 'unresolved' | 'resolved'

function InstructorQnaPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()

  const effectiveRole = user?.role ?? role
  const canUsePage = effectiveRole === 'INSTRUCTOR'

  useDocumentTitle('Q&A 관리 | Audit Client')

  const [items, setItems] = useState<InstructorQnaItem[]>([])
  const [loading, setLoading] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)
  const [filter, setFilter] = useState<ResolvedFilter>('all')
  const [searchKeyword, setSearchKeyword] = useState('')

  const [editingQnaId, setEditingQnaId] = useState<number | null>(null)
  const [answerDraft, setAnswerDraft] = useState('')
  const [savingQnaId, setSavingQnaId] = useState<number | null>(null)
  const [downloadingQnaId, setDownloadingQnaId] = useState<number | null>(null)

  const resolvedParam = useMemo(() => {
    if (filter === 'resolved') return true
    if (filter === 'unresolved') return false
    return undefined
  }, [filter])

  const loadQna = useCallback(
    async (silent = false) => {
      if (!silent) {
        setLoading(true)
      }

      try {
        const data = await fetchInstructorQna({
          page: 0,
          size: 100,
          resolved: resolvedParam,
        })
        setItems(data.items)
      } catch (error: unknown) {
        const message = extractHttpErrorMessage(error, 'Q&A 목록 API 호출에 실패했습니다.')
        navigate('/error', { replace: true, state: { from: '/instructor/qna', message } })
      } finally {
        if (!silent) {
          setLoading(false)
        }
      }
    },
    [navigate, resolvedParam],
  )

  useEffect(() => {
    void loadQna()
  }, [loadQna])

  const startEdit = (item: InstructorQnaItem) => {
    if (item.targetType !== 'INSTRUCTOR') {
      setActionError('AI 즉시 답변 질문은 강사 답변 수정 대상이 아닙니다.')
      return
    }

    setActionError(null)
    setEditingQnaId(item.qnaId)
    setAnswerDraft(item.answerContent ?? '')
  }

  const cancelEdit = () => {
    setEditingQnaId(null)
    setAnswerDraft('')
    setActionError(null)
  }

  const handleSaveAnswer = async (event: FormEvent<HTMLFormElement>, qnaId: number) => {
    event.preventDefault()

    const nextAnswer = answerDraft.trim()
    if (!nextAnswer) {
      setActionError('답변 내용을 입력해 주세요.')
      return
    }

    setActionError(null)
    setSavingQnaId(qnaId)
    try {
      const saved = await answerInstructorQna(qnaId, nextAnswer)
      setItems((prev) =>
        prev.map((item) =>
          item.qnaId === qnaId
            ? {
                ...item,
                answerContent: saved.answerContent,
                answeredByName: saved.answeredByName,
                answeredAt: saved.answeredAt,
                updatedAt: saved.updatedAt,
              }
            : item,
        ),
      )
      setEditingQnaId(null)
      setAnswerDraft('')
    } catch (error: unknown) {
      setActionError(extractHttpErrorMessage(error, '답변 저장에 실패했습니다.'))
    } finally {
      setSavingQnaId(null)
    }
  }

  const handleDownloadAttachment = async (item: InstructorQnaItem) => {
    if (!item.hasAttachment) {
      return
    }

    setActionError(null)
    setDownloadingQnaId(item.qnaId)
    try {
      const blob = await fetchInstructorQnaAttachmentBlob(item.qnaId)
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = item.attachmentFileName ?? `qna-${item.qnaId}-attachment.bin`
      document.body.append(link)
      link.click()
      link.remove()
      window.URL.revokeObjectURL(url)
    } catch (error: unknown) {
      setActionError(extractHttpErrorMessage(error, '첨부파일 다운로드에 실패했습니다.'))
    } finally {
      setDownloadingQnaId(null)
    }
  }

  const filteredItems = useMemo(() => {
    const keyword = searchKeyword.trim().toLowerCase()
    if (!keyword) return items

    return items.filter((item) => {
      const searchTargets = [
        item.title,
        item.content,
        item.studentName,
        item.answerContent ?? '',
        item.attachmentFileName ?? '',
      ]
      return searchTargets.some((target) => target.toLowerCase().includes(keyword))
    })
  }, [items, searchKeyword])

  const resolvedCount = useMemo(() => filteredItems.filter((item) => item.resolved).length, [filteredItems])
  const unresolvedCount = useMemo(
    () => filteredItems.filter((item) => !item.resolved).length,
    [filteredItems],
  )

  if (!canUsePage) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="relative overflow-hidden rounded-[26px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-6 shadow-[0_20px_50px_-30px_rgba(15,23,42,0.2)] sm:p-8">
        <div className="pointer-events-none absolute -right-16 top-0 h-44 w-44 rounded-full bg-sky-400/10 blur-3xl" />
        <div className="relative flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-xs uppercase tracking-[0.24em] text-slate-500">Question Desk</p>
            <h1 className="mt-3 text-3xl font-semibold text-slate-900">Q&A 관리</h1>
            <p className="mt-2 text-sm leading-6 text-slate-600">
              강사 답변 대상 질문을 확인하고, 필요한 답변을 빠르게 등록하세요.
            </p>
          </div>

          <div className="grid grid-cols-3 gap-2">
            <SummaryChip label="전체" value={`${filteredItems.length}`} />
            <SummaryChip label="미해결" value={`${unresolvedCount}`} />
            <SummaryChip label="해결" value={`${resolvedCount}`} />
          </div>
        </div>
      </header>

      <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] backdrop-blur sm:p-6">
        <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex flex-wrap items-center gap-2">
            <FilterButton label="전체" active={filter === 'all'} onClick={() => setFilter('all')} />
            <FilterButton
              label="미해결"
              active={filter === 'unresolved'}
              onClick={() => setFilter('unresolved')}
            />
            <FilterButton
              label="해결완료"
              active={filter === 'resolved'}
              onClick={() => setFilter('resolved')}
            />
          </div>

          <div className="flex w-full flex-col gap-2 sm:flex-row lg:w-auto">
            <input
              value={searchKeyword}
              onChange={(event) => setSearchKeyword(event.target.value)}
              placeholder="질문 제목, 내용, 학생명 검색"
              className="w-full rounded-full border border-slate-200 bg-white px-4 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none sm:w-[320px]"
            />
            <button
              type="button"
              disabled={loading}
              onClick={() => void loadQna()}
              className="rounded-full border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700 transition hover:border-slate-400 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {loading ? '불러오는 중...' : '새로고침'}
            </button>
          </div>
        </div>

        {actionError && <p className="mt-4 rounded-xl bg-amber-100 px-3 py-2 text-sm text-amber-700">{actionError}</p>}

        {loading && <p className="mt-4 text-sm text-slate-500">질문 목록을 불러오는 중입니다...</p>}

        {!loading && filteredItems.length === 0 && (
          <p className="mt-5 rounded-2xl border border-dashed border-slate-200 px-4 py-8 text-center text-sm text-slate-500">
            조건에 맞는 질문이 없습니다.
          </p>
        )}

        {!loading && filteredItems.length > 0 && (
          <div className="mt-5 space-y-4">
            {filteredItems.map((item) => {
              const isEditing = editingQnaId === item.qnaId
              const isSaving = savingQnaId === item.qnaId
              const isDownloading = downloadingQnaId === item.qnaId

              return (
                <article
                  key={item.qnaId}
                  className="rounded-2xl border border-slate-200 bg-white px-4 py-4"
                >
                  <div className="grid gap-4 xl:grid-cols-[minmax(0,1.35fr)_minmax(0,1fr)]">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <Badge label={`질문 #${item.qnaId}`} />
                        <Badge label={`학생 ${item.studentName}`} />
                        <Badge label={`과목 ${item.courseId ?? '-'}`} />
                        <Badge label={item.targetType === 'AI' ? 'AI 답변' : '강사 답변'} />
                        <Badge label={item.visibility === 'PUBLIC' ? '공개' : '비공개'} />
                        <span
                          className={[
                            'rounded-full px-2.5 py-1 text-xs font-semibold',
                            item.resolved
                              ? 'bg-emerald-100 text-emerald-700'
                              : 'bg-amber-100 text-amber-700',
                          ].join(' ')}
                        >
                          {item.resolved ? '해결완료' : '미해결'}
                        </span>
                      </div>

                      <p className="mt-3 text-base font-semibold text-slate-900">{item.title}</p>
                      <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-slate-700">{item.content}</p>

                      <div className="mt-3 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-slate-500">
                        <span>작성일: {formatDateTime(item.createdAt)}</span>
                        <span>수정일: {formatDateTime(item.updatedAt)}</span>
                      </div>

                      <div className="mt-3 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                        <span>첨부파일: {item.hasAttachment ? item.attachmentFileName ?? '있음' : '없음'}</span>
                        {item.hasAttachment && (
                          <button
                            type="button"
                            disabled={isDownloading}
                            onClick={() => void handleDownloadAttachment(item)}
                            className="rounded-full border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 disabled:cursor-not-allowed disabled:opacity-60"
                          >
                            {isDownloading ? '다운로드 중...' : '첨부 다운로드'}
                          </button>
                        )}
                      </div>
                    </div>

                    <div className="rounded-2xl border border-slate-200 bg-white p-4">
                      <p className="text-xs uppercase tracking-[0.16em] text-slate-500">Answer Workspace</p>

                      {isEditing ? (
                        <form
                          onSubmit={(event) => void handleSaveAnswer(event, item.qnaId)}
                          className="mt-3 space-y-3"
                        >
                          <textarea
                            value={answerDraft}
                            onChange={(event) => setAnswerDraft(event.target.value)}
                            rows={6}
                            placeholder="학생에게 전달할 답변을 입력해 주세요."
                            className="w-full rounded-2xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none"
                          />
                          <div className="flex flex-wrap gap-2">
                            <button
                              type="submit"
                              disabled={isSaving}
                              className="rounded-full bg-sky-400/70 px-4 py-1.5 text-xs font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-60"
                            >
                              {isSaving ? '저장 중...' : '답변 저장'}
                            </button>
                            <button
                              type="button"
                              onClick={cancelEdit}
                              disabled={isSaving}
                              className="rounded-full border border-slate-300 px-4 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 disabled:cursor-not-allowed disabled:opacity-60"
                            >
                              취소
                            </button>
                          </div>
                        </form>
                      ) : (
                        <>
                          {item.answerContent ? (
                            <>
                              <p className="mt-3 whitespace-pre-wrap text-sm leading-6 text-emerald-800">
                                {item.answerContent}
                              </p>
                              <p className="mt-3 text-xs text-emerald-700">
                                {item.answeredByName ?? '강사'} · {formatDateTime(item.answeredAt ?? '')}
                              </p>
                            </>
                          ) : (
                            <p className="mt-3 text-sm text-slate-500">아직 등록된 답변이 없습니다.</p>
                          )}

                          {item.targetType === 'INSTRUCTOR' ? (
                            <button
                              type="button"
                              onClick={() => startEdit(item)}
                              className="mt-4 rounded-full border border-slate-300 px-4 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-300"
                            >
                              {item.answerContent ? '답변 수정' : '답변 등록'}
                            </button>
                          ) : (
                            <p className="mt-4 text-xs text-slate-500">
                              AI 즉시 답변 질문은 강사 답변을 직접 편집할 수 없습니다.
                            </p>
                          )}
                        </>
                      )}
                    </div>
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

type FilterButtonProps = {
  label: string
  active: boolean
  onClick: () => void
}

function FilterButton({ label, active, onClick }: FilterButtonProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={[
        'rounded-full px-4 py-2 text-xs font-semibold transition',
        active
          ? 'bg-sky-400/70 text-white'
          : 'border border-slate-300 text-slate-700 hover:border-slate-400 hover:bg-slate-100',
      ].join(' ')}
    >
      {label}
    </button>
  )
}

type BadgeProps = {
  label: string
}

function Badge({ label }: BadgeProps) {
  return <span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs text-slate-600">{label}</span>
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

export default InstructorQnaPage
