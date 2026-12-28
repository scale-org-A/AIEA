import { useCallback, useEffect, useMemo, useState } from 'react'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import {
  fetchPendingTeachers,
  updateTeacherApproval,
} from '@/services/adminApprovalService'
import type { TeacherApprovalAction, TeacherApprovalItem } from '@/types/approval'

function AdminTeacherApprovalPage() {
  const [items, setItems] = useState<TeacherApprovalItem[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [processingId, setProcessingId] = useState<string | null>(null)
  useDocumentTitle('강사 승인 관리 | Audit Client')

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const data = await fetchPendingTeachers()
      setItems(data.filter((item) => item.approvalStatus === 'PENDING'))
    } catch (e) {
      const message = e instanceof Error ? e.message : '대기 목록을 불러오지 못했습니다.'
      setError(message)
      setItems([])
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void load()
  }, [load])

  const handleAction = async (teacherId: string, action: TeacherApprovalAction) => {
    setProcessingId(teacherId)
    setError(null)
    try {
      await updateTeacherApproval(teacherId, action)
      setItems((prev) => prev.filter((item) => item.id !== teacherId))
    } catch (e) {
      const message = e instanceof Error ? e.message : '승인 처리 중 오류가 발생했습니다.'
      setError(message)
    } finally {
      setProcessingId(null)
    }
  }

  const totalPending = useMemo(
    () => items.filter((item) => item.approvalStatus === 'PENDING').length,
    [items],
  )

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="rounded-[24px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] sm:flex sm:items-center sm:justify-between sm:p-6">
        <div>
          <p className="text-sm uppercase tracking-[0.2em] text-slate-500">Admin</p>
          <h1 className="text-3xl font-semibold text-slate-900">강사 승인 관리</h1>
          <p className="text-slate-500">승인 대기 중인 강사 계정을 처리하세요.</p>
        </div>
        <button
          type="button"
          onClick={() => void load()}
          disabled={loading}
          className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 transition hover:border-sky-200/80 hover:text-slate-900 disabled:cursor-not-allowed disabled:opacity-70"
        >
          {loading ? '새로고침 중...' : '목록 새로고침'}
        </button>
      </header>

      <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <p className="text-sm text-slate-600">승인 대기 건수: {totalPending}</p>
        {error && <p className="mt-2 text-sm text-amber-700">{error}</p>}
      </section>

      <section className="grid gap-4">
        {items.map((item) => (
          <article
            key={item.id}
            className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
          >
            <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
              <div className="space-y-1 text-sm text-slate-600">
                <p className="text-lg font-semibold text-slate-900">{item.name}</p>
                <p>이메일: {item.email}</p>
                <p>학교: {item.school ?? '-'}</p>
                <p>학과: {item.department ?? '-'}</p>
              </div>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => void handleAction(item.id, 'APPROVE')}
                  disabled={processingId === item.id}
                  className="rounded-lg bg-sky-400/70 px-3 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-70"
                >
                  승인
                </button>
                <button
                  type="button"
                  onClick={() => void handleAction(item.id, 'REJECT')}
                  disabled={processingId === item.id}
                  className="rounded-lg border border-rose-400/60 bg-white px-3 py-2 text-sm font-semibold text-rose-700 transition hover:border-rose-300 hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-70"
                >
                  거절
                </button>
              </div>
            </div>
          </article>
        ))}
        {!loading && items.length === 0 && (
          <div className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            승인 대기 중인 강사 계정이 없습니다.
          </div>
        )}
      </section>
    </div>
  )
}

export default AdminTeacherApprovalPage
