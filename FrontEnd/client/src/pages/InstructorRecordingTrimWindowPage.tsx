import { useEffect, useRef, useState } from 'react'
import type { ChangeEvent, SyntheticEvent } from 'react'
import { Navigate } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import {
  RECORDING_FILE_MAX_SIZE,
  buildFileSizeLimitMessage,
  isFileSizeExceeded,
} from '@/services/httpError'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'

type TrimWindowMessage =
  | { type: 'instructor-recording-trim-window-ready'; sessionId: string }
  | { type: 'instructor-recording-trim-window-cancelled'; sessionId: string }
  | { type: 'instructor-recording-trim-window-saved'; sessionId: string; file: File }
  | { type: 'instructor-recording-trim-window-init'; sessionId: string; file: File }

const MIN_CLIP_SEC = 1
const VIDEO_MIME = ['video/webm;codecs=vp9,opus', 'video/webm;codecs=vp8,opus', 'video/webm']

function InstructorRecordingTrimWindowPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const canUsePage = (user?.role ?? role) === 'INSTRUCTOR'

  useDocumentTitle('녹화본 잘라내기 | Audit Client')

  const [sourceFile, setSourceFile] = useState<File | null>(null)
  const [rawUrl, setRawUrl] = useState<string | null>(null)
  const [trimmedFile, setTrimmedFile] = useState<File | null>(null)
  const [trimmedUrl, setTrimmedUrl] = useState<string | null>(null)
  const [durationSec, setDurationSec] = useState(0)
  const [playheadSec, setPlayheadSec] = useState(0)
  const [trimStartSec, setTrimStartSec] = useState(0)
  const [trimEndSec, setTrimEndSec] = useState(0)
  const [trimError, setTrimError] = useState<string | null>(null)
  const [isTrimming, setIsTrimming] = useState(false)
  const [windowError, setWindowError] = useState<string | null>(null)
  const [sessionId] = useState(() => {
    if (typeof window === 'undefined') return ''
    return new URLSearchParams(window.location.search).get('session')?.trim() ?? ''
  })

  const rawVideoRef = useRef<HTMLVideoElement | null>(null)
  const openerRef = useRef<Window | null>(null)
  const hasSavedRef = useRef(false)
  const hasSentCloseRef = useRef(false)

  useEffect(() => setObjectUrl(sourceFile, setRawUrl), [sourceFile])
  useEffect(() => setObjectUrl(trimmedFile, setTrimmedUrl), [trimmedFile])

  useEffect(() => {
    openerRef.current = window.opener
    if (!sessionId) {
      setWindowError('잘라내기 세션 정보가 없어 진행할 수 없습니다. 메인 화면에서 다시 열어 주세요.')
      return
    }
    if (!window.opener || window.opener.closed) {
      setWindowError('이 창은 메인 녹화 화면에서 열어야 합니다.')
      return
    }

    const targetOrigin = window.location.origin
    try {
      window.opener.postMessage({ type: 'instructor-recording-trim-window-ready', sessionId }, targetOrigin)
    } catch {
      setWindowError('메인 창과 연결하지 못했습니다. 다시 열어 주세요.')
    }

    const handleMessage = (event: MessageEvent<TrimWindowMessage>) => {
      if (event.origin !== targetOrigin) return
      if (!event.data || typeof event.data !== 'object' || !('type' in event.data)) return
      if (!('sessionId' in event.data) || event.data.sessionId !== sessionId) return

      if (event.data.type !== 'instructor-recording-trim-window-init') return
      if (!isPostedFile(event.data.file)) {
        setWindowError('원본 녹화본을 읽을 수 없습니다.')
        return
      }

      setSourceFile(event.data.file)
      setTrimmedFile(null)
      setTrimError(null)
      setWindowError(null)
      setDurationSec(0)
      setPlayheadSec(0)
      setTrimStartSec(0)
      setTrimEndSec(0)
      hasSavedRef.current = false
      hasSentCloseRef.current = false
    }

    const handleBeforeUnload = () => {
      if (!openerRef.current || openerRef.current.closed) return
      if (hasSavedRef.current || hasSentCloseRef.current) return
      openerRef.current.postMessage({ type: 'instructor-recording-trim-window-cancelled', sessionId }, targetOrigin)
      hasSentCloseRef.current = true
    }

    window.addEventListener('message', handleMessage)
    window.addEventListener('beforeunload', handleBeforeUnload)

    return () => {
      window.removeEventListener('message', handleMessage)
      window.removeEventListener('beforeunload', handleBeforeUnload)
    }
  }, [sessionId])

  const startRatio = durationSec > 0 ? (trimStartSec / durationSec) * 100 : 0
  const endRatio = durationSec > 0 ? (trimEndSec / durationSec) * 100 : 0
  const headRatio = durationSec > 0 ? (playheadSec / durationSec) * 100 : 0

  const handleRawMeta = (event: SyntheticEvent<HTMLVideoElement>) => {
    const nextDuration = Number(event.currentTarget.duration)
    if (!Number.isFinite(nextDuration) || nextDuration <= 0) return
    setDurationSec(nextDuration)
    setTrimStartSec(0)
    setTrimEndSec(nextDuration)
    setPlayheadSec(0)
  }

  const handleRawTime = () => {
    const video = rawVideoRef.current
    if (!video) return
    setPlayheadSec(video.currentTime)
  }

  const onStartSlider = (event: ChangeEvent<HTMLInputElement>) => {
    const next = clamp(Number(event.target.value), 0, Math.max(trimEndSec - MIN_CLIP_SEC, 0))
    setTrimStartSec(next)
    setTrimmedFile(null)
    setTrimError(null)
  }

  const onEndSlider = (event: ChangeEvent<HTMLInputElement>) => {
    const next = clamp(Number(event.target.value), Math.min(trimStartSec + MIN_CLIP_SEC, durationSec), durationSec)
    setTrimEndSec(next)
    setTrimmedFile(null)
    setTrimError(null)
  }

  const handleSetStartFromPlayhead = () => {
    setTrimStartSec(clamp(playheadSec, 0, Math.max(trimEndSec - MIN_CLIP_SEC, 0)))
    setTrimmedFile(null)
    setTrimError(null)
  }

  const handleSetEndFromPlayhead = () => {
    setTrimEndSec(clamp(playheadSec, Math.min(trimStartSec + MIN_CLIP_SEC, durationSec), durationSec))
    setTrimmedFile(null)
    setTrimError(null)
  }

  const handleTrimPreview = async () => {
    if (!sourceFile) return
    const start = clamp(trimStartSec, 0, durationSec)
    const end = clamp(trimEndSec, 0, durationSec)
    if (end - start < MIN_CLIP_SEC) {
      setTrimError(`최소 ${MIN_CLIP_SEC}초 이상 구간을 선택해 주세요.`)
      return
    }
    setTrimError(null)
    setIsTrimming(true)
    try {
      const clipped = await createTrimmedVideoFile(sourceFile, start, end)
      setTrimmedFile(clipped)
    } catch {
      setTrimError('잘라내기에 실패했습니다. 구간을 다시 조정해 주세요.')
    } finally {
      setIsTrimming(false)
    }
  }

  const handleSaveTrimmed = () => {
    if (!trimmedFile) {
      setTrimError('먼저 잘라내기 미리보기를 생성해 주세요.')
      return
    }
    if (isFileSizeExceeded(trimmedFile, RECORDING_FILE_MAX_SIZE)) {
      setTrimError(buildFileSizeLimitMessage('녹화본', RECORDING_FILE_MAX_SIZE))
      return
    }
    if (!openerRef.current || openerRef.current.closed) {
      setWindowError('메인 녹화 화면을 찾지 못했습니다. 잘라낸 파일을 전달할 수 없습니다.')
      return
    }

    hasSavedRef.current = true
    hasSentCloseRef.current = true
    openerRef.current.postMessage(
      { type: 'instructor-recording-trim-window-saved', sessionId, file: trimmedFile },
      window.location.origin,
    )
    window.close()
  }

  const handleCancel = () => {
    if (openerRef.current && !openerRef.current.closed && !hasSentCloseRef.current && !hasSavedRef.current) {
      openerRef.current.postMessage(
        { type: 'instructor-recording-trim-window-cancelled', sessionId },
        window.location.origin,
      )
    }
    hasSentCloseRef.current = true
    window.close()
  }

  if (!canUsePage) return <Navigate to="/dashboard" replace />

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-50 via-white to-sky-50 px-4 py-6 text-slate-700 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <div className="mx-auto max-w-4xl space-y-5 rounded-[28px] border border-slate-200/80 bg-white p-5 shadow-[0_20px_50px_-28px_rgba(15,23,42,0.18)] sm:p-6">
        <header className="space-y-2">
          <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Popup Trim</p>
          <h1 className="text-2xl font-semibold text-slate-900">녹화본 잘라내기</h1>
          <p className="text-sm text-slate-500">구간을 조정한 뒤 저장을 누르면 메인 창에 수정본이 반영됩니다.</p>
        </header>

        {windowError && <p className="rounded-2xl bg-amber-100 px-4 py-3 text-sm text-amber-700">{windowError}</p>}

        {!sourceFile && !windowError && (
          <div className="rounded-2xl border border-dashed border-slate-200 bg-slate-50 px-4 py-6 text-sm text-slate-500">
            메인 창에서 녹화본을 받아오는 중입니다.
          </div>
        )}

        {sourceFile && rawUrl && (
          <section className="space-y-4 rounded-[24px] border border-slate-200 bg-slate-50 p-4">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <h2 className="text-lg font-semibold text-slate-900">원본 미리보기</h2>
                <p className="mt-1 text-sm text-slate-500">시작점과 끝점을 정한 뒤 잘라내기를 실행하세요.</p>
              </div>
              <span className="rounded-full border border-slate-200 bg-white px-3 py-1 text-xs font-semibold text-slate-600">
                {isFileSizeExceeded(sourceFile, RECORDING_FILE_MAX_SIZE) ? '업로드 제한 초과' : '저장 가능'}
              </span>
            </div>

            <video
              ref={rawVideoRef}
              className="w-full rounded-2xl border border-slate-200 bg-white"
              controls
              src={rawUrl}
              onLoadedMetadata={handleRawMeta}
              onTimeUpdate={handleRawTime}
            />

            {isFileSizeExceeded(sourceFile, RECORDING_FILE_MAX_SIZE) && (
              <p className="text-sm text-amber-700">현재 원본이 1.5GB를 초과합니다. 구간을 줄여도 제한을 넘으면 저장할 수 없습니다.</p>
            )}

            {durationSec > 0 && (
              <div className="space-y-3 rounded-2xl border border-slate-200 bg-white p-4">
                <div className="flex items-center justify-between text-xs text-slate-600">
                  <span>In {formatTime(trimStartSec)}</span>
                  <span>Playhead {formatTime(playheadSec)}</span>
                  <span>Out {formatTime(trimEndSec)}</span>
                </div>
                <div className="relative h-3 rounded bg-slate-200">
                  <div className="absolute top-0 h-3 rounded bg-accent/70" style={{ left: `${startRatio}%`, width: `${Math.max(endRatio - startRatio, 0)}%` }} />
                  <div className="absolute -top-1 h-5 w-0.5 bg-slate-700" style={{ left: `${headRatio}%` }} />
                </div>
                <input type="range" min={0} max={durationSec} step={0.1} value={trimStartSec} onChange={onStartSlider} className="w-full accent-accent" />
                <input type="range" min={0} max={durationSec} step={0.1} value={trimEndSec} onChange={onEndSlider} className="w-full accent-accent" />
                <div className="flex flex-wrap gap-2">
                  <button type="button" onClick={handleSetStartFromPlayhead} className="rounded-lg border border-slate-300 px-3 py-2 text-xs text-slate-700 transition hover:border-slate-400 hover:bg-white">
                    현재 위치를 시작점으로
                  </button>
                  <button type="button" onClick={handleSetEndFromPlayhead} className="rounded-lg border border-slate-300 px-3 py-2 text-xs text-slate-700 transition hover:border-slate-400 hover:bg-white">
                    현재 위치를 끝점으로
                  </button>
                </div>
              </div>
            )}

            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => void handleTrimPreview()}
                disabled={isTrimming || durationSec <= 0}
                className="rounded-lg bg-accent px-4 py-2 text-sm font-semibold text-white disabled:opacity-60"
              >
                {isTrimming ? '잘라내는 중...' : '잘라내기'}
              </button>
              <button
                type="button"
                onClick={handleSaveTrimmed}
                disabled={!trimmedFile}
                className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white disabled:opacity-60"
              >
                저장
              </button>
              <button
                type="button"
                onClick={handleCancel}
                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:border-slate-400 hover:bg-white"
              >
                취소
              </button>
            </div>

            {trimError && <p className="text-sm text-amber-700">{trimError}</p>}

            {trimmedUrl && (
              <div className="rounded-2xl border border-slate-200 bg-white p-3">
                <p className="text-sm font-semibold text-slate-900">잘라낸 화면 미리보기</p>
                <video className="mt-3 w-full rounded-lg border border-slate-200 bg-slate-50" controls src={trimmedUrl} />
              </div>
            )}
          </section>
        )}
      </div>
    </div>
  )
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

