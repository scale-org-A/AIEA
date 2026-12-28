type LearningObjectiveEditorProps = {
  objectives: string[]
  onChange: (nextObjectives: string[]) => void
  disabled?: boolean
  title?: string
  helperText?: string
}

function LearningObjectiveEditor({
  objectives,
  onChange,
  disabled = false,
  title = '학습목표',
  helperText = '강의에서 반드시 다룰 핵심 목표를 여러 개 입력해 주세요.',
}: LearningObjectiveEditorProps) {
  const safeObjectives = objectives.length > 0 ? objectives : ['']

  const updateObjective = (index: number, value: string) => {
    onChange(safeObjectives.map((item, itemIndex) => (itemIndex === index ? value : item)))
  }

  const addObjective = () => {
    onChange([...safeObjectives, ''])
  }

  const removeObjective = (index: number) => {
    if (safeObjectives.length === 1) {
      onChange([''])
      return
    }
    onChange(safeObjectives.filter((_, itemIndex) => itemIndex !== index))
  }

  return (
    <div className="space-y-3 rounded-2xl border border-slate-200 bg-slate-50 p-4">
      <div className="flex items-center justify-between gap-3">
        <div>
          <p className="text-sm font-medium text-slate-700">{title}</p>
          <p className="mt-1 text-xs text-slate-500">{helperText}</p>
        </div>
        <button
          type="button"
          onClick={addObjective}
          disabled={disabled}
          className="rounded-full border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400 disabled:cursor-not-allowed disabled:opacity-60"
        >
          + 목표 추가
        </button>
      </div>

      <div className="space-y-2">
        {safeObjectives.map((objective, index) => (
          <div key={index} className="flex items-start gap-2">
            <textarea
              value={objective}
              onChange={(event) => updateObjective(index, event.target.value)}
              disabled={disabled}
              rows={2}
              placeholder={`학습목표 ${index + 1}`}
              className="min-h-[72px] flex-1 rounded-2xl border border-slate-200 bg-white px-4 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none disabled:cursor-not-allowed disabled:opacity-60"
            />
            <button
              type="button"
              onClick={() => removeObjective(index)}
              disabled={disabled}
              className="rounded-full border border-rose-300 px-3 py-2 text-xs font-semibold text-rose-700 transition hover:border-rose-400 hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-60"
            >
              삭제
            </button>
          </div>
        ))}
      </div>

      <p className="text-xs text-slate-500">
        저장 시 빈 항목은 제외되며, 입력한 순서대로 분석 기준에 사용됩니다.
      </p>
    </div>
  )
}

export default LearningObjectiveEditor
