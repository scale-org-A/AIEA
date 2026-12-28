import { Link } from 'react-router-dom'

function NotFoundPage() {
  return (
    <div className="mx-auto max-w-2xl rounded-2xl border border-slate-800 bg-slate-900/30 p-8 text-center">
      <h1 className="text-3xl font-semibold text-white">404</h1>
      <p className="mt-3 text-slate-400">요청한 페이지를 찾을 수 없습니다.</p>
      <Link
        to="/"
        className="mt-6 inline-flex items-center justify-center rounded-lg bg-accent px-4 py-2 text-sm font-semibold text-white transition hover:brightness-110"
      >
        대시보드로 돌아가기
      </Link>
    </div>
  )
}

export default NotFoundPage
