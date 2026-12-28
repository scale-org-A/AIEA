export type ApiStatus = 'idle' | 'loading' | 'success' | 'error'

export type WithId<TId = string> = {
  id: TId
}

export type PaginatedResponse<T> = {
  items: T[]
  total: number
  page: number
  pageSize: number
}

export type UserRole = 'INSTRUCTOR' | 'STUDENT' | 'ADMIN'

export type ApprovalStatus = 'PENDING' | 'APPROVED' | 'REJECTED'
export type StudentSchoolLevel = 'ELEMENTARY' | 'MIDDLE' | 'HIGH' | 'UNIVERSITY'

export type AuthUser = {
  id: string
  email: string
  name: string
  role: UserRole
  approvalStatus?: ApprovalStatus
  school?: string | null
  department?: string | null
  studentGrade?: number | null
  studentClass?: number | null
  studentNumber?: number | null
  schoolLevel?: StudentSchoolLevel | null
  studentId?: number | null
}

export type AuthAuditLogItem = {
  id: string
  eventName: string
  outcome: string
  actorRole: UserRole | null
  actorUserId: string | null
  errorCode: string | null
  emailHash: string | null
  clientIp: string | null
  userAgent: string | null
  endpoint: string | null
  requestId: string | null
  createdAt: string
}

export type AuthAuditLogListResponse = {
  logs: AuthAuditLogItem[]
  pagination: {
    page: number
    size: number
    totalElements: number
    totalPages: number
  }
}
