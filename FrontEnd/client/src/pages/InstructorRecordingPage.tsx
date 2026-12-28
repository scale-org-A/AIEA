import { useEffect, useMemo, useRef, useState } from 'react'
import type { FormEvent, MutableRefObject } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import LearningObjectiveEditor from '@/components/instructor/LearningObjectiveEditor'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import {
  RECORDING_FILE_MAX_SIZE,
  buildFileSizeLimitMessage,
  extractHttpErrorMessage,
  isFileSizeExceeded,
} from '@/services/httpError'
import { fetchInstructorCourses } from '@/services/instructorService'
import {
  createInstructorPost,
  fetchInstructorPostStatus,
  type CreateInstructorPostResponse,
  type InstructorPostStatus,
  type InstructorPostStatusResponse,
} from '@/services/instructorPostService'
import type { InstructorCourse } from '@/types/instructor'

type RecordingPhase = 'ready' | 'recording' | 'ended'
type ConfirmMode = 'original' | 'trimmed' | null

type TrimWindowMessage =
  | { type: 'instructor-recording-trim-window-ready'; sessionId: string }
  | { type: 'instructor-recording-trim-window-cancelled'; sessionId: string }
  | { type: 'instructor-recording-trim-window-saved'; sessionId: string; file: File }

type TrimWindowInitMessage = { type: 'instructor-recording-trim-window-init'; sessionId: string; file: File }

const TERMINAL: InstructorPostStatus[] = ['COMPLETED', 'FAILED']
const VIDEO_MIME = ['video/webm;codecs=vp9,opus', 'video/webm;codecs=vp8,opus', 'video/webm']
const TRIM_WINDOW_NAME = 'instructor-recording-trim-window'
const TRIM_WINDOW_PATH = '/instructor/recording/trim-window'

const statusLabel: Record<InstructorPostStatus, string> = {
  UPLOADED: '업로드 완료',
  TRANSCRIBING: '음성 변환 중',
  ANALYZING: '분석 중',
  COMPLETED: '완료',
  FAILED: '실패',
}

function InstructorRecordingPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const location = useLocation()
  const canUsePage = (user?.role ?? role) === 'INSTRUCTOR'
  const preferredCourseId = useMemo(() => {
    const params = new URLSearchParams(location.search)
    const rawCourseId = params.get('courseId')?.trim()
    if (!rawCourseId) return ''
    const parsedCourseId = Number(rawCourseId)
    return Number.isInteger(parsedCourseId) && parsedCourseId > 0 ? rawCourseId : ''
  }, [location.search])

  useDocumentTitle('녹화/포스팅 | Audit Client')

  const [recordingPhase, setRecordingPhase] = useState<RecordingPhase>('ready')
  const [recordingError, setRecordingError] = useState<string | null>(null)
  const [trimWindowError, setTrimWindowError] = useState<string | null>(null)
  const [isTrimWindowOpening, setIsTrimWindowOpening] = useState(false)

  const [rawFile, setRawFile] = useState<File | null>(null)
  const [confirmedFile, setConfirmedFile] = useState<File | null>(null)
  const [confirmMode, setConfirmMode] = useState<ConfirmMode>(null)

  const [rawUrl, setRawUrl] = useState<string | null>(null)
  const [confirmedUrl, setConfirmedUrl] = useState<string | null>(null)

  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [courseId, setCourseId] = useState('')
  const [learningObjectives, setLearningObjectives] = useState<string[]>([''])
  const [courses, setCourses] = useState<InstructorCourse[]>([])
  const [isLoadingCourses, setIsLoadingCourses] = useState(false)
  const [coursesError, setCoursesError] = useState<string | null>(null)
  const [supplementaryFiles, setSupplementaryFiles] = useState<Array<File | null>>([])

  const [submitError, setSubmitError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [createdPost, setCreatedPost] = useState<CreateInstructorPostResponse | null>(null)
  const [jobStatus, setJobStatus] = useState<InstructorPostStatusResponse | null>(null)
  const [statusError, setStatusError] = useState<string | null>(null)

  const mediaRecorderRef = useRef<MediaRecorder | null>(null)
  const composedStreamRef = useRef<MediaStream | null>(null)
  const displayStreamRef = useRef<MediaStream | null>(null)
  const micStreamRef = useRef<MediaStream | null>(null)
  const mixAudioContextRef = useRef<AudioContext | null>(null)
  const chunksRef = useRef<Blob[]>([])
  const rawFileRef = useRef<File | null>(null)
  const trimWindowRef = useRef<Window | null>(null)
  const trimWindowReadyRef = useRef(false)
  const trimWindowTimeoutRef = useRef<number | null>(null)
  const trimSessionRef = useRef<string | null>(null)

  const mediaSupported = useMemo(() => {
    if (typeof window === 'undefined') return false
    return Boolean(
      'MediaRecorder' in window &&
        typeof navigator.mediaDevices?.getDisplayMedia === 'function' &&
        typeof navigator.mediaDevices?.getUserMedia === 'function',
    )
  }, [])

  useEffect(() => {
    return () => {
      cleanupCaptureResources(mediaRecorderRef, composedStreamRef, displayStreamRef, micStreamRef, mixAudioContextRef)
      closeTrimWindow({
        trimWindowRef,
        trimWindowReadyRef,
        trimWindowTimeoutRef,
        trimSessionRef,
        setIsTrimWindowOpening,
      })
    }
  }, [])

  useEffect(() => setObjectUrl(rawFile, setRawUrl), [rawFile])
  useEffect(() => setObjectUrl(confirmedFile, setConfirmedUrl), [confirmedFile])
  useEffect(() => {
    rawFileRef.current = rawFile
  }, [rawFile])

  useEffect(() => {
    if (!canUsePage) return
    let cancelled = false

    const loadCourses = async () => {
      setIsLoadingCourses(true)
      try {
        const nextCourses = await fetchInstructorCourses()
        if (cancelled) return
        setCourses(nextCourses)
        setCourseId((prev) => {
          if (prev && nextCourses.some((course) => String(course.courseId) === prev)) return prev
          if (preferredCourseId && nextCourses.some((course) => String(course.courseId) === preferredCourseId)) {
            return preferredCourseId
          }
          if (nextCourses.length > 0) return String(nextCourses[0].courseId)
          return ''
        })
        setCoursesError(null)
      } catch (error: unknown) {
        if (cancelled) return
        setCourses([])
        setCourseId('')
        setCoursesError(extractHttpErrorMessage(error, '과목 목록을 불러오지 못했습니다.'))
      } finally {
        if (!cancelled) {
          setIsLoadingCourses(false)
        }
      }
    }

    void loadCourses()

    return () => {
      cancelled = true
    }
  }, [canUsePage, preferredCourseId])

  const currentStatus = jobStatus?.status ?? createdPost?.status ?? null
  const postId = createdPost?.postId ?? null
  const hasAvailableCourse = courses.length > 0
  const selectedCourse = useMemo(
    () => courses.find((course) => String(course.courseId) === courseId) ?? null,
    [courseId, courses],
  )
  const canStartRecording = !isLoadingCourses && !coursesError && hasAvailableCourse

  useEffect(() => {
    if (!selectedCourse) {
      setLearningObjectives([''])
      return
    }
    setLearningObjectives(
      selectedCourse.learningObjectives.length > 0 ? selectedCourse.learningObjectives : [''],
    )
  }, [selectedCourse?.courseId])

  useEffect(() => {
    if (!postId) return
    let cancelled = false
    let timerId: number | null = null

    const poll = async () => {
      try {
        const next = await fetchInstructorPostStatus(postId)
        if (cancelled) return
        setJobStatus(next)
        setStatusError(null)
        if (TERMINAL.includes(next.status) && timerId !== null) window.clearInterval(timerId)
      } catch (error: unknown) {
        if (cancelled) return
        setStatusError(extractHttpErrorMessage(error, '상태 조회에 실패했습니다.'))
        if (timerId !== null) window.clearInterval(timerId)
      }
    }

    void poll()
    timerId = window.setInterval(() => void poll(), 3000)

    return () => {
      cancelled = true
      if (timerId !== null) window.clearInterval(timerId)
    }
  }, [postId])

  useEffect(() => {
    const handleMessage = (event: MessageEvent<TrimWindowMessage | TrimWindowInitMessage>) => {
      if (event.origin !== window.location.origin) return
      const popup = trimWindowRef.current
      if (!popup || popup.closed) return
      if (!event.data || typeof event.data !== 'object' || !('type' in event.data)) return
      if (!('sessionId' in event.data)) return

      const activeSessionId = trimSessionRef.current
      if (!activeSessionId || event.data.sessionId !== activeSessionId) return

      if (event.data.type === 'instructor-recording-trim-window-ready') {
        trimWindowReadyRef.current = true
        if (trimWindowTimeoutRef.current !== null) {
          window.clearTimeout(trimWindowTimeoutRef.current)
          trimWindowTimeoutRef.current = null
        }
        setIsTrimWindowOpening(false)
        setTrimWindowError(null)
        const raw = rawFileRef.current
        if (!raw || !trimWindowRef.current || trimWindowRef.current.closed) {
          setTrimWindowError('원본 녹화본을 찾지 못했습니다. 다시 시도해 주세요.')
          closeTrimWindowTracking({
            trimWindowRef,
            trimWindowReadyRef,
            trimWindowTimeoutRef,
            trimSessionRef,
            setIsTrimWindowOpening,
          })
          return
        }
        try {
          trimWindowRef.current.postMessage(
            { type: 'instructor-recording-trim-window-init', sessionId: activeSessionId, file: raw },
            window.location.origin,
          )
        } catch {
          setTrimWindowError('잘라내기 팝업으로 원본 파일을 전달하지 못했습니다. 다시 시도해 주세요.')
        }
        return
      }

      if (event.data.type === 'instructor-recording-trim-window-cancelled') {
        setIsTrimWindowOpening(false)
        setTrimWindowError(null)
        closeTrimWindowTracking({
          trimWindowRef,
          trimWindowReadyRef,
          trimWindowTimeoutRef,
          trimSessionRef,
          setIsTrimWindowOpening,
        })
        return
      }

      if (event.data.type === 'instructor-recording-trim-window-saved') {
        const nextFile = event.data.file
        if (!isPostedFile(nextFile)) {
          setTrimWindowError('잘라낸 파일을 읽을 수 없습니다. 다시 시도해 주세요.')
          closeTrimWindowTracking({
            trimWindowRef,
            trimWindowReadyRef,
            trimWindowTimeoutRef,
            trimSessionRef,
            setIsTrimWindowOpening,
          })
          return
        }
        if (isFileSizeExceeded(nextFile, RECORDING_FILE_MAX_SIZE)) {
          setTrimWindowError(buildFileSizeLimitMessage('녹화본', RECORDING_FILE_MAX_SIZE))
          closeTrimWindowTracking({
            trimWindowRef,
            trimWindowReadyRef,
            trimWindowTimeoutRef,
            trimSessionRef,
            setIsTrimWindowOpening,
          })
          return
        }
        setConfirmedFile(nextFile)
        setConfirmMode('trimmed')
        setTrimWindowError(null)
        closeTrimWindowTracking({
          trimWindowRef,
          trimWindowReadyRef,
          trimWindowTimeoutRef,
          trimSessionRef,
          setIsTrimWindowOpening,
        })
      }
    }

    window.addEventListener('message', handleMessage)
    return () => window.removeEventListener('message', handleMessage)
  }, [])

  const handleStartRecording = async () => {
    setRecordingError(null)
    setTrimWindowError(null)
    if (isLoadingCourses) {
      setRecordingError('과목 목록을 불러온 뒤 녹화를 시작해 주세요.')
      return
    }
    if (coursesError) {
      setRecordingError('과목 목록 조회 오류를 해결한 뒤 다시 시도해 주세요.')
      return
    }
    if (!hasAvailableCourse) {
      setRecordingError('먼저 대시보드에서 과목을 개설해 주세요.')
      return
    }
    if (!mediaSupported) {
      setRecordingError('현재 브라우저에서 화면+오디오 녹화를 지원하지 않습니다.')
      return
    }
    closeTrimWindow({
      trimWindowRef,
      trimWindowReadyRef,
      trimWindowTimeoutRef,
      trimSessionRef,
      setIsTrimWindowOpening,
    })
    cleanupCaptureResources(mediaRecorderRef, composedStreamRef, displayStreamRef, micStreamRef, mixAudioContextRef)

    try {
      const display = await navigator.mediaDevices.getDisplayMedia({ video: true, audio: true })
      let mic: MediaStream | null = null
      try {
        mic = await navigator.mediaDevices.getUserMedia({ audio: true })
      } catch {
        mic = null
      }
      displayStreamRef.current = display
      micStreamRef.current = mic

      const composed = composeRecordingStream(display, mic, mixAudioContextRef)
      if (!composed.getVideoTracks().length) throw new Error('화면 비디오 트랙을 찾을 수 없습니다.')

      composedStreamRef.current = composed
      chunksRef.current = []
      setRawFile(null)
      setConfirmedFile(null)
      setConfirmMode(null)
      setRecordingPhase('recording')
      setCreatedPost(null)
      setJobStatus(null)
      setStatusError(null)

      const mime = pickVideoMimeType()
      const recorder = mime ? new MediaRecorder(composed, { mimeType: mime }) : new MediaRecorder(composed)

      recorder.ondataavailable = (event: BlobEvent) => {
        if (event.data.size > 0) chunksRef.current.push(event.data)
      }
      recorder.onstop = () => {
        const blob = new Blob(chunksRef.current, { type: recorder.mimeType || 'video/webm' })
        const file = new File([blob], `recording-${Date.now()}.webm`, { type: blob.type })
        rawFileRef.current = file
        setRawFile(file)
        setRecordingPhase('ended')
        cleanupCaptureResources(mediaRecorderRef, composedStreamRef, displayStreamRef, micStreamRef, mixAudioContextRef)
      }
      display.getVideoTracks()[0]?.addEventListener('ended', () => {
        if (recorder.state === 'recording') recorder.stop()
      })

      recorder.start(500)
      mediaRecorderRef.current = recorder
      setCreatedPost(null)
      setJobStatus(null)
      setStatusError(null)
    } catch (error: unknown) {
      cleanupCaptureResources(mediaRecorderRef, composedStreamRef, displayStreamRef, micStreamRef, mixAudioContextRef)
      setRecordingError(error instanceof Error ? error.message : '화면 녹화를 시작할 수 없습니다.')
      setRecordingPhase('ready')
    }
  }

  const handleStopRecording = () => {
    const recorder = mediaRecorderRef.current
    if (recorder?.state === 'recording') recorder.stop()
  }

  const handleResetRecording = () => {
    closeTrimWindow({
      trimWindowRef,
      trimWindowReadyRef,
      trimWindowTimeoutRef,
      trimSessionRef,
      setIsTrimWindowOpening,
    })
    cleanupCaptureResources(mediaRecorderRef, composedStreamRef, displayStreamRef, micStreamRef, mixAudioContextRef)
    setRecordingPhase('ready')
    setRecordingError(null)
    setTrimWindowError(null)
    setRawFile(null)
    rawFileRef.current = null
    setConfirmedFile(null)
    setConfirmMode(null)
  }

  const handleOpenTrimWindow = () => {
    if (!rawFile) return
    rawFileRef.current = rawFile
    setTrimWindowError(null)
    const sessionId =
      typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
        ? crypto.randomUUID()
        : `${Date.now()}-${Math.random().toString(36).slice(2)}`
    trimSessionRef.current = sessionId
    const width = 1200
    const height = 900
    const left = Math.max(0, Math.floor((window.screen.width - width) / 2))
    const top = Math.max(0, Math.floor((window.screen.height - height) / 2))
    const popup = window.open(
      `${TRIM_WINDOW_PATH}?session=${encodeURIComponent(sessionId)}`,
      TRIM_WINDOW_NAME,
      `width=${width},height=${height},left=${left},top=${top},resizable=yes,scrollbars=yes`,
    )
    if (!popup) {
      trimSessionRef.current = null
      setTrimWindowError('팝업이 차단되어 잘라내기 창을 열 수 없습니다. 브라우저의 팝업 허용을 확인해 주세요.')
      return
    }
    trimWindowRef.current = popup
    trimWindowReadyRef.current = false
    setIsTrimWindowOpening(true)
    popup.focus()
    if (trimWindowTimeoutRef.current !== null) {
      window.clearTimeout(trimWindowTimeoutRef.current)
    }
    trimWindowTimeoutRef.current = window.setTimeout(() => {
      if (trimWindowRef.current !== popup || trimWindowReadyRef.current) return
      setTrimWindowError('잘라내기 팝업의 준비 신호를 받지 못했습니다. 다시 시도해 주세요.')
      closeTrimWindowTracking({
        trimWindowRef,
        trimWindowReadyRef,
        trimWindowTimeoutRef,
        trimSessionRef,
        setIsTrimWindowOpening,
      })
      if (!popup.closed) popup.close()
    }, 10000)
  }

  const handleSaveOriginal = () => {
    if (!rawFile) return
    setTrimWindowError(null)
    if (isFileSizeExceeded(rawFile, RECORDING_FILE_MAX_SIZE)) {
      setTrimWindowError(buildFileSizeLimitMessage('녹화본', RECORDING_FILE_MAX_SIZE))
      return
    }
    setConfirmedFile(rawFile)
    setConfirmMode('original')
  }

  const handleAddSupplementaryFileField = () => {
    setSupplementaryFiles((prev) => [...prev, null])
  }

  const handleSupplementaryFileChange = (index: number, file: File | null) => {
    setSupplementaryFiles((prev) => prev.map((prevFile, prevIndex) => (prevIndex === index ? file : prevFile)))
  }

  const handleRemoveSupplementaryFileField = (index: number) => {
    setSupplementaryFiles((prev) => prev.filter((_, prevIndex) => prevIndex !== index))
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSubmitError(null)
    setStatusError(null)

    const parsedCourseId = Number(courseId)
    const normalizedLearningObjectives = sanitizeLearningObjectives(learningObjectives)
    if (!title.trim() || !content.trim()) {
      setSubmitError('제목과 내용은 공백만 입력할 수 없습니다.')
      return
    }
    if (!courseId) {
      setSubmitError('과목을 선택해 주세요.')
      return
    }
    if (
      !Number.isInteger(parsedCourseId) ||
      parsedCourseId <= 0 ||
      !courses.some((course) => course.courseId === parsedCourseId)
    ) {
      setSubmitError('유효한 과목을 선택해 주세요.')
      return
    }
    if (!confirmedFile) {
      setSubmitError('잘라내기 후 수정본 저장 또는 원본 저장을 먼저 진행해 주세요.')
      return
    }
    if (normalizedLearningObjectives.length === 0) {
      setSubmitError('학습목표를 1개 이상 입력해 주세요.')
      return
    }
    if (isFileSizeExceeded(confirmedFile, RECORDING_FILE_MAX_SIZE)) {
      setSubmitError(buildFileSizeLimitMessage('녹화본', RECORDING_FILE_MAX_SIZE))
      return
    }

    try {
      setIsSubmitting(true)
      const selectedSupplementaryFiles = supplementaryFiles.filter((file): file is File => file !== null)
      const created = await createInstructorPost({
        title: title.trim(),
        content: content.trim(),
        courseId: parsedCourseId,
        learningObjectives: normalizedLearningObjectives,
        recordingFile: confirmedFile,
        supplementaryFiles: selectedSupplementaryFiles,
      })
      setCreatedPost(created)
      setJobStatus(null)
      setCourses((prev) =>
        prev.map((course) =>
          course.courseId === parsedCourseId
            ? { ...course, learningObjectives: normalizedLearningObjectives }
            : course,
        ),
      )
    } catch (error: unknown) {
      setSubmitError(extractHttpErrorMessage(error, '포스팅 업로드에 실패했습니다.'))
    } finally {
      setIsSubmitting(false)
    }
  }

  if (!canUsePage) return <Navigate to="/dashboard" replace />

  return (
    <div className="space-y-6">
      <header className="space-y-2">
        <p className="text-sm uppercase tracking-[0.2em] text-slate-400">Instructor</p>
        <h1 className="text-3xl font-semibold text-slate-900">녹화/포스팅 데모</h1>
      </header>

      <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] backdrop-blur sm:p-6">
        <div className="flex gap-2 text-xs">
          <PhaseChip active={recordingPhase === 'ready'} label="녹화 시작 전" />
          <PhaseChip active={recordingPhase === 'recording'} label="녹화중" />
          <PhaseChip active={recordingPhase === 'ended'} label="녹화끝" />
        </div>
        <p className="mt-3 text-xs text-slate-500">녹화본은 1.5GB 이하만 업로드할 수 있습니다.</p>
        <div className="mt-4 flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => void handleStartRecording()}
            disabled={recordingPhase === 'recording' || !canStartRecording}
            className="rounded-full bg-sky-400/70 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:opacity-60"
          >
            녹화 시작
          </button>
          <button
            type="button"
            onClick={handleStopRecording}
            disabled={recordingPhase !== 'recording'}
            className="rounded-full border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:border-slate-400 disabled:opacity-60"
          >
            녹화 끝
          </button>
          <button
            type="button"
            onClick={handleResetRecording}
            disabled={recordingPhase === 'recording'}
            className="rounded-full border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:border-slate-400 disabled:opacity-60"
          >
            초기화
          </button>
        </div>
        {!isLoadingCourses && !coursesError && !hasAvailableCourse && (
          <p className="mt-3 text-sm text-slate-500">과목이 없어 녹화를 시작할 수 없습니다. 대시보드에서 먼저 과목을 개설해 주세요.</p>
        )}
        {recordingError && <p className="mt-3 text-sm text-amber-700">{recordingError}</p>}
      </section>

      <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] backdrop-blur sm:p-6">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Recording Preview</p>
            <h2 className="mt-2 text-xl font-semibold text-slate-900">녹화본 편집</h2>
            <p className="mt-2 text-sm text-slate-500">수정을 누르면 팝업에서 잘라내기를 진행하고, 저장은 원본을 바로 확정합니다.</p>
          </div>
          <span className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-xs font-semibold text-slate-600">
            {rawFile ? '녹화본 준비 완료' : '녹화본 저장 필요'}
          </span>
        </div>

        {!rawFile && (
          <p className="mt-4 rounded-2xl border border-dashed border-slate-200 bg-slate-50 px-4 py-6 text-sm text-slate-500">
            녹화가 끝나면 원본 미리보기가 여기에 표시됩니다.
          </p>
        )}

        {rawFile && rawUrl && <video className="mt-4 w-full rounded-xl border border-slate-200 bg-slate-50" controls src={rawUrl} />}

        {rawFile && (
          <div className="mt-4 flex flex-wrap gap-2">
            <button
              type="button"
              onClick={handleOpenTrimWindow}
              disabled={isTrimWindowOpening}
              className="rounded-lg bg-accent px-4 py-2 text-sm font-semibold text-white disabled:opacity-60"
            >
              {isTrimWindowOpening ? '팝업 여는 중...' : '수정'}
            </button>
            <button
              type="button"
              onClick={handleSaveOriginal}
              className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:border-slate-400 hover:bg-slate-50"
            >
              저장
            </button>
          </div>
        )}

        {trimWindowError && <p className="mt-3 text-sm text-amber-700">{trimWindowError}</p>}

        {confirmedFile && (
          <div className="mt-4 rounded-xl border border-slate-200 bg-slate-50 p-3">
            <p className="text-sm text-emerald-700">저장 완료: {confirmMode === 'trimmed' ? '수정본 저장됨' : '원본 저장됨'}</p>
            {confirmedUrl && <video className="mt-3 w-full rounded-lg border border-slate-200 bg-white" controls src={confirmedUrl} />}
          </div>
        )}
      </section>

      <section className="rounded-[24px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] backdrop-blur sm:p-6">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Posting Form</p>
            <h2 className="mt-2 text-xl font-semibold text-slate-900">강좌 포스팅</h2>
            <p className="mt-2 text-sm text-slate-500">저장한 녹화본을 선택 과목에 연결해 업로드하세요.</p>
          </div>
          <span className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-xs font-semibold text-slate-600">
            {confirmedFile ? '녹화본 준비 완료' : '녹화본 저장 필요'}
          </span>
        </div>

        <form className="mt-5 space-y-4" onSubmit={handleSubmit}>
          <label className="block space-y-2 text-sm font-medium text-slate-700">
            제목
            <input
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="예) 3주차 확률 분포 강의"
              className="w-full rounded-2xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none"
            />
          </label>

          <label className="block space-y-2 text-sm font-medium text-slate-700">
            내용
            <textarea
              value={content}
              onChange={(e) => setContent(e.target.value)}
              placeholder="이번 강의 핵심 내용과 학습 포인트를 입력하세요."
              rows={4}
              className="w-full rounded-2xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-400 focus:outline-none"
            />
          </label>

          <div className="space-y-2">
            <label className="block text-sm font-medium text-slate-700">과목 선택</label>
            <select
              value={courseId}
              onChange={(e) => {
                setCourseId(e.target.value)
                setSubmitError(null)
              }}
              disabled={isLoadingCourses || courses.length === 0}
              className="w-full rounded-2xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-slate-900 focus:border-slate-400 focus:outline-none disabled:cursor-not-allowed disabled:opacity-60"
            >
              <option value="">과목 선택</option>
              {courses.map((course) => (
                <option key={course.courseId} value={course.courseId}>
                  {course.name} ({course.courseCode})
                </option>
              ))}
            </select>
            {isLoadingCourses && <p className="text-xs text-slate-500">과목 목록 불러오는 중...</p>}
            {coursesError && <p className="text-xs text-amber-700">{coursesError}</p>}
            {!isLoadingCourses && !coursesError && courses.length === 0 && (
              <p className="text-xs text-slate-500">대시보드에서 먼저 과목을 개설해 주세요.</p>
            )}

            {selectedCourse && (
              <div className="rounded-2xl border border-slate-200 bg-white px-4 py-3">
                <p className="text-xs uppercase tracking-[0.18em] text-slate-500">선택 과목 정보</p>
                <p className="mt-2 text-sm font-semibold text-slate-900">{selectedCourse.name}</p>
                <div className="mt-2 flex flex-wrap gap-x-3 gap-y-1 text-xs text-slate-500">
                  <span>코드: {selectedCourse.courseCode}</span>
                  <span>학습목표 {selectedCourse.learningObjectives.length}개</span>
                </div>
                <p className="mt-2 text-xs text-slate-500">
                  {selectedCourse.learningObjectives.length > 0
                    ? `핵심 목표: ${summarizeLearningObjectives(selectedCourse.learningObjectives)}`
                    : '등록된 학습목표가 없습니다.'}
                </p>
              </div>
            )}
            <LearningObjectiveEditor
              objectives={learningObjectives}
              onChange={(nextObjectives) => {
                setLearningObjectives(nextObjectives)
                setSubmitError(null)
              }}
              disabled={isSubmitting}
              title="학습목표 입력"
              helperText="이 강의 STT와 직접 비교할 목표를 입력합니다."
            />
          </div>

          <div className="space-y-3 rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <div className="flex items-center justify-between">
              <p className="text-sm font-medium text-slate-700">추가 자료 파일(선택)</p>
              <button
                type="button"
                onClick={handleAddSupplementaryFileField}
                className="rounded-full border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-slate-400"
              >
                + 파일 추가
              </button>
            </div>

            {supplementaryFiles.length === 0 && (
              <p className="text-xs text-slate-500">필요하면 + 버튼으로 파일 입력칸을 추가하세요.</p>
            )}

            {supplementaryFiles.map((file, index) => (
              <div key={index} className="flex flex-wrap items-center gap-2">
                <input
                  type="file"
                  onChange={(e) => handleSupplementaryFileChange(index, e.target.files?.[0] ?? null)}
                  className="min-w-[220px] flex-1 rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-700 file:mr-3 file:rounded-full file:border-0 file:bg-sky-100/55 file:px-3 file:py-1.5 file:text-xs file:font-semibold file:text-sky-500"
                />
                <button
                  type="button"
                  onClick={() => handleRemoveSupplementaryFileField(index)}
                  className="rounded-full border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 transition hover:border-slate-400"
                >
                  삭제
                </button>
                {file && <span className="text-xs text-slate-500">{file.name}</span>}
              </div>
            ))}
          </div>

          <button
            type="submit"
            disabled={isSubmitting || !confirmedFile || recordingPhase === 'recording' || isLoadingCourses || !courseId}
            className="inline-flex items-center justify-center rounded-full bg-sky-400/70 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {isSubmitting ? '전송 중...' : '포스팅'}
          </button>

          <p className="text-xs text-slate-500">녹화본 업로드 제한: 1.5GB 이하</p>

          {submitError && <p className="rounded-xl bg-amber-100 px-3 py-2 text-sm text-amber-700">{submitError}</p>}
        </form>
      </section>

      <section className="rounded-[22px] border border-slate-200/60 bg-white/95 p-5 shadow-[0_12px_30px_-22px_rgba(15,23,42,0.16)] backdrop-blur">
        <h2 className="text-lg font-semibold text-slate-900">업로드/분석 상태</h2>
        {createdPost ? (
          <div className="mt-3 space-y-2 rounded-xl bg-slate-50/80 p-4 text-sm text-slate-700 ring-1 ring-slate-200/60">
            <p>postId: {createdPost.postId}</p>
            <p>analysisJobId: {createdPost.analysisJobId}</p>
            {currentStatus && (
              <p>
                상태:{' '}
                <span className={['rounded-full border px-2.5 py-0.5 text-xs font-semibold', statusTone(currentStatus)].join(' ')}>
                  {statusLabel[currentStatus]}
                </span>
              </p>
            )}
            {typeof jobStatus?.alignmentScore === 'number' && <p>alignmentScore: {jobStatus.alignmentScore}</p>}
            {typeof jobStatus?.gapRate === 'number' && <p>gapRate: {jobStatus.gapRate}</p>}
            {jobStatus?.completedAt && <p>completedAt: {jobStatus.completedAt}</p>}
            {statusError && <p className="text-amber-700">{statusError}</p>}
          </div>
        ) : (
          <p className="mt-3 text-sm text-slate-500">포스팅 후 상태가 표시됩니다.</p>
        )}
      </section>
    </div>
  )
}

