import type { ApprovalStatus } from '@/types'

export type TeacherApprovalAction = 'APPROVE' | 'REJECT'

export type TeacherApprovalItem = {
  id: string
  email: string
  name: string
  school: string | null
  department: string | null
  approvalStatus: ApprovalStatus
  createdAt?: string
}
