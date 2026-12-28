import type { InstructorSttInspectionResult } from '@/types/instructor'
import { getSafeText, isRenderableText } from '@/utils/textQuality'

type GapRateEvidencePanelProps = {
  inspection: InstructorSttInspectionResult
}

const DEBUG_SNAPSHOT_PREVIEW_MAX = 1200

const complianceStyles: Record<NonNullable<InstructorSttInspectionResult['compliance']>, string> = {
  PASS: 'border-emerald-200 bg-emerald-50 text-emerald-700',
  PARTIAL: 'border-amber-200 bg-amber-50 text-amber-700',
  FAIL: 'border-rose-200 bg-rose-50 text-rose-700',
}

function formatComplianceLabel(compliance: InstructorSttInspectionResult['compliance']) {
  if (compliance === 'PASS') return 'PASS'
  if (compliance === 'PARTIAL') return 'PARTIAL'
  if (compliance === 'FAIL') return 'FAIL'
  return '미정'
}

function formatScore(score: number) {
  return Number.isInteger(score) ? `${score}` : score.toFixed(1)
}

function hasEvidenceContent(inspection: InstructorSttInspectionResult) {
  const hasRenderableChecklist = (inspection.checklist ?? []).some(
    (item) => isRenderableText(item.topic) || isRenderableText(item.evidence),
  )
  const hasRenderableMissingTopics = (inspection.missingTopics ?? []).some((topic) => isRenderableText(topic))
  const hasRenderableRecommendations = (inspection.recommendations ?? []).some((recommendation) =>
    isRenderableText(recommendation),
  )
  const hasRenderableSummary = isRenderableText(inspection.summary)

  return Boolean(
    inspection.compliance ||
      typeof inspection.overallScore === 'number' ||
      hasRenderableChecklist ||
      hasRenderableMissingTopics ||
      hasRenderableRecommendations ||
      hasRenderableSummary,
  )
}

function toPreviewText(value: string) {
  const trimmed = value.trim()
  if (trimmed.length <= DEBUG_SNAPSHOT_PREVIEW_MAX) {
    return trimmed
  }
  return `${trimmed.slice(0, DEBUG_SNAPSHOT_PREVIEW_MAX)}\n\n...(중략)`
}