function PhaseChip({ active, label }: { active: boolean; label: string }) {
  return (
    <span
      className={[
        'rounded-full border px-3 py-1 text-xs font-semibold',
        active ? 'border-sky-200 bg-sky-100/70 text-sky-700' : 'border-slate-200 bg-slate-100 text-slate-600',
      ].join(' ')}
    >
      {label}
    </span>
  )
}

function summarizeLearningObjectives(objectives: string[]) {
  const normalized = objectives.map((item) => item.trim()).filter(Boolean)
  if (normalized.length === 0) return '없음'
  if (normalized.length === 1) return normalized[0]
  if (normalized.length === 2) return normalized.join(' · ')
  return `${normalized.slice(0, 2).join(' · ')} 외 ${normalized.length - 2}개`
}

function sanitizeLearningObjectives(objectives: string[]) {
  return objectives.map((item) => item.trim()).filter(Boolean)
}

const statusTone = (status: InstructorPostStatus) => {
  if (status === 'COMPLETED') return 'border-emerald-200 bg-emerald-50 text-emerald-700'
  if (status === 'FAILED') return 'border-rose-200 bg-rose-50 text-rose-700'
  return 'border-sky-200 bg-sky-50 text-sky-700'
}

const setObjectUrl = (file: File | null, setUrl: (url: string | null) => void) => {
  if (!file) {
    setUrl(null)
    return
  }
  const url = URL.createObjectURL(file)
  setUrl(url)
  return () => URL.revokeObjectURL(url)
}

