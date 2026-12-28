import { useCallback, useEffect, useMemo, useState } from 'react'
import { Navigate, useNavigate, useParams } from 'react-router-dom'
import GapRateDetailExplanationCard from '@/components/instructor/GapRateDetailExplanationCard'
import GapRateEvidencePanel from '@/components/instructor/GapRateEvidencePanel'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { extractHttpErrorMessage } from '@/services/httpError'
import { recalculateInstructorPostGapRate } from '@/services/instructorService'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { InstructorSttInspectionResult } from '@/types/instructor'

type CopyState = 'idle' | 'copied' | 'failed'

function InstructorSttInspectionPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()
  const { postId } = useParams<{ postId: string }>()

  const effectiveRole = user?.role ?? role
  const canUsePage = effectiveRole === 'INSTRUCTOR'
  const parsedPostId = useMemo(() => Number(postId), [postId])
  const hasValidPostId = Number.isInteger(parsedPostId) && parsedPostId > 0

  useDocumentTitle('강의 괴리율 재산출 | Audit Client')

  const [inspection, setInspection] = useState<InstructorSttInspectionResult | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [showRetryQuestion, setShowRetryQuestion] = useState(false)
  const [elapsedMs, setElapsedMs] = useState<number | null>(null)
  const [copyState, setCopyState] = useState<CopyState>('idle')
  const [showDetailPanel, setShowDetailPanel] = useState(false)

  const runRecalculation = useCallback(async () => {
    if (!hasValidPostId) return

    const startedAt = performance.now()
    setIsLoading(true)
    setErrorMessage(null)
    setShowRetryQuestion(false)
    setCopyState('idle')
    try {
      const result = await recalculateInstructorPostGapRate(parsedPostId)
      setInspection(result)
    } catch (error: unknown) {
      setInspection(null)
      setErrorMessage(extractHttpErrorMessage(error, '괴리율 재산출에 실패했습니다.'))
      setShowRetryQuestion(true)
    } finally {
      setElapsedMs(Math.round(performance.now() - startedAt))
      setIsLoading(false)
    }
  }, [hasValidPostId, parsedPostId])

  useEffect(() => {
    if (!canUsePage || !hasValidPostId) return
    void runRecalculation()
  }, [canUsePage, hasValidPostId, runRecalculation])

  const handleCopyPrompt = useCallback(async () => {
    const prompt = inspection?.lecturePrompt
    if (!prompt) return

    if (!navigator.clipboard?.writeText) {
      setCopyState('failed')
      return
    }

    try {
      await navigator.clipboard.writeText(prompt)
      setCopyState('copied')
    } catch {
      setCopyState('failed')
    }
  }, [inspection?.lecturePrompt])

  if (!canUsePage || !hasValidPostId) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="rounded-[26px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-6 shadow-[0_20px_50px_-30px_rgba(15,23,42,0.2)] sm:p-8">
        <p className="text-xs uppercase tracking-[0.24em] text-slate-500">점검 결과</p>
        <h1 className="mt-3 text-3xl font-semibold text-slate-900">강의 괴리율 재산출</h1>
        <p className="mt-2 text-sm text-slate-600">
          postId {parsedPostId}의 최신 STT 결과로 괴리율을 다시 계산합니다.
        </p>
        <div className="mt-4 flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => navigate('/dashboard')}
            className="rounded-full border border-slate-300 px-4 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 hover:bg-slate-50"
          >
            대시보드로 이동
          </button>
          <button
            type="button"
            onClick={() => void runRecalculation()}
            disabled={isLoading}
            className="rounded-full bg-sky-400/70 px-4 py-1.5 text-xs font-semibold text-white transition hover:bg-sky-400/85 disabled:opacity-60"
          >
            {isLoading ? '재산출 중...' : '지금 다시 재산출'}
          </button>
          <button
            type="button"
            onClick={() => setShowDetailPanel((prev) => !prev)}
            className="rounded-full border border-slate-300 bg-white px-4 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 hover:bg-slate-50"
          >
            {showDetailPanel ? '세부사항 닫기' : '세부사항 보기'}
          </button>
        </div>
        {showDetailPanel && <GapRateDetailExplanationCard inspection={inspection} isLoading={isLoading} />}
      </header>

      <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] sm:p-6">
        <div className="flex flex-wrap items-center gap-3 text-sm text-slate-600">
          <span className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1">
            상태: {isLoading ? '재산출 중' : inspection ? '성공' : '실패'}
          </span>
          {elapsedMs !== null && (
            <span className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1">
              응답 시간: {elapsedMs}ms
            </span>
          )}
        </div>

        {errorMessage && (
          <div className="mt-4 rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3">
            <p className="text-sm font-medium text-amber-700">{errorMessage}</p>
            {showRetryQuestion && <p className="mt-2 text-sm text-amber-700">재시도하시겠습니까?</p>}
            {showRetryQuestion && (
              <button
                type="button"
                onClick={() => void runRecalculation()}
                disabled={isLoading}
                className="mt-3 rounded-full border border-amber-300 px-4 py-1.5 text-xs font-semibold text-amber-700 transition hover:bg-amber-100 disabled:opacity-60"
              >
                재시도
              </button>
            )}
          </div>
        )}
      </section>

      {inspection && (
        <>
          <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] sm:p-6">
            <div>
              <p className="text-xs uppercase tracking-[0.2em] text-slate-500">괴리율</p>
              <h2 className="mt-2 text-xl font-semibold text-slate-900">괴리율</h2>
            </div>
            {typeof inspection.gapRate === 'number' ? (
              <p className="mt-4 text-4xl font-semibold tracking-tight text-slate-900">{inspection.gapRate}%</p>
            ) : (
              <p className="mt-4 text-sm text-slate-500">아직 분석 점수가 없어 괴리율 산출 전입니다.</p>
            )}
          </section>

          <GapRateEvidencePanel inspection={inspection} />

          <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] sm:p-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <p className="text-xs uppercase tracking-[0.2em] text-slate-500">점검 프롬프트</p>
                <h2 className="mt-2 text-xl font-semibold text-slate-900">강의계획서/수업 내용</h2>
              </div>
              <button
                type="button"
                onClick={() => void handleCopyPrompt()}
                className="rounded-full border border-slate-300 px-4 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 hover:bg-slate-50"
              >
                강의 프롬프트 복사
              </button>
            </div>
            {copyState === 'copied' && <p className="mt-3 text-xs text-emerald-700">프롬프트를 복사했습니다.</p>}
            {copyState === 'failed' && <p className="mt-3 text-xs text-rose-700">프롬프트 복사에 실패했습니다.</p>}
            <pre className="mt-4 max-h-[420px] overflow-auto rounded-2xl border border-slate-200 bg-slate-50 p-4 text-xs leading-6 text-slate-700 whitespace-pre-wrap">
              {inspection.lecturePrompt || '(프롬프트 없음)'}
            </pre>
          </section>
        </>
      )}
    </div>
  )
}

export default InstructorSttInspectionPage
