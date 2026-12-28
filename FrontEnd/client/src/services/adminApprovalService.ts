import apiClient from './apiClient'
import type { TeacherApprovalAction, TeacherApprovalItem } from '@/types/approval'
import type { ApprovalStatus } from '@/types'
import axios from 'axios'

const APPROVAL_STATUS: ApprovalStatus[] = ['PENDING', 'APPROVED', 'REJECTED']

const asRecord = (value: unknown): Record<string, unknown> | null => {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return null
  return value as Record<string, unknown>
}

const normalizeStatus = (value: unknown): ApprovalStatus => {
  if (typeof value === 'string') {
    const normalized = value.trim().toUpperCase()
    if (APPROVAL_STATUS.includes(normalized as ApprovalStatus)) {
      return normalized as ApprovalStatus
    }
  }
  return 'PENDING'
}

const parsePendingTeacher = (value: unknown): TeacherApprovalItem | null => {
  const record = asRecord(value)
  if (!record) return null
  const idRaw = record['id'] ?? record['teacherId'] ?? record['userId']
  const id =
    typeof idRaw === 'number' || typeof idRaw === 'string' ? String(idRaw) : null
  const email = typeof record['email'] === 'string' ? record['email'] : null
  const name = typeof record['name'] === 'string' ? record['name'] : null
  if (!id || !email || !name) return null

  return {
    id,
    email,
    name,
    school: typeof record['school'] === 'string' ? record['school'] : null,
    department: typeof record['department'] === 'string' ? record['department'] : null,
    approvalStatus: normalizeStatus(record['approvalStatus'] ?? record['status']),
    createdAt:
      typeof record['createdAt'] === 'string'
        ? record['createdAt']
        : typeof record['requestedAt'] === 'string'
          ? record['requestedAt']
          : undefined,
  }
}

const parsePendingList = (value: unknown): TeacherApprovalItem[] => {
  if (Array.isArray(value)) {
    return value.map(parsePendingTeacher).filter((item): item is TeacherApprovalItem => !!item)
  }
  const record = asRecord(value)
  const list =
    (Array.isArray(record?.['items']) ? record['items'] : null) ??
    (Array.isArray(record?.['teachers']) ? record['teachers'] : null) ??
    (Array.isArray(record?.['pendingTeachers']) ? record['pendingTeachers'] : null)
  if (!list) return []
  return list.map(parsePendingTeacher).filter((item): item is TeacherApprovalItem => !!item)
}

export const fetchPendingTeachers = async (): Promise<TeacherApprovalItem[]> => {
  const res = await apiClient.get<{ success?: boolean; data?: unknown }>('/admin/teachers/pending')
  return parsePendingList(res.data.data ?? res.data)
}

export const updateTeacherApproval = async (
  teacherId: string,
  action: TeacherApprovalAction,
): Promise<void> => {
  try {
    await apiClient.patch<{ success?: boolean; data?: unknown }>('/admin/teachers/approval', {
      teacherId: Number(teacherId),
      action,
    })
  } catch (error: unknown) {
    // Backward-compat for alternate backend contract and PATCH-blocking proxies.
    if (shouldFallbackToLegacyApproval(error)) {
      await apiClient.post<{ success?: boolean; data?: unknown }>(
        `/admin/teachers/${teacherId}/approval`,
        { action },
      )
      return
    }
    throw error
  }
}

const shouldFallbackToLegacyApproval = (error: unknown): boolean => {
  if (!axios.isAxiosError(error)) return false
  const status = error.response?.status
  if (!status) return false
  if (status === 401) return false

  // Allow fallback for common method/path/proxy mismatch errors.
  return [400, 403, 404, 405, 415, 422, 500, 501, 502, 503, 504].includes(status)
}