const isPostedFile = (value: unknown): value is File => {
  return value instanceof File
}

const pickVideoMimeType = () => VIDEO_MIME.find((mime) => MediaRecorder.isTypeSupported(mime)) ?? ''

const composeRecordingStream = (
  displayStream: MediaStream,
  micStream: MediaStream | null,
  mixAudioContextRef: MutableRefObject<AudioContext | null>,
) => {
  const composed = new MediaStream()
  displayStream.getVideoTracks().forEach((track) => composed.addTrack(track))
  const displayAudio = displayStream.getAudioTracks()
  const micAudio = micStream?.getAudioTracks() ?? []

  if (displayAudio.length > 0 && micAudio.length > 0) {
    const ctx = new AudioContext()
    mixAudioContextRef.current = ctx
    const destination = ctx.createMediaStreamDestination()
    ctx.createMediaStreamSource(new MediaStream(displayAudio)).connect(destination)
    ctx.createMediaStreamSource(new MediaStream(micAudio)).connect(destination)
    const mixed = destination.stream.getAudioTracks()[0]
    if (mixed) composed.addTrack(mixed)
    return composed
  }

  const single = displayAudio[0] ?? micAudio[0]
  if (single) composed.addTrack(single)
  return composed
}

const cleanupCaptureResources = (
  mediaRecorderRef: MutableRefObject<MediaRecorder | null>,
  composedStreamRef: MutableRefObject<MediaStream | null>,
  displayStreamRef: MutableRefObject<MediaStream | null>,
  micStreamRef: MutableRefObject<MediaStream | null>,
  mixAudioContextRef: MutableRefObject<AudioContext | null>,
) => {
  if (mediaRecorderRef.current?.state === 'recording') mediaRecorderRef.current.stop()
  mediaRecorderRef.current = null
  composedStreamRef.current?.getTracks().forEach((track) => track.stop())
  composedStreamRef.current = null
  displayStreamRef.current?.getTracks().forEach((track) => track.stop())
  displayStreamRef.current = null
  micStreamRef.current?.getTracks().forEach((track) => track.stop())
  micStreamRef.current = null
  if (mixAudioContextRef.current) {
    void mixAudioContextRef.current.close()
    mixAudioContextRef.current = null
  }
}