function GapRateEvidencePanel({ inspection }: GapRateEvidencePanelProps) {
  if (!hasEvidenceContent(inspection)) {
    return (
      <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] sm:p-6">
        <p className="text-sm text-slate-500">산출근거 데이터가 아직 없습니다.</p>
      </section>
    )
  }

  const compliance = inspection.compliance ?? null
  const complianceClassName = compliance ? complianceStyles[compliance] : 'border-slate-200 bg-slate-50 text-slate-600'
  const checklist = (inspection.checklist ?? [])
    .map((item) => ({
      ...item,
      topic: getSafeText(item.topic, '확인 불가 주제'),
      evidence: getSafeText(item.evidence, '근거 문장을 확인할 수 없습니다.'),
    }))
    .filter((item) => isRenderableText(item.topic) || isRenderableText(item.evidence))
  const missingTopics = (inspection.missingTopics ?? [])
    .map((topic) => getSafeText(topic, '확인 불가 주제'))
    .filter((topic) => isRenderableText(topic))
  const recommendations = (inspection.recommendations ?? [])
    .map((recommendation) => getSafeText(recommendation, '권장 사항을 확인할 수 없습니다.'))
    .filter((recommendation) => isRenderableText(recommendation))
  const summary = getSafeText(inspection.summary, '요약 정보가 없습니다.')
  const debug = inspection.debug ?? null
  const guidelineSnapshot = getSafeText(debug?.guidelineContentSnapshot, '')
  const rawAuditSnapshot = getSafeText(debug?.rawAuditResultSnapshot, '')
  const hasDebugSnapshot = isRenderableText(guidelineSnapshot) || isRenderableText(rawAuditSnapshot)

  return (
    <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] sm:p-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-xs uppercase tracking-[0.2em] text-slate-500">산출근거</p>
          <h2 className="mt-2 text-xl font-semibold text-slate-900">괴리율 계산 증거</h2>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <span className={`rounded-full border px-3 py-1 text-xs font-semibold ${complianceClassName}`}>
            {formatComplianceLabel(compliance)}
          </span>
          <span className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-xs font-semibold text-slate-600">
            종합 점수: {typeof inspection.overallScore === 'number' ? formatScore(inspection.overallScore) : '미산정'}
          </span>
        </div>
      </div>

      <div className="mt-5 space-y-4">
        <div>
          <div className="flex items-center justify-between gap-3">
            <h3 className="text-sm font-semibold text-slate-900">체크리스트</h3>
            <span className="text-xs text-slate-500">주제별 근거 확인 결과</span>
          </div>

          {checklist.length > 0 ? (
            <div className="mt-3 space-y-3">
              {checklist.map((item, index) => (
                <div key={`${item.topic}-${index}`} className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="min-w-0">
                      <p className="text-sm font-semibold text-slate-900">{item.topic}</p>
                      <p className="mt-1 text-xs text-slate-500">
                        근거 상태: {item.found ? '발견됨' : '미발견'}
                      </p>
                    </div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span
                        className={`rounded-full px-3 py-1 text-xs font-semibold ${
                          item.found ? 'bg-emerald-100 text-emerald-700' : 'bg-rose-100 text-rose-700'
                        }`}
                      >
                        {item.found ? 'FOUND' : 'MISSING'}
                      </span>
                      <span className="rounded-full border border-slate-200 bg-white px-3 py-1 text-xs font-semibold text-slate-600">
                        점수: {formatScore(item.score)}
                      </span>
                    </div>
                  </div>

                  <div className="mt-3 rounded-xl border border-slate-200 bg-white px-3 py-2">
                    <p className="text-xs uppercase tracking-[0.16em] text-slate-400">근거 문장</p>
                    <p className="mt-1 text-sm leading-6 text-slate-700">
                      {item.evidence}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <p className="mt-3 rounded-2xl border border-dashed border-slate-200 bg-slate-50 px-4 py-6 text-sm text-slate-500">
              체크리스트 데이터가 없습니다.
            </p>
          )}
        </div>

        <div className="grid gap-4 lg:grid-cols-2">
          <div className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <h3 className="text-sm font-semibold text-slate-900">누락된 주제</h3>
            {missingTopics.length > 0 ? (
              <ul className="mt-3 space-y-2">
                {missingTopics.map((topic, index) => (
                  <li key={`${topic}-${index}`} className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-700">
                    {topic}
                  </li>
                ))}
              </ul>
            ) : (
              <p className="mt-3 text-sm text-slate-500">누락된 주제가 없습니다.</p>
            )}
          </div>

          <div className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <h3 className="text-sm font-semibold text-slate-900">권장 사항</h3>
            {recommendations.length > 0 ? (
              <ul className="mt-3 space-y-2">
                {recommendations.map((recommendation, index) => (
                  <li key={`${recommendation}-${index}`} className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm leading-6 text-slate-700">
                    {recommendation}
                  </li>
                ))}
              </ul>
            ) : (
              <p className="mt-3 text-sm text-slate-500">권장 사항이 없습니다.</p>
            )}
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
          <h3 className="text-sm font-semibold text-slate-900">요약</h3>
            <p className="mt-3 text-sm leading-6 text-slate-700">{summary}</p>
        </div>

        {hasDebugSnapshot && (
          <details className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <summary className="cursor-pointer list-none text-sm font-semibold text-slate-900">
              디버그 스냅샷 (원인 추적용)
            </summary>
            <div className="mt-3 space-y-3">
              {isRenderableText(guidelineSnapshot) && (
                <div className="rounded-xl border border-slate-200 bg-white p-3">
                  <p className="text-xs uppercase tracking-[0.16em] text-slate-500">
                    Guideline Snapshot
                    {typeof debug?.guidelineContentLength === 'number' && ` (${debug.guidelineContentLength} chars)`}
                  </p>
                  <pre className="mt-2 max-h-52 overflow-auto whitespace-pre-wrap text-xs leading-6 text-slate-700">
                    {toPreviewText(guidelineSnapshot)}
                  </pre>
                </div>
              )}

              {isRenderableText(rawAuditSnapshot) && (
                <div className="rounded-xl border border-slate-200 bg-white p-3">
                  <p className="text-xs uppercase tracking-[0.16em] text-slate-500">
                    Raw Audit Result Snapshot
                    {typeof debug?.rawAuditResultLength === 'number' && ` (${debug.rawAuditResultLength} chars)`}
                  </p>
                  <pre className="mt-2 max-h-64 overflow-auto whitespace-pre-wrap text-xs leading-6 text-slate-700">
                    {toPreviewText(rawAuditSnapshot)}
                  </pre>
                </div>
              )}
            </div>
          </details>
        )}
      </div>
    </section>
  )
}

export default GapRateEvidencePanel
