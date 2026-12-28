import apiClient from './apiClient'
import type {
  StudentCourseListResponse,
  StudentCoursePostsResponse,
  StudentEnrollmentListResponse,
  StudentEnrollmentItem,
  StudentQnaItem,
  StudentQnaListResponse,
  StudentQnaMutationPayload,
} from '@/types/student'

export const fetchStudentCourses = async (params?: {
  page?: number
  size?: number
}): Promise<StudentCourseListResponse> => {
  const page = typeof params?.page === 'number' ? params.page : 0
  const size = typeof params?.size === 'number' ? params.size : 20

  const res = await apiClient.get<{ success: boolean; data: StudentCourseListResponse }>(
    '/student/courses',
    { params: { page, size } },
  )
  return res.data.data
}

export const fetchStudentCoursePosts = async (
  courseId: number,
): Promise<StudentCoursePostsResponse> => {
  const res = await apiClient.get<{ success: boolean; data: StudentCoursePostsResponse }>(
    `/student/courses/${courseId}/posts`,
  )
  return res.data.data
}

export const fetchStudentPostVideoBlob = async (postId: number): Promise<Blob> => {
  const res = await apiClient.get<Blob>(`/student/posts/${postId}/video`, {
    responseType: 'blob',
  })
  return res.data
}

type StudentQnaResponseData = StudentQnaListResponse | StudentQnaItem[] | { items?: StudentQnaItem[] }
type StudentQnaSingleResponseData = StudentQnaItem | { item?: StudentQnaItem }
type StudentQnaResolvedResponse = {
  qnaId: number
  resolved: boolean
  updatedAt: string
}

const toPositiveInteger = (value: unknown): number | null => {
  if (typeof value === 'number' && Number.isInteger(value) && value > 0) {
    return value
  }
  if (typeof value === 'string') {
    const next = Number(value)
    if (Number.isInteger(next) && next > 0) {
      return next
    }
  }
  return null
}

const normalizeQnaItem = (input: unknown, fallbackId: number): StudentQnaItem => {
  const raw = typeof input === 'object' && input !== null ? (input as Record<string, unknown>) : {}
  const qnaId =
    toPositiveInteger(raw['qnaId']) ?? toPositiveInteger(raw['id']) ?? fallbackId
  const hasAttachment = raw['hasAttachment'] === true

  const attachmentNameCandidates = [
    raw['attachmentName'],
    raw['attachmentFileName'],
    raw['attachmentOriginalName'],
  ]
  const attachmentName =
    attachmentNameCandidates.find((value) => typeof value === 'string' && value.trim()) ?? null

  const attachmentUrlCandidates = [raw['attachmentUrl'], raw['attachmentDownloadUrl']]
  const attachmentUrlFromResponse =
    attachmentUrlCandidates.find((value) => typeof value === 'string' && value.trim()) ?? null
  const attachmentUrl =
    typeof attachmentUrlFromResponse === 'string'
      ? attachmentUrlFromResponse
      : hasAttachment
        ? `/api/student/qna/${qnaId}/attachment`
        : null

  return {
    qnaId,
    courseId: toPositiveInteger(raw['courseId']),
    lectureId: toPositiveInteger(raw['lectureId']),
    targetType: raw['targetType'] === 'AI' ? 'AI' : 'INSTRUCTOR',
    visibility: raw['visibility'] === 'PRIVATE' ? 'PRIVATE' : 'PUBLIC',
    resolved: raw['resolved'] === true,
    title: typeof raw['title'] === 'string' ? raw['title'] : '',
    content: typeof raw['content'] === 'string' ? raw['content'] : '',
    attachmentName:
      typeof attachmentName === 'string' ? attachmentName : null,
    attachmentUrl:
      typeof attachmentUrl === 'string' ? attachmentUrl : null,
    answerContent:
      typeof raw['answerContent'] === 'string' ? raw['answerContent'] : null,
    answeredByName:
      typeof raw['answeredByName'] === 'string' ? raw['answeredByName'] : null,
    answeredAt:
      typeof raw['answeredAt'] === 'string' ? raw['answeredAt'] : null,
    createdAt: typeof raw['createdAt'] === 'string' ? raw['createdAt'] : '',
    updatedAt: typeof raw['updatedAt'] === 'string' ? raw['updatedAt'] : '',
  }
}