const closeTrimWindow = ({
  trimWindowRef,
  trimWindowReadyRef,
  trimWindowTimeoutRef,
  trimSessionRef,
  setIsTrimWindowOpening,
}: {
  trimWindowRef: MutableRefObject<Window | null>
  trimWindowReadyRef: MutableRefObject<boolean>
  trimWindowTimeoutRef: MutableRefObject<number | null>
  trimSessionRef: MutableRefObject<string | null>
  setIsTrimWindowOpening: (value: boolean) => void
}) => {
  const popup = trimWindowRef.current
  if (trimWindowTimeoutRef.current !== null) {
    window.clearTimeout(trimWindowTimeoutRef.current)
    trimWindowTimeoutRef.current = null
  }
  trimWindowRef.current = null
  trimWindowReadyRef.current = false
  trimSessionRef.current = null
  setIsTrimWindowOpening(false)
  if (popup && !popup.closed) popup.close()
}

const closeTrimWindowTracking = ({
  trimWindowRef,
  trimWindowReadyRef,
  trimWindowTimeoutRef,
  trimSessionRef,
  setIsTrimWindowOpening,
}: {
  trimWindowRef: MutableRefObject<Window | null>
  trimWindowReadyRef: MutableRefObject<boolean>
  trimWindowTimeoutRef: MutableRefObject<number | null>
  trimSessionRef: MutableRefObject<string | null>
  setIsTrimWindowOpening: (value: boolean) => void
}) => {
  if (trimWindowTimeoutRef.current !== null) {
    window.clearTimeout(trimWindowTimeoutRef.current)
    trimWindowTimeoutRef.current = null
  }
  trimWindowRef.current = null
  trimWindowReadyRef.current = false
  trimSessionRef.current = null
  setIsTrimWindowOpening(false)
}

export default InstructorRecordingPage
