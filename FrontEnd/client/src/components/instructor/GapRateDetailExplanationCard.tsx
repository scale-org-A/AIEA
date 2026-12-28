import type { InstructorSttInspectionResult } from '@/types/instructor'
import { getSafeText } from '@/utils/textQuality'

type GapRateDetailExplanationCardProps = {
  inspection: InstructorSttInspectionResult | null
  isLoading: boolean
}

function formatValue(value: number | null | undefined, suffix = '') {
  if (typeof value !== 'number') return '미산정'
  return `${value}${suffix}`
}

function GapRateDetailExplanationCard({ inspection, isLoading }: GapRateDetailExplanationCardProps) {
  if (isLoading) {
    return (
      <section className="mt-4 rounded-2xl border border-slate-200 bg-white/90 p-4">
        <p className="text-sm text-slate-600">최신 STT 기준으로 괴리율 근거를 계산 중입니다.</p>
      </section>
    )
  }

  if (!inspection) {
    return (
      <section className="mt-4 rounded-2xl border border-slate-200 bg-white/90 p-4">
        <p className="text-sm text-slate-600">재산출이 완료되면 괴리율 세부사항이 표시됩니다.</p>
      </section>
    )
  }

  const checklist = inspection.checklist ?? []
  const foundCount = checklist.filter((item) => item.found).length
  const missingFromChecklist = checklist
    .filter((item) => !item.found)
    .map((item) => getSafeText(item.topic, '확인 불가 주제'))
  const missingTopics = inspection.missingTopics ?? []
  const topMissingTopics = (missingTopics.length > 0 ? missingTopics : missingFromChecklist)
    .map((topic) => getSafeText(topic, '확인 불가 주제'))
    .slice(0, 3)
    .filter((topic) => topic.length > 0)
  const summary = getSafeText(inspection.summary, '요약 근거가 아직 없습니다.')

  const analysisMessage = getSafeText(inspection.analysisMessage, '')
  const alignment = inspection.overallAlignment ?? inspection.overallScore ?? null

  return (
    <section className="mt-4 rounded-2xl border border-slate-200 bg-white/95 p-4 shadow-[0_12px_30px_-20px_rgba(15,23,42,0.35)]">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <p className="text-xs uppercase tracking-[0.2em] text-slate-500">세부사항</p>
        <span className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-xs font-semibold text-slate-700">
          준수 판정: {inspection.compliance ?? '미정'}
        </span>
      </div>

      <h3 className="mt-2 text-lg font-semibold text-slate-900">왜 이 괴리율인가요?</h3>

      <div className="mt-3 grid gap-3 sm:grid-cols-2">
        <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
          <p className="text-xs uppercase tracking-[0.16em] text-slate-500">계산식</p>
          <p className="mt-1 text-sm font-semibold text-slate-900">
            100 - {formatValue(alignment)} = {formatValue(inspection.gapRate, '%')}
          </p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
          <p className="text-xs uppercase tracking-[0.16em] text-slate-500">체크리스트 충족도</p>
          <p className="mt-1 text-sm font-semibold text-slate-900">
            {checklist.length > 0 ? `${foundCount} / ${checklist.length} 충족` : '체크리스트 없음'}
          </p>
        </div>
      </div>

      <div className="mt-3 rounded-xl border border-slate-200 bg-slate-50 p-3">
        <p className="text-xs uppercase tracking-[0.16em] text-slate-500">핵심 미충족 주제</p>
        {topMissingTopics.length > 0 ? (
          <ul className="mt-2 space-y-1">
            {topMissingTopics.map((topic, index) => (
              <li key={`${topic}-${index}`} className="text-sm text-slate-800">
                {index + 1}. {topic}
              </li>
            ))}
          </ul>
        ) : (
          <p className="mt-2 text-sm text-slate-600">미충족 주제가 없거나 모든 항목을 충족했습니다.</p>
        )}
      </div>

      <div className="mt-3 rounded-xl border border-slate-200 bg-slate-50 p-3">
        <p className="text-xs uppercase tracking-[0.16em] text-slate-500">요약 근거</p>
        <p className="mt-2 text-sm leading-6 text-slate-700">{summary}</p>
        {analysisMessage && <p className="mt-2 text-xs text-slate-500">{analysisMessage}</p>}
      </div>
    </section>
  )
}

export default GapRateDetailExplanationCard