const normalizeQnaItems = (input: StudentQnaResponseData): StudentQnaItem[] => {
  const rawItems = Array.isArray(input)
    ? input
    : Array.isArray(input.items)
      ? input.items
      : []
  return rawItems.map((item, index) => normalizeQnaItem(item, index + 1))
}

const normalizeQnaSingle = (input: StudentQnaSingleResponseData): StudentQnaItem => {
  const rawItem =
    typeof input === 'object' && input !== null && 'item' in input
      ? input.item
      : input
  return normalizeQnaItem(rawItem, 1)
}

const buildQnaFormData = (payload: StudentQnaMutationPayload): FormData => {
  const formData = new FormData()
  formData.append('title', payload.title)
  formData.append('content', payload.content)
  formData.append('courseId', String(payload.courseId))
  if (typeof payload.lectureId === 'number' && payload.lectureId > 0) {
    formData.append('lectureId', String(payload.lectureId))
  }
  if (payload.targetType) {
    formData.append('targetType', payload.targetType)
  }
  if (payload.visibility) {
    formData.append('visibility', payload.visibility)
  }
  if (payload.removeAttachment) {
    formData.append('removeAttachment', 'true')
  }
  if (payload.attachmentFile) {
    formData.append('attachment', payload.attachmentFile)
  }
  return formData
}

export const fetchStudentQna = async (): Promise<StudentQnaListResponse> => {
  const res = await apiClient.get<{ success: boolean; data: StudentQnaResponseData }>('/student/qna')
  return { items: normalizeQnaItems(res.data.data) }
}

export const createStudentQna = async (
  payload: StudentQnaMutationPayload,
): Promise<StudentQnaItem> => {
  const res = await apiClient.post<{ success: boolean; data: StudentQnaSingleResponseData }>(
    '/student/qna',
    buildQnaFormData(payload),
  )
  return normalizeQnaSingle(res.data.data)
}

export const updateStudentQna = async (
  qnaId: number,
  payload: StudentQnaMutationPayload,
): Promise<StudentQnaItem> => {
  const res = await apiClient.patch<{ success: boolean; data: StudentQnaSingleResponseData }>(
    `/student/qna/${qnaId}`,
    buildQnaFormData(payload),
  )
  return normalizeQnaSingle(res.data.data)
}

export const updateStudentQnaResolved = async (
  qnaId: number,
  resolved: boolean,
): Promise<StudentQnaResolvedResponse> => {
  const res = await apiClient.patch<{ success: boolean; data: StudentQnaResolvedResponse }>(
    `/student/qna/${qnaId}/resolved`,
    { resolved },
  )
  return res.data.data
}

const normalizeEnrollmentItem = (input: unknown, fallbackId: number): StudentEnrollmentItem => {
  const raw = typeof input === 'object' && input !== null ? (input as Record<string, unknown>) : {}
  return {
    enrollmentId: toPositiveInteger(raw['enrollmentId']) ?? fallbackId,
    courseId: toPositiveInteger(raw['courseId']) ?? 0,
    courseCode: typeof raw['courseCode'] === 'string' ? raw['courseCode'] : '',
    courseName: typeof raw['courseName'] === 'string' ? raw['courseName'] : '',
    instructorName: typeof raw['instructorName'] === 'string' ? raw['instructorName'] : '',
    status:
      raw['status'] === 'APPROVED'
        ? 'APPROVED'
        : raw['status'] === 'REJECTED'
          ? 'REJECTED'
          : 'PENDING',
    decisionReason: typeof raw['decisionReason'] === 'string' ? raw['decisionReason'] : null,
    requestedAt: typeof raw['requestedAt'] === 'string' ? raw['requestedAt'] : '',
    decidedAt: typeof raw['decidedAt'] === 'string' ? raw['decidedAt'] : null,
  }
}

export const createStudentEnrollment = async (courseCode: string): Promise<StudentEnrollmentItem> => {
  const res = await apiClient.post<{ success: boolean; data: unknown }>('/student/enrollments', { courseCode })
  return normalizeEnrollmentItem(res.data.data, 1)
}

export const fetchStudentEnrollments = async (): Promise<StudentEnrollmentListResponse> => {
  const res = await apiClient.get<{ success: boolean; data: { items?: unknown[] } | unknown[] }>(
    '/student/enrollments',
  )
  const data = res.data.data
  const rawItems = Array.isArray(data) ? data : Array.isArray(data.items) ? data.items : []
  return {
    items: rawItems.map((item, index) => normalizeEnrollmentItem(item, index + 1)),
  }
}
