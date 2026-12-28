import { useEffect, useMemo, useState } from 'react'
import { Link, Navigate, useNavigate, useParams } from 'react-router-dom'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import { fetchStudentCoursePosts, fetchStudentPostVideoBlob } from '@/services/studentService'
import { extractHttpErrorMessage } from '@/services/httpError'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import type { StudentPostSummary } from '@/types/student'

function StudentCourseDetailPage() {
  const { role } = useAppStore()
  const { user } = useAuthStore()
  const navigate = useNavigate()
  const { courseId } = useParams()

  const effectiveRole = user?.role ?? role
  const canUsePage = effectiveRole === 'STUDENT'
  const parsedCourseId = Number(courseId)

  const [courseTitle, setCourseTitle] = useState('강좌')
  const [posts, setPosts] = useState<StudentPostSummary[]>([])
  const [selectedPostId, setSelectedPostId] = useState<number | null>(null)
  const [loading, setLoading] = useState(false)
  const [videoLoading, setVideoLoading] = useState(false)
  const [videoObjectUrl, setVideoObjectUrl] = useState<string | null>(null)
  const [videoBroken, setVideoBroken] = useState(false)

  useDocumentTitle(`강좌 상세 | ${courseTitle}`)

  useEffect(() => {
    if (!Number.isInteger(parsedCourseId) || parsedCourseId <= 0) {
      navigate('/error', {
        replace: true,
        state: { from: '/student/courses', message: '유효하지 않은 강좌 ID입니다.' },
      })
      return
    }

    const load = async () => {
      setLoading(true)
      try {
        const data = await fetchStudentCoursePosts(parsedCourseId)
        setCourseTitle(data.courseTitle)
        setPosts(data.posts)
        setSelectedPostId((prev) => prev ?? data.posts[0]?.postId ?? null)
      } catch (error: unknown) {
        const message = extractHttpErrorMessage(error, '강좌 포스팅 목록 API 호출에 실패했습니다.')
        navigate('/error', {
          replace: true,
          state: { from: '/student/courses', message },
        })
      } finally {
        setLoading(false)
      }
    }

    void load()
  }, [navigate, parsedCourseId])

  const selectedPost = useMemo(
    () => posts.find((post) => post.postId === selectedPostId) ?? null,
    [posts, selectedPostId],
  )
  const hasPosts = posts.length > 0

  useEffect(() => {
    setVideoBroken(false)
    setVideoObjectUrl(null)

    if (!selectedPostId) return
    let cancelled = false
    let currentObjectUrl: string | null = null

    const loadVideo = async () => {
      setVideoLoading(true)
      try {
        const blob = await fetchStudentPostVideoBlob(selectedPostId)
        if (cancelled) return
        currentObjectUrl = URL.createObjectURL(blob)
        setVideoObjectUrl(currentObjectUrl)
      } catch {
        if (!cancelled) {
          setVideoBroken(true)
        }
      } finally {
        if (!cancelled) {
          setVideoLoading(false)
        }
      }
    }

    void loadVideo()

    return () => {
      cancelled = true
      if (currentObjectUrl) {
        URL.revokeObjectURL(currentObjectUrl)
      }
    }
  }, [selectedPostId])

  if (!canUsePage) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="space-y-6 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="space-y-2 rounded-[24px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-5 shadow-[0_18px_44px_-24px_rgba(15,23,42,0.16)] sm:p-6">
        <p className="text-sm uppercase tracking-[0.2em] text-slate-500">Student</p>
        <h1 className="text-3xl font-semibold text-slate-900">{courseTitle}</h1>
        <div>
          <Link
            to="/student/courses"
            className="inline-flex items-center rounded-lg border border-slate-300 px-3 py-1.5 text-sm text-slate-700 transition hover:border-sky-200/80"
          >
            강좌 리스트로 돌아가기
          </Link>
        </div>
      </header>

      <section className="rounded-2xl border border-slate-200 bg-white p-5">
        <h2 className="text-lg font-semibold text-slate-900">강의 목록</h2>
        {loading && <p className="mt-3 text-sm text-slate-500">포스팅 불러오는 중...</p>}
        {!loading && !hasPosts && (
          <article className="mt-4 rounded-xl border border-slate-200 bg-white p-4">
            <p className="text-sm font-semibold text-slate-900">아직 등록된 강의가 없습니다.</p>
            <p className="mt-2 text-sm text-slate-500">
              강사가 강의 영상을 업로드하면 이 페이지에서 바로 시청할 수 있습니다.
            </p>
          </article>
        )}
        {!loading && hasPosts && (
          <div className="mt-4 grid gap-3 sm:grid-cols-2">
            {posts.map((post) => {
              const isActive = post.postId === selectedPostId
              return (
                <button
                  key={post.postId}
                  type="button"
                  onClick={() => setSelectedPostId(post.postId)}
                  className={[
                    'rounded-xl border p-4 text-left transition',
                    isActive
                      ? 'border-sky-200/80 bg-sky-50/55'
                      : 'border-slate-200 bg-white hover:border-slate-300',
                  ].join(' ')}
                >
                  <p className="text-sm font-semibold text-slate-900">{post.title}</p>
                  <p className="mt-1 text-xs text-slate-500">상태: {post.status}</p>
                </button>
              )
            })}
          </div>
        )}
      </section>

      {hasPosts && (
        <section className="rounded-2xl border border-slate-200 bg-white p-5">
          <h2 className="text-lg font-semibold text-slate-900">포스팅 데모</h2>
          {!selectedPost && <p className="mt-3 text-sm text-slate-500">포스팅을 선택해 주세요.</p>}
          {selectedPost && (
            <div className="mt-4 space-y-5">
              <article className="rounded-xl border border-slate-200 bg-white p-4">
                <p className="text-xs uppercase tracking-wide text-slate-500">제목</p>
                <p className="mt-2 text-lg font-semibold text-slate-900">{selectedPost.title}</p>
              </article>

              <article className="rounded-xl border border-slate-200 bg-white p-4">
                <p className="text-xs uppercase tracking-wide text-slate-500">동영상</p>
                {videoLoading && (
                  <p className="mt-3 text-sm text-slate-500">동영상 불러오는 중...</p>
                )}
                {!videoLoading && !videoBroken && videoObjectUrl && (
                  <video
                    controls
                    className="mt-3 w-full rounded-lg border border-slate-200 bg-black"
                    src={videoObjectUrl}
                    onError={() => setVideoBroken(true)}
                  />
                )}
                {!videoLoading && videoBroken && (
                  <p className="mt-3 text-sm text-amber-700">
                    동영상을 불러올 수 없습니다. 인증 만료 또는 영상 데이터 없음일 수 있습니다.
                  </p>
                )}
              </article>

              <article className="rounded-xl border border-slate-200 bg-white p-4">
                <p className="text-xs uppercase tracking-wide text-slate-500">내용</p>
                <p className="mt-3 whitespace-pre-wrap text-sm leading-6 text-slate-700">
                  {selectedPost.content}
                </p>
              </article>
            </div>
          )}
        </section>
      )}
    </div>
  )
}

export default StudentCourseDetailPage
