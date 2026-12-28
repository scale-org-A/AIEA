export type StudentCourse = {
  courseId: number
  title: string
  instructorName: string
  thumbnailUrl: string
  progress: number
}

export type StudentCoursePagination = {
  page: number
  size: number
  total: number
  totalPages: number
}

export type StudentCourseListResponse = {
  courses: StudentCourse[]
  pagination: StudentCoursePagination
}

export type StudentPostSummary = {
  postId: number
  title: string
  content: string
  status: string
  videoUrl: string
  createdAt: string
}

export type StudentCoursePostsResponse = {
  courseId: number
  courseTitle: string
  posts: StudentPostSummary[]
}

export type StudentQnaItem = {
  qnaId: number
  courseId: number | null
  lectureId: number | null
  targetType: 'AI' | 'INSTRUCTOR'
  visibility: 'PUBLIC' | 'PRIVATE'
  resolved: boolean
  title: string
  content: string
  attachmentName: string | null
  attachmentUrl: string | null
  answerContent: string | null
  answeredByName: string | null
  answeredAt: string | null
  createdAt: string
  updatedAt: string
}

export type StudentQnaListResponse = {
  items: StudentQnaItem[]
}

export type StudentQnaMutationPayload = {
  title: string
  content: string
  courseId: number
  lectureId?: number | null
  targetType?: 'AI' | 'INSTRUCTOR'
  visibility?: 'PUBLIC' | 'PRIVATE'
  attachmentFile?: File | null
  removeAttachment?: boolean
}

export type StudentEnrollmentItem = {
  enrollmentId: number
  courseId: number
  courseCode: string
  courseName: string
  instructorName: string
  status: 'PENDING' | 'APPROVED' | 'REJECTED'
  decisionReason: string | null
  requestedAt: string
  decidedAt: string | null
}

export type StudentEnrollmentListResponse = {
  items: StudentEnrollmentItem[]
}
