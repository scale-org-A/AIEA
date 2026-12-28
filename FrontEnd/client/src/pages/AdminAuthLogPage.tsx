import { useCallback, useEffect, useMemo, useState } from 'react'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { fetchAuthAuditLogs } from '@/services/adminAuthLogService'
import type { AuthAuditLogItem } from '@/types'

const roleOptions: Array<{ label: string; value: string }> = [
  { label: '전체', value: '' },
  { label: '관리자', value: 'ADMIN' },
  { label: '강사', value: 'INSTRUCTOR' },
  { label: '학생', value: 'STUDENT' },
]

const outcomeOptions: Array<{ label: string; value: string }> = [
  { label: '전체', value: '' },
  { label: '성공', value: 'SUCCESS' },
  { label: '실패', value: 'FAILURE' },
]

const formatDateTime = (value: string) => {
  try {
    return new Intl.DateTimeFormat('ko-KR', {
      dateStyle: 'short',
      timeStyle: 'short',
    }).format(new Date(value))
  } catch {
    return value
  }
}

const toApiDateTime = (value: string) => {
  if (!value) return undefined
  return value.length === 16 ? `${value}:00` : value
}

const outcomeBadgeClass = (outcome: string) => {
  if (outcome.toUpperCase() === 'SUCCESS') {
    return 'border border-emerald-200 bg-emerald-50 text-emerald-700'
  }
  if (outcome.toUpperCase() === 'FAILURE') {
    return 'border border-rose-200 bg-rose-50 text-rose-700'
  }
  return 'border border-slate-200 bg-slate-100 text-slate-700'
}

