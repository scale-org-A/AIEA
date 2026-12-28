import apiClient from './apiClient'
import type {
  Guideline,
  InstructorCourse,
  InstructorCourseUpdatePayload,
  InstructorCourseUpdateResponse,
  InstructorDeviationResponse,
  InstructorEnrollmentListResponse,
  InstructorJob,
  InstructorPostDetail,
  InstructorSttInspectionResult,
  InstructorQnaListResponse,
  JobStatus,
} from '@/types/instructor'

type JobsResponse = {
  jobs: InstructorJob[]
  pagination: { page: number; size: number; total: number; totalPages: number }
}

type UpdateInstructorPostPayload = {
  title?: string
  content?: string
  courseId?: number
  learningObjectives?: string[]
}

type UpdateInstructorPostResponse = {
  postId: number
  title: string
  content: string
  courseId: number
  learningObjectives: string[]
  updatedAt: string
}

type InstructorQnaAnswerResponse = {
  qnaId: number
  answerContent: string
  answeredByName: string | null
  answeredAt: string | null
  updatedAt: string
}

type CreateInstructorCoursePayload = {
  name: string
  syllabusFile: File
  syllabusText?: string
  learningObjectives?: string[]
}

type InstructorCourseListResponseData =
  | InstructorCourse[]
  | {
      items?: InstructorCourse[]
      courses?: InstructorCourse[]
    }

type RuntimeConfig = {
  demoMode: boolean
}

export const fetchInstructorJobs = async (
  params?: { page?: number; size?: number; status?: JobStatus | 'all' },
): Promise<JobsResponse> => {
  const res = await apiClient.get<{ success: boolean; data: JobsResponse }>('/jobs', {
    params,
  })
  return res.data.data
}

export const fetchInstructorJob = async (jobId: string): Promise<InstructorJob> => {
  const res = await apiClient.get<{ success: boolean; data: InstructorJob }>(`/jobs/${jobId}`)
  return res.data.data
}

export const fetchGuidelines = async (): Promise<Guideline[]> => {
  const res = await apiClient.get<{ success: boolean; data: Guideline[] }>('/guidelines')
  return res.data.data
}

export const updateInstructorPost = async (
  postId: number,
  payload: UpdateInstructorPostPayload,
): Promise<UpdateInstructorPostResponse> => {
  const res = await apiClient.patch<{ success: boolean; data: UpdateInstructorPostResponse }>(
    `/instructor/posts/${postId}`,
    payload,
  )
  return res.data.data
}

export const fetchInstructorPostDetail = async (postId: number): Promise<InstructorPostDetail> => {
  const res = await apiClient.get<{ success: boolean; data: InstructorPostDetail }>(`/instructor/posts/${postId}`)
  return res.data.data
}

export const inspectInstructorPostStt = async (postId: number): Promise<InstructorSttInspectionResult> => {
  const res = await apiClient.post<{ success: boolean; data: InstructorSttInspectionResult }>(
    `/instructor/posts/${postId}/stt-inspection`,
  )
  return res.data.data
}

export const recalculateInstructorPostGapRate = async (postId: number): Promise<InstructorSttInspectionResult> => {
  const res = await apiClient.post<{ success: boolean; data: InstructorSttInspectionResult }>(
    `/instructor/posts/${postId}/gap-rate/recalculate`,
  )
  return res.data.data
}

export const fetchInstructorDeviation = async (params: {
  from?: string
  to?: string
  courseId?: number
}): Promise<InstructorDeviationResponse> => {
  const res = await apiClient.get<{ success: boolean; data: InstructorDeviationResponse }>(
    '/instructor/dashboard/deviation',
    { params },
  )
  return res.data.data
}

export const deleteInstructorPost = async (postId: number): Promise<void> => {
  await apiClient.delete<{ success: boolean; data: null }>(`/instructor/posts/${postId}`)
}

export const fetchInstructorQna = async (params?: {
  page?: number
  size?: number
  courseId?: number
  resolved?: boolean
}): Promise<InstructorQnaListResponse> => {
  const res = await apiClient.get<{ success: boolean; data: InstructorQnaListResponse }>(
    '/instructor/qna',
    { params },
  )
  return res.data.data
}

export const answerInstructorQna = async (
  qnaId: number,
  answerContent: string,
): Promise<InstructorQnaAnswerResponse> => {
  const res = await apiClient.patch<{ success: boolean; data: InstructorQnaAnswerResponse }>(
    `/instructor/qna/${qnaId}/answer`,
    { answerContent },
  )
  return res.data.data
}

export const updateInstructorQnaResolved = answerInstructorQna

export const fetchInstructorQnaAttachmentBlob = async (qnaId: number): Promise<Blob> => {
  const res = await apiClient.get<Blob>(`/instructor/qna/${qnaId}/attachment`, {
    responseType: 'blob',
  })
  return res.data
}

export const fetchInstructorPendingEnrollments = async (
  courseId: number,
): Promise<InstructorEnrollmentListResponse> => {
  const res = await apiClient.get<{ success: boolean; data: InstructorEnrollmentListResponse }>(
    `/instructor/courses/${courseId}/enrollments`,
  )
  return res.data.data
}

export const decideInstructorEnrollment = async (
  courseId: number,
  enrollmentId: number,
  action: 'APPROVE' | 'REJECT',
  reason?: string,
): Promise<void> => {
  await apiClient.patch<{ success: boolean; data: unknown }>(
    `/instructor/courses/${courseId}/enrollments/${enrollmentId}`,
    {
      action,
      reason,
    },
  )
}

export const fetchInstructorCourses = async (): Promise<InstructorCourse[]> => {
  const res = await apiClient.get<{ success: boolean; data: InstructorCourseListResponseData }>(
    '/instructor/courses',
  )
  const data = res.data.data
  if (Array.isArray(data)) return data
  if (Array.isArray(data.items)) return data.items
  if (Array.isArray(data.courses)) return data.courses
  return []
}

export const createInstructorCourse = async (
  payload: CreateInstructorCoursePayload,
): Promise<InstructorCourse> => {
  const formData = new FormData()
  formData.append('name', payload.name.trim())
  formData.append('syllabusFile', payload.syllabusFile, payload.syllabusFile.name)

  if (payload.syllabusText?.trim()) {
    formData.append('syllabusText', payload.syllabusText.trim())
  }

  payload.learningObjectives?.forEach((objective) => {
    formData.append('learningObjectives', objective)
  })

  const res = await apiClient.post<{ success: boolean; data: InstructorCourse }>(
    '/instructor/courses',
    formData,
  )

  return res.data.data
}

export const updateInstructorCourse = async (
  courseId: number,
  payload: InstructorCourseUpdatePayload,
): Promise<InstructorCourseUpdateResponse> => {
  const res = await apiClient.patch<{ success: boolean; data: InstructorCourseUpdateResponse }>(
    `/instructor/courses/${courseId}`,
    payload,
  )
  return res.data.data
}

export const deleteInstructorCourse = async (courseId: number): Promise<void> => {
  await apiClient.delete<{ success: boolean; data: null }>(`/instructor/courses/${courseId}`)
}

export const fetchRuntimeConfig = async (): Promise<RuntimeConfig> => {
  const res = await apiClient.get<{ success: boolean; data: RuntimeConfig }>('/config/runtime')
  return res.data.data
}
