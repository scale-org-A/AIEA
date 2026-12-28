import apiClient from './apiClient'

export type InstructorPostStatus =
  | 'UPLOADED'
  | 'TRANSCRIBING'
  | 'ANALYZING'
  | 'COMPLETED'
  | 'FAILED'

export type CreateInstructorPostPayload = {
  title: string
  content: string
  courseId: number
  learningObjectives: string[]
  recordingFile: File
  supplementaryFiles?: File[]
  syllabusText?: string
  syllabusFile?: File | null
}

export type CreateInstructorPostResponse = {
  postId: number
  analysisJobId: string
  status: InstructorPostStatus
  statusUrl: string
}

export type InstructorPostStatusResponse = {
  postId: number
  status: InstructorPostStatus
  alignmentScore?: number
  gapRate?: number
  completedAt?: string
}

export const createInstructorPost = async (
  payload: CreateInstructorPostPayload,
): Promise<CreateInstructorPostResponse> => {
  const formData = new FormData()
  formData.append('title', payload.title)
  formData.append('content', payload.content)
  formData.append('courseId', String(payload.courseId))
  payload.learningObjectives.forEach((objective) => {
    formData.append('learningObjectives', objective)
  })
  formData.append('recordingFile', payload.recordingFile)

  if (payload.syllabusText?.trim()) {
    formData.append('syllabusText', payload.syllabusText.trim())
  }

  if (payload.syllabusFile) {
    formData.append('syllabusFile', payload.syllabusFile)
  }

  payload.supplementaryFiles?.forEach((file) => {
    formData.append('supplementaryFiles', file)
  })

  const res = await apiClient.post<{ success: boolean; data: CreateInstructorPostResponse }>(
    '/instructor/posts',
    formData,
  )

  return res.data.data
}

export const fetchInstructorPostStatus = async (
  postId: number,
): Promise<InstructorPostStatusResponse> => {
  const res = await apiClient.get<{ success: boolean; data: InstructorPostStatusResponse }>(
    `/instructor/posts/${postId}/status`,
  )

  return res.data.data
}