function AdminAuthLogPage() {
  const [logs, setLogs] = useState<AuthAuditLogItem[]>([])
  const [page, setPage] = useState(0)
  const [pageSize] = useState(20)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [filterRole, setFilterRole] = useState('')
  const [filterOutcome, setFilterOutcome] = useState('')
  const [filterEventName, setFilterEventName] = useState('')
  const [filterRequestId, setFilterRequestId] = useState('')
  const [filterEndpoint, setFilterEndpoint] = useState('')
  const [filterFrom, setFilterFrom] = useState('')
  const [filterTo, setFilterTo] = useState('')
  const [selectedLog, setSelectedLog] = useState<AuthAuditLogItem | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useDocumentTitle('관리자 인증 로그 | Audit Client')

  const loadLogs = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const response = await fetchAuthAuditLogs({
        role: filterRole || undefined,
        outcome: filterOutcome || undefined,
        eventName: filterEventName || undefined,
        requestId: filterRequestId || undefined,
        endpoint: filterEndpoint || undefined,
        from: toApiDateTime(filterFrom),
        to: toApiDateTime(filterTo),
        page,
        size: pageSize,
      })
      setLogs(response.logs)
      setTotalPages(response.pagination.totalPages)
      setTotalElements(response.pagination.totalElements)
    } catch (loadError) {
      const message =
        loadError instanceof Error ? loadError.message : '로그를 불러오지 못했습니다.'
      setError(message)
      setLogs([])
      setTotalPages(0)
      setTotalElements(0)
    } finally {
      setLoading(false)
    }
  }, [
    filterEndpoint,
    filterEventName,
    filterFrom,
    filterOutcome,
    filterRequestId,
    filterRole,
    filterTo,
    page,
    pageSize,
  ])

  useEffect(() => {
    void loadLogs()
  }, [loadLogs])

  const handleSearch = () => {
    setPage(0)
    void loadLogs()
  }

  const canPrev = page > 0
  const canNext = page + 1 < totalPages

  const copyText = async (value: string) => {
    try {
      await navigator.clipboard.writeText(value)
    } catch {
      // Ignore clipboard errors to keep table actions non-blocking.
    }
  }

  const rows = useMemo(
    () =>
      logs.map((log) => (
        <tr key={log.id} className="border-b border-slate-200 even:bg-slate-50/40">
          <td className="px-3 py-3 text-sm text-slate-700">{log.eventName}</td>
          <td className="px-3 py-3 text-sm">
            <span className={['rounded-full px-2 py-1 text-xs font-semibold', outcomeBadgeClass(log.outcome)].join(' ')}>
              {log.outcome}
            </span>
          </td>
          <td className="px-3 py-3 text-sm text-slate-600">{log.actorRole ?? '-'}</td>
          <td className="px-3 py-3 text-sm text-slate-600">{log.actorUserId ?? '-'}</td>
          <td className="px-3 py-3 text-sm text-slate-600">{log.errorCode ?? '-'}</td>
          <td className="px-3 py-3 text-sm text-slate-600">{log.endpoint ?? '-'}</td>
          <td className="px-3 py-3 text-sm text-slate-600">
            <div className="flex items-center gap-2">
              <span>{log.requestId ?? '-'}</span>
              {log.requestId && (
                <button
                  type="button"
                  onClick={() => void copyText(log.requestId!)}
                  className="rounded border border-slate-300 px-1.5 py-0.5 text-[11px] text-slate-700 transition hover:border-sky-200/80"
                >
                  복사
                </button>
              )}
            </div>
          </td>
          <td className="px-3 py-3 text-sm text-slate-600">{formatDateTime(log.createdAt)}</td>
          <td className="px-3 py-3 text-sm">
            <button
              type="button"
              onClick={() => setSelectedLog(log)}
              className="rounded border border-slate-300 px-2 py-1 text-xs text-slate-700 transition hover:border-sky-200/80"
            >
              상세
            </button>
          </td>
        </tr>
      )),
    [logs],
  )

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="rounded-[24px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] sm:flex sm:items-center sm:justify-between sm:p-6">
        <div>
          <p className="text-sm uppercase tracking-[0.2em] text-slate-500">Admin</p>
          <h1 className="text-3xl font-semibold text-slate-900">인증/로그인 로그</h1>
          <p className="text-slate-500">관리자 인증 이벤트를 조회하고 원인을 추적하세요.</p>
        </div>
        <button
          type="button"
          disabled={loading}
          onClick={() => void loadLogs()}
          className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 transition hover:border-sky-200/80 hover:bg-slate-100 hover:text-slate-900 disabled:cursor-not-allowed disabled:opacity-70"
        >
          {loading ? '불러오는 중...' : '로그 새로고침'}
        </button>
      </header>

      <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <div className="grid gap-4 lg:grid-cols-3">
          <label className="space-y-2 text-sm text-slate-600">
            <span>역할</span>
            <select
              value={filterRole}
              onChange={(event) => setFilterRole(event.target.value)}
              className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-slate-400"
            >
              {roleOptions.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </select>
          </label>

          <label className="space-y-2 text-sm text-slate-600">
            <span>결과</span>
            <select
              value={filterOutcome}
              onChange={(event) => setFilterOutcome(event.target.value)}
              className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-slate-400"
            >
              {outcomeOptions.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </select>
          </label>

          <label className="space-y-2 text-sm text-slate-600">
            <span>이벤트명</span>
            <input
              value={filterEventName}
              onChange={(event) => setFilterEventName(event.target.value)}
              placeholder="예: AUTH_INVALID_TOKEN"
              className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-slate-400"
            />
          </label>

          <label className="space-y-2 text-sm text-slate-600">
            <span>request_id</span>
            <input
              value={filterRequestId}
              onChange={(event) => setFilterRequestId(event.target.value)}
              placeholder="예: e6b2a4..."
              className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-slate-400"
            />
          </label>

          <label className="space-y-2 text-sm text-slate-600">
            <span>엔드포인트</span>
            <input
              value={filterEndpoint}
              onChange={(event) => setFilterEndpoint(event.target.value)}
              placeholder="예: /api/admin/auth/login"
              className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-slate-400"
            />
          </label>

          <div className="grid grid-cols-2 gap-2">
            <label className="space-y-2 text-sm text-slate-600">
              <span>시작 시각</span>
              <input
                type="datetime-local"
                value={filterFrom}
                onChange={(event) => setFilterFrom(event.target.value)}
                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-slate-400"
              />
            </label>
            <label className="space-y-2 text-sm text-slate-600">
              <span>종료 시각</span>
              <input
                type="datetime-local"
                value={filterTo}
                onChange={(event) => setFilterTo(event.target.value)}
                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none transition focus:border-slate-400"
              />
            </label>
          </div>
        </div>

        <div className="mt-4 flex items-center gap-2">
          <button
            type="button"
            onClick={handleSearch}
            disabled={loading}
            className="rounded-xl bg-sky-400/70 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-60"
          >
            검색
          </button>
          <button
            type="button"
            onClick={() => {
              setFilterRole('')
              setFilterOutcome('')
              setFilterEventName('')
              setFilterRequestId('')
              setFilterEndpoint('')
              setFilterFrom('')
              setFilterTo('')
              setPage(0)
            }}
            className="rounded-xl border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:border-sky-200/80"
          >
            초기화
          </button>
        </div>
      </section>

      {error && (
        <div className="rounded-2xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          {error}
        </div>
      )}

      <section className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50 text-slate-500">
            <tr>
              <th className="px-3 py-3 font-medium">이벤트</th>
              <th className="px-3 py-3 font-medium">결과</th>
              <th className="px-3 py-3 font-medium">역할</th>
              <th className="px-3 py-3 font-medium">사용자 ID</th>
              <th className="px-3 py-3 font-medium">에러 코드</th>
              <th className="px-3 py-3 font-medium">엔드포인트</th>
              <th className="px-3 py-3 font-medium">request_id</th>
              <th className="px-3 py-3 font-medium">시간</th>
              <th className="px-3 py-3 font-medium">상세</th>
            </tr>
          </thead>
          <tbody>{loading ? null : rows}</tbody>
        </table>
        {loading && (
          <div className="px-5 py-8 text-sm text-slate-500">로그를 불러오는 중입니다...</div>
        )}
        {!loading && logs.length === 0 && (
          <div className="px-5 py-8 text-sm text-slate-500">
            조회 결과가 없습니다. 필터를 완화하거나 기간을 넓혀 다시 시도하세요.
          </div>
        )}
      </section>

      <section className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <p className="text-sm text-slate-500">
          페이지 {page + 1} / {Math.max(totalPages, 1)} · 총 {totalElements}건
        </p>
        <div className="flex items-center gap-2">
          <button
            type="button"
            disabled={!canPrev || loading}
            onClick={() => setPage((prev) => Math.max(prev - 1, 0))}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 transition hover:border-sky-200/80 disabled:cursor-not-allowed disabled:opacity-60"
          >
            이전
          </button>
          <button
            type="button"
            disabled={!canNext || loading}
            onClick={() => setPage((prev) => prev + 1)}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 transition hover:border-sky-200/80 disabled:cursor-not-allowed disabled:opacity-60"
          >
            다음
          </button>
        </div>
      </section>

      {selectedLog && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/45 p-4">
          <div className="w-full max-w-2xl rounded-2xl border border-slate-200 bg-white p-5 shadow-xl">
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-semibold text-slate-900">로그 상세</h2>
              <button
                type="button"
                onClick={() => setSelectedLog(null)}
                className="rounded border border-slate-300 px-2 py-1 text-xs text-slate-700 transition hover:border-sky-200/80"
              >
                닫기
              </button>
            </div>
            <dl className="mt-4 grid grid-cols-[140px_1fr] gap-2 text-sm text-slate-600">
              <dt>이벤트</dt><dd>{selectedLog.eventName}</dd>
              <dt>결과</dt><dd>{selectedLog.outcome}</dd>
              <dt>역할</dt><dd>{selectedLog.actorRole ?? '-'}</dd>
              <dt>사용자 ID</dt><dd>{selectedLog.actorUserId ?? '-'}</dd>
              <dt>에러 코드</dt><dd>{selectedLog.errorCode ?? '-'}</dd>
              <dt>엔드포인트</dt><dd>{selectedLog.endpoint ?? '-'}</dd>
              <dt>request_id</dt><dd>{selectedLog.requestId ?? '-'}</dd>
              <dt>IP</dt><dd>{selectedLog.clientIp ?? '-'}</dd>
              <dt>User-Agent</dt><dd className="break-all">{selectedLog.userAgent ?? '-'}</dd>
              <dt>시간</dt><dd>{formatDateTime(selectedLog.createdAt)}</dd>
            </dl>
          </div>
        </div>
      )}
    </div>
  )
}

export default AdminAuthLogPage
