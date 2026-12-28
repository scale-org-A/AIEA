import { Navigate, Outlet } from 'react-router-dom'
import { useAuthStore } from '@/stores/authStore'

type Props = {
  children?: React.ReactNode
}

function ProtectedRoute({ children }: Props) {
  const { accessToken } = useAuthStore()

  if (!accessToken) {
    return <Navigate to="/" replace />
  }

  return children ? <>{children}</> : <Outlet />
}

export default ProtectedRoute
