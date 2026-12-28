export type JobStatus = 'QUEUED' | 'PROCESSING' | 'STT_COMPLETE' | 'ANALYZING' | 'COMPLETED' | 'FAILED'

export type InstructorJob = {
  postId: number
  jobId: string
  title?: string
  status: JobStatus
  progress?: number
  createdAt?: string
  completedAt?: string
  compliance?: string
  overallScore?: number
}

export type Guideline = {
  id: string
  category: string
  title: string
  requiredTopics?: string[]
  checkpointCount?: number
  isDefault?: boolean
}

export type InstructorCourse = {
  courseId: number
  courseCode: string
  name: string
  learningObjectives: string[]
  createdAt: string
}

export type InstructorCourseUpdatePayload = {
  name: string
  syllabusText?: string
  learningObjectives?: string[]
}

export type InstructorCourseUpdateResponse = {
  courseId: number
  name: string
  syllabusText: string | null
  learningObjectives: string[]
  updatedAt: string
}

export type InstructorPostDetail = {
  postId: number
  title: string
  content: string
  courseId: number
  learningObjectives: string[]
  status: JobStatus
  createdAt?: string
  updatedAt?: string
}

export type InstructorSttInspectionResult = {
  gapRate: number | null
  lecturePrompt: string
  compliance?: 'PASS' | 'PARTIAL' | 'FAIL' | null
  overallScore?: number | null
  overallAlignment?: number | null
  analysisState?: 'READY' | 'NO_OBJECTIVES' | 'NO_STT' | 'TEXT_TOO_SHORT' | null
  analysisMessage?: string | null
  checklist?: InstructorSttInspectionChecklistItem[]
  missingTopics?: string[]
  recommendations?: string[]
  summary?: string | null
  debug?: InstructorSttInspectionDebugInfo | null
}

export type InstructorSttInspectionChecklistItem = {
  topic: string
  found: boolean
  evidence: string | null
  score: number
  keywordScore: number
  similarityScore: number
  matchedKeywords: string[]
}

export type InstructorSttInspectionDebugInfo = {
  guidelineContentSnapshot?: string | null
  guidelineContentLength?: number | null
  rawAuditResultSnapshot?: string | null
  rawAuditResultLength?: number | null
}

export type InstructorDeviationSummary = {
  lectureCount: number
  avgAlignmentScore: number
  avgGapRate: number
}

export type InstructorDeviationSeriesItem = {
  postId: number
  lectureTitle: string
  recordedAt: string
  alignmentScore: number
  gapRate: number
}

export type InstructorDeviationResponse = {
  summary: InstructorDeviationSummary
  series: InstructorDeviationSeriesItem[]
}

export type InstructorQnaItem = {
  qnaId: number
  courseId: number | null
  lectureId: number | null
  targetType: 'AI' | 'INSTRUCTOR'
  visibility: 'PUBLIC' | 'PRIVATE'
  resolved: boolean
  studentId: number
  studentName: string
  title: string
  content: string
  hasAttachment: boolean
  attachmentFileName: string | null
  answerContent: string | null
  answeredByName: string | null
  answeredAt: string | null
  createdAt: string
  updatedAt: string
}

export type InstructorQnaListResponse = {
  items: InstructorQnaItem[]
  pagination: {
    page: number
    size: number
    totalElements: number
    totalPages: number
  }
}

export type InstructorEnrollmentItem = {
  enrollmentId: number
  studentId: number
  studentName: string
  studentSchool: string | null
  studentClassInfo: string | null
  status: 'PENDING' | 'APPROVED' | 'REJECTED'
  requestedAt: string
}

export type InstructorEnrollmentListResponse = {
  items: InstructorEnrollmentItem[]
}
