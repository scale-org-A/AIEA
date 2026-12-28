import apiClient from './apiClient'
import type { AuthAuditLogItem, AuthAuditLogListResponse, UserRole } from '@/types'

const asRecord = (value: unknown): Record<string, unknown> | null => {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return null
  return value as Record<string, unknown>
}

const parseString = (value: unknown): string | null => {
  if (typeof value === 'string') {
    const normalized = value.trim()
    return normalized.length > 0 ? normalized : null
  }
  return null
}

const parseUserRole = (value: unknown): UserRole | null => {
  if (typeof value !== 'string') return null
  const normalized = value.trim().toUpperCase()
  if (['ADMIN', 'INSTRUCTOR', 'STUDENT'].includes(normalized)) {
    return normalized as UserRole
  }
  return null
}

const parseLogItem = (value: unknown): AuthAuditLogItem | null => {
  const record = asRecord(value)
  if (!record) return null

  const idRaw = record['id'] ?? record['logId']
  const id = typeof idRaw === 'number' || typeof idRaw === 'string' ? String(idRaw) : null
  const createdAt = parseString(record['createdAt']) ?? parseString(record['timestamp'])
  if (!id || !createdAt) return null

  return {
    id,
    eventName: parseString(record['eventName']) ?? '-',
    outcome: parseString(record['outcome']) ?? '-',
    actorRole: parseUserRole(record['actorRole']) ?? null,
    actorUserId:
      typeof record['actorUserId'] === 'number' || typeof record['actorUserId'] === 'string'
        ? String(record['actorUserId'])
        : null,
    errorCode: parseString(record['errorCode']),
    emailHash: parseString(record['emailHash']),
    clientIp: parseString(record['clientIp']),
    userAgent: parseString(record['userAgent']),
    endpoint: parseString(record['endpoint']),
    requestId: parseString(record['requestId']),
    createdAt,
  }
}

const parsePagination = (value: unknown) => {
  const record = asRecord(value)
  if (!record) {
    return { page: 0, size: 0, totalElements: 0, totalPages: 0 }
  }

  const parseNumber = (field: unknown): number => {
    if (typeof field === 'number') return field
    if (typeof field === 'string') {
      const parsed = Number(field)
      return Number.isFinite(parsed) ? parsed : 0
    }
    return 0
  }

  return {
    page: parseNumber(record['page']),
    size: parseNumber(record['size']),
    totalElements: parseNumber(record['totalElements'] ?? record['total']),
    totalPages: parseNumber(record['totalPages']),
  }
}

export const fetchAuthAuditLogs = async (
  params: {
    role?: string
    outcome?: string
    eventName?: string
    requestId?: string
    endpoint?: string
    from?: string
    to?: string
    page?: number
    size?: number
  } = {},
): Promise<AuthAuditLogListResponse> => {
  const res = await apiClient.get<{ success?: boolean; data?: unknown }>('/admin/auth-logs', {
    params: {
      role: params.role,
      outcome: params.outcome,
      eventName: params.eventName,
      requestId: params.requestId,
      endpoint: params.endpoint,
      from: params.from,
      to: params.to,
      page: params.page ?? 0,
      size: params.size ?? 20,
    },
  })

  const payload = res.data.data ?? res.data
  const record = asRecord(payload)
  const logsValue = record?.['logs'] ?? record?.['items'] ?? []
  const logs = Array.isArray(logsValue)
    ? logsValue.map(parseLogItem).filter((item): item is AuthAuditLogItem => Boolean(item))
    : []

  const pagination = parsePagination(record?.['pagination'] ?? record)
  return { logs, pagination }
}
