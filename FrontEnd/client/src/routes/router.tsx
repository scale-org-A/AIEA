import { createBrowserRouter } from 'react-router-dom'
import AppLayout from '@/components/layout/AppLayout'
import DashboardPage from '@/pages/DashboardPage'
import InstructorRecordingPage from '@/pages/InstructorRecordingPage'
import InstructorRecordingTrimWindowPage from '@/pages/InstructorRecordingTrimWindowPage'
import InstructorQnaPage from '@/pages/InstructorQnaPage'
import StudentCourseListPage from '@/pages/StudentCourseListPage'
import StudentCourseDetailPage from '@/pages/StudentCourseDetailPage'
import StudentQnaPage from '@/pages/StudentQnaPage'
import StudentQnaCreateWindowPage from '@/pages/StudentQnaCreateWindowPage'
import StudentEnrollmentPage from '@/pages/StudentEnrollmentPage'
import AuthPage from '@/pages/AuthPage'
import NotFoundPage from '@/pages/NotFoundPage'
import ErrorPage from '@/pages/ErrorPage'
import ProtectedRoute from '@/routes/ProtectedRoute'
import AdminAuthPage from '@/pages/AdminAuthPage'
import AdminTeacherApprovalPage from '@/pages/AdminTeacherApprovalPage'
import AdminAuthLogPage from '@/pages/AdminAuthLogPage'
import PasswordResetPage from '@/pages/PasswordResetPage'
import TeacherPendingPage from '@/pages/TeacherPendingPage'
import InstructorEnrollmentPage from '@/pages/InstructorEnrollmentPage'
import InstructorPostEditPage from '@/pages/InstructorPostEditPage'
import InstructorSttInspectionPage from '@/pages/InstructorSttInspectionPage'

export const router = createBrowserRouter([
  { path: '/', element: <AuthPage /> },
  { path: '/auth', element: <AuthPage /> },
  { path: '/admin/auth', element: <AdminAuthPage /> },
  { path: '/password-reset', element: <PasswordResetPage /> },
  { path: '/teacher/pending', element: <TeacherPendingPage /> },
  { path: '/error', element: <ErrorPage /> },
  {
    path: '/student/qna/new',
    element: (
      <ProtectedRoute>
        <StudentQnaCreateWindowPage />
      </ProtectedRoute>
    ),
  },
  {
    path: '/instructor/recording/trim-window',
    element: (
      <ProtectedRoute>
        <InstructorRecordingTrimWindowPage />
      </ProtectedRoute>
    ),
  },
  {
    element: (
      <ProtectedRoute>
        <AppLayout />
      </ProtectedRoute>
    ),
    children: [
      { path: '/dashboard', element: <DashboardPage /> },
      { path: '/student/courses', element: <StudentCourseListPage /> },
      { path: '/student/courses/:courseId', element: <StudentCourseDetailPage /> },
      { path: '/student/enrollments', element: <StudentEnrollmentPage /> },
      { path: '/student/qna', element: <StudentQnaPage /> },
      { path: '/instructor/recording', element: <InstructorRecordingPage /> },
      { path: '/instructor/posts/:postId/edit', element: <InstructorPostEditPage /> },
      { path: '/instructor/posts/:postId/stt-inspection', element: <InstructorSttInspectionPage /> },
      { path: '/instructor/enrollments', element: <InstructorEnrollmentPage /> },
      { path: '/instructor/qna', element: <InstructorQnaPage /> },
      { path: '/admin/teacher-approvals', element: <AdminTeacherApprovalPage /> },
      { path: '/admin/auth-logs', element: <AdminAuthLogPage /> },
    ],
  },
  { path: '*', element: <NotFoundPage /> },
])