const formatTime = (seconds: number) => {
  const s = Math.max(0, seconds)
  const m = Math.floor(s / 60)
  const sec = Math.floor(s % 60)
  const t = Math.floor((s % 1) * 10)
  return `${String(m).padStart(2, '0')}:${String(sec).padStart(2, '0')}.${t}`
}

const clamp = (value: number, min: number, max: number) => Math.min(Math.max(value, min), max)

const pickVideoMimeType = () => VIDEO_MIME.find((mime) => MediaRecorder.isTypeSupported(mime)) ?? ''

const createTrimmedVideoFile = async (sourceFile: File, startSec: number, endSec: number): Promise<File> => {
  const sourceUrl = URL.createObjectURL(sourceFile)
  const video = document.createElement('video')
  video.src = sourceUrl
  video.preload = 'auto'
  video.muted = true
  video.playsInline = true
  video.style.position = 'fixed'
  video.style.left = '-9999px'
  video.style.width = '1px'
  video.style.height = '1px'
  document.body.appendChild(video)
  await waitForLoadedMetadata(video)

  const captureStreamFn =
    (video as HTMLVideoElement & { captureStream?: () => MediaStream }).captureStream ??
    (video as HTMLVideoElement & { mozCaptureStream?: () => MediaStream }).mozCaptureStream
  if (!captureStreamFn) {
    URL.revokeObjectURL(sourceUrl)
    throw new Error('브라우저가 미리보기 기반 잘라내기를 지원하지 않습니다.')
  }

  const stream = captureStreamFn.call(video)
  const mime = pickVideoMimeType()
  const recorder = mime ? new MediaRecorder(stream, { mimeType: mime }) : new MediaRecorder(stream)
  const chunks: Blob[] = []

  const finished = new Promise<Blob>((resolve, reject) => {
    recorder.ondataavailable = (event: BlobEvent) => {
      if (event.data.size > 0) chunks.push(event.data)
    }
    recorder.onerror = () => reject(new Error('녹화 잘라내기에 실패했습니다.'))
    recorder.onstop = () => resolve(new Blob(chunks, { type: recorder.mimeType || sourceFile.type || 'video/webm' }))
  })

  try {
    await seekVideo(video, startSec)
    recorder.start(200)
    await video.play()
    await waitUntilTime(video, endSec)
    video.pause()
    if (recorder.state !== 'inactive') recorder.stop()
    const trimmedBlob = await finished
    return new File([trimmedBlob], `recording-trimmed-${Date.now()}.webm`, { type: trimmedBlob.type || sourceFile.type || 'video/webm' })
  } finally {
    stream.getTracks().forEach((track) => track.stop())
    URL.revokeObjectURL(sourceUrl)
    if (video.parentElement) video.parentElement.removeChild(video)
  }
}

const waitForLoadedMetadata = (video: HTMLVideoElement) =>
  new Promise<void>((resolve, reject) => {
    if (video.readyState >= 1) {
      resolve()
      return
    }
    const onLoaded = () => {
      cleanup()
      resolve()
    }
    const onError = () => {
      cleanup()
      reject(new Error('비디오 메타데이터를 읽을 수 없습니다.'))
    }
    const cleanup = () => {
      video.removeEventListener('loadedmetadata', onLoaded)
      video.removeEventListener('error', onError)
    }
    video.addEventListener('loadedmetadata', onLoaded)
    video.addEventListener('error', onError)
  })

const seekVideo = (video: HTMLVideoElement, targetSec: number) =>
  new Promise<void>((resolve, reject) => {
    if (Math.abs(video.currentTime - targetSec) < 0.03) {
      resolve()
      return
    }
    const onSeeked = () => {
      cleanup()
      resolve()
    }
    const onError = () => {
      cleanup()
      reject(new Error('비디오 시킹에 실패했습니다.'))
    }
    const cleanup = () => {
      video.removeEventListener('seeked', onSeeked)
      video.removeEventListener('error', onError)
    }
    video.currentTime = targetSec
    video.addEventListener('seeked', onSeeked)
    video.addEventListener('error', onError)
  })

const waitUntilTime = (video: HTMLVideoElement, targetSec: number) =>
  new Promise<void>((resolve, reject) => {
    if (video.currentTime >= targetSec - 0.03) {
      resolve()
      return
    }
    const onTimeUpdate = () => {
      if (video.currentTime >= targetSec - 0.03) {
        cleanup()
        resolve()
      }
    }
    const onEnded = () => {
      cleanup()
      resolve()
    }
    const onError = () => {
      cleanup()
      reject(new Error('비디오 재생 중 오류가 발생했습니다.'))
    }
    const cleanup = () => {
      video.removeEventListener('timeupdate', onTimeUpdate)
      video.removeEventListener('ended', onEnded)
      video.removeEventListener('error', onError)
    }
    video.addEventListener('timeupdate', onTimeUpdate)
    video.addEventListener('ended', onEnded)
    video.addEventListener('error', onError)
  })

export default InstructorRecordingTrimWindowPage
