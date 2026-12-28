import { useMemo, useState } from 'react'
import type { ChangeEvent, FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAppStore } from '@/stores/appStore'
import { useAuthStore } from '@/stores/authStore'
import { useDocumentTitle } from '@/hooks/useDocumentTitle'
import type { StudentSchoolLevel, UserRole } from '@/types'
import { hasSqlInjectionRisk, validatePasswordComplexity } from '@/services/security'
import { checkEmailDuplicate, login, register } from '@/services/authService'
import { extractHttpErrorMessage } from '@/services/httpError'

const tabs = [
  { key: 'login', label: '로그인' },
  { key: 'signup', label: '회원가입' },
] as const

const ROLE_STORAGE_KEY = 'audit-client:role'
type AllowedSignupRole = Extract<UserRole, 'INSTRUCTOR' | 'STUDENT'>
const ROLE_OPTIONS: AllowedSignupRole[] = ['STUDENT', 'INSTRUCTOR']
type EmailStatus = 'idle' | 'checking' | 'duplicate' | 'available'
const STUDENT_SCHOOL_LEVEL_OPTIONS: { value: StudentSchoolLevel; label: string }[] = [
  { value: 'ELEMENTARY', label: '초등학생' },
  { value: 'MIDDLE', label: '중학생' },
  { value: 'HIGH', label: '고등학생' },
  { value: 'UNIVERSITY', label: '대학생' },
]

function AuthPage() {
  const [activeTab, setActiveTab] = useState<(typeof tabs)[number]['key']>('login')
  const { setRole } = useAppStore()
  const { setAuth, accessToken } = useAuthStore()
  const [selectedRole, setSelectedRole] = useState<AllowedSignupRole | null>(null)
  const [selectedSchoolLevel, setSelectedSchoolLevel] =
    useState<StudentSchoolLevel>('ELEMENTARY')
  const [formError, setFormError] = useState<string | null>(null)
  const [passwordValue, setPasswordValue] = useState('')
  const [confirmValue, setConfirmValue] = useState('')
  const [privacyPolicyAgreed, setPrivacyPolicyAgreed] = useState(false)
  const [emailStatus, setEmailStatus] = useState<EmailStatus>('idle')
  const navigate = useNavigate()

  useDocumentTitle(
    `${activeTab === 'login' ? '로그인' : '회원가입'} | Audit Client`,
  )

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setFormError(null)

    const form = event.currentTarget
    const data = new FormData(form)
    const email = (data.get('email') as string | null)?.trim() ?? ''
    const password = (data.get('password') as string | null) ?? ''
    const confirm = (data.get('confirmPassword') as string | null) ?? ''
    const name = (data.get('name') as string | null)?.trim() ?? ''
    const school = (data.get('school') as string | null)?.trim() ?? ''
    const department = (data.get('department') as string | null)?.trim() ?? ''
    const schoolLevelRaw = (data.get('schoolLevel') as string | null)?.trim() ?? ''
    const studentGradeRaw = (data.get('studentGrade') as string | null)?.trim() ?? ''
    const studentClassRaw = (data.get('studentClass') as string | null)?.trim() ?? ''
    const studentNumberRaw = (data.get('studentNumber') as string | null)?.trim() ?? ''
    const studentIdRaw = (data.get('studentId') as string | null)?.trim() ?? ''

    const parsePositiveInt = (value: string): number | null => {
      if (!value) return null
      const parsed = Number(value)
      if (!Number.isInteger(parsed) || parsed <= 0) return null
      return parsed
    }

    const parseSchoolLevel = (value: string): StudentSchoolLevel | null => {
      if (!value) return null
      if (
        value === 'ELEMENTARY' ||
        value === 'MIDDLE' ||
        value === 'HIGH' ||
        value === 'UNIVERSITY'
      ) {
        return value
      }
      return null
    }

    if (
      hasSqlInjectionRisk(email) ||
      hasSqlInjectionRisk(password) ||
      hasSqlInjectionRisk(school) ||
      hasSqlInjectionRisk(department)
    ) {
      setFormError('입력에 위험한 패턴이 감지되었습니다. 다시 확인해주세요.')
      return
    }

    if (activeTab === 'signup') {
      if (!selectedRole) {
        setFormError('회원가입 시 역할을 선택해야 합니다.')
        return
      }
      const complexity = validatePasswordComplexity(password)
      if (!complexity.ok) {
        setFormError(`비밀번호 조건 미충족: ${complexity.reasons.join(', ')}`)
        return
      }
      if (password !== confirm) {
        setFormError('비밀번호와 확인 값이 일치하지 않습니다.')
        return
      }
      if (!privacyPolicyAgreed) {
        setFormError('개인정보보호정책에 동의해야 회원가입할 수 있습니다.')
        return
      }

      const studentGrade = parsePositiveInt(studentGradeRaw)
      const studentClass = parsePositiveInt(studentClassRaw)
      const studentNumber = parsePositiveInt(studentNumberRaw)
      const studentId = parsePositiveInt(studentIdRaw)
      const schoolLevel = parseSchoolLevel(schoolLevelRaw)
      const isUniversityStudent = schoolLevel === 'UNIVERSITY'

      if (selectedRole === 'INSTRUCTOR') {
        if (!school || !department) {
          setFormError('강사 회원가입에는 학교와 학과를 입력해야 합니다.')
          return
        }
      }

      if (selectedRole === 'STUDENT') {
        if (!school || schoolLevel === null) {
          setFormError('학생 회원가입에는 학교와 학제를 선택해야 합니다.')
          return
        }
        if (isUniversityStudent) {
          if (studentId === null) {
            setFormError('대학생 회원가입에는 학교와 학번을 모두 입력해야 합니다.')
            return
          }
        } else if (
          studentGrade === null ||
          studentClass === null ||
          studentNumber === null
        ) {
          setFormError('초/중/고 학생 회원가입에는 학교, 학년, 반, 번호를 모두 입력해야 합니다.')
          return
        }
      }

      try {
        const auth = await register({
          email,
          password,
          name,
          role: selectedRole,
          privacyPolicyAgreed,
          school: school || undefined,
          department: selectedRole === 'INSTRUCTOR' ? department || undefined : undefined,
          schoolLevel: selectedRole === 'STUDENT' ? schoolLevel ?? undefined : undefined,
          studentGrade:
            selectedRole === 'STUDENT' && !isUniversityStudent
              ? studentGrade ?? undefined
              : undefined,
          studentClass:
            selectedRole === 'STUDENT' && !isUniversityStudent
              ? studentClass ?? undefined
              : undefined,
          studentNumber:
            selectedRole === 'STUDENT' && !isUniversityStudent
              ? studentNumber ?? undefined
              : undefined,
          studentId:
            selectedRole === 'STUDENT' && isUniversityStudent
              ? studentId ?? undefined
              : undefined,
        })
        localStorage.setItem(ROLE_STORAGE_KEY, auth.user.role)
        setRole(auth.user.role)
        setAuth({
          accessToken: auth.accessToken,
          refreshToken: auth.refreshToken,
          user: auth.user,
        })
        navigate('/dashboard')
        return
      } catch (error: unknown) {
        setFormError(extractHttpErrorMessage(error, '회원가입 중 오류가 발생했습니다.'))
        return
      }
    }

    // login
    if (!password) {
      setFormError('비밀번호를 입력하세요.')
      return
    }
    try {
      const auth = await login({ email, password })
      setAuth({
        accessToken: auth.accessToken,
        refreshToken: auth.refreshToken,
        user: auth.user,
      })
      localStorage.setItem(ROLE_STORAGE_KEY, auth.user.role)
      setRole(auth.user.role)
      navigate('/dashboard')
    } catch (error: unknown) {
      setFormError(extractHttpErrorMessage(error, '로그인 중 오류가 발생했습니다.'))
    }
  }

  const handleRoleChange = (nextRole: AllowedSignupRole) => {
    setSelectedRole(nextRole)
  }

  const handleSchoolLevelChange = (e: ChangeEvent<HTMLSelectElement>) => {
    setSelectedSchoolLevel(e.target.value as StudentSchoolLevel)
  }

  const handlePasswordChange = (e: ChangeEvent<HTMLInputElement>) => {
    setPasswordValue(e.target.value)
  }

  const handleConfirmChange = (e: ChangeEvent<HTMLInputElement>) => {
    setConfirmValue(e.target.value)
  }

  const handlePrivacyPolicyChange = (e: ChangeEvent<HTMLInputElement>) => {
    setPrivacyPolicyAgreed(e.target.checked)
    if (e.target.checked && formError === '개인정보보호정책에 동의해야 회원가입할 수 있습니다.') {
      setFormError(null)
    }
  }

  const handleEmailCheck = async (email: string) => {
    if (!email) return
    setEmailStatus('checking')
    try {
      const exists = await checkEmailDuplicate(email)
      if (exists === null) {
        setFormError('서버가 중복 확인 API를 제공하지 않아 회원가입 시 자동 검증됩니다.')
        setEmailStatus('idle')
        return
      }
      setEmailStatus(exists ? 'duplicate' : 'available')
      if (exists) {
        setFormError('이미 사용 중인 이메일입니다.')
      } else {
        setFormError(null)
      }
    } catch {
      setFormError('이메일 중복 확인 중 오류가 발생했습니다. 잠시 후 다시 시도하세요.')
      setEmailStatus('idle')
    }
  }

  const passwordChecklist = useMemo(() => {
    const val = passwordValue || ''
    return [
      { label: '10자 이상', ok: val.length >= 10 },
      { label: '대문자 1자 이상', ok: /[A-Z]/.test(val) },
      { label: '소문자 1자 이상', ok: /[a-z]/.test(val) },
      { label: '숫자 1자 이상', ok: /[0-9]/.test(val) },
      { label: '특수문자 1자 이상', ok: /[^A-Za-z0-9\s]/.test(val) },
      { label: '공백 없음', ok: !/\s/.test(val) },
      { label: '같은 문자 3회 연속 금지', ok: !/(.)\1\1/.test(val) },
    ]
  }, [passwordValue])

  const currentCta = useMemo(() => {
    if (activeTab === 'signup') return '회원가입'
    return '로그인'
  }, [activeTab])

  const isSignup = activeTab === 'signup'
  const isUniversitySelected = selectedSchoolLevel === 'UNIVERSITY'

  if (accessToken) {
    return <Navigate to="/dashboard" replace />
  }

  return (
    <div className="mx-auto flex min-h-screen max-w-5xl flex-col justify-center px-6 py-10 [font-family:'SF_Pro_Display','SF_Pro_Text','Pretendard',-apple-system,BlinkMacSystemFont,'Segoe_UI',sans-serif]">
      <header className="space-y-2 rounded-[26px] border border-slate-200/80 bg-gradient-to-br from-white via-slate-50 to-sky-50 p-6 text-center shadow-[0_20px_50px_-30px_rgba(15,23,42,0.2)]">
        <p className="text-sm uppercase tracking-[0.2em] text-slate-500">Auth</p>
        <h1 className="text-3xl font-semibold text-slate-900">로그인 / 회원가입</h1>
        <p className="text-slate-500">
          회원가입에서 역할을 결정하고, 로그인 시 저장된 역할로 전용 화면에 접속합니다.
        </p>
      </header>

      <div
        className={
          isSignup ? 'mt-6 grid gap-4 md:grid-cols-[2fr,1fr]' : 'mt-6 flex justify-center'
        }
      >
        <div
          className={[
            'rounded-2xl border border-slate-200 bg-white p-6 shadow-sm',
            isSignup ? '' : 'w-full max-w-lg',
          ].join(' ')}
        >
          <div className="flex gap-2">
            {tabs.map((tab) => (
              <button
                key={tab.key}
                type="button"
                onClick={() => setActiveTab(tab.key)}
                className={[
                  'flex-1 rounded-xl px-4 py-2 text-sm font-semibold transition',
                  activeTab === tab.key
                    ? 'bg-sky-400/70 text-white shadow-sm'
                    : 'bg-slate-100 text-slate-700 hover:bg-slate-200',
                ].join(' ')}
              >
                {tab.label}
              </button>
            ))}
          </div>

          <form className="mt-6 space-y-4" onSubmit={handleSubmit}>
            <div className="space-y-2">
              <label className="block text-sm font-medium text-slate-700" htmlFor="email">
                이메일
              </label>
              <div className="flex gap-2">
                <input
                  id="email"
                  name="email"
                  type="email"
                  required
                  placeholder="you@example.com"
                  className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                />
                {isSignup && (
                  <button
                    type="button"
                    onClick={() => {
                      const input = document.getElementById('email') as HTMLInputElement | null
                      handleEmailCheck(input?.value ?? '')
                    }}
                    className="whitespace-nowrap rounded-lg border border-slate-300 bg-slate-100 px-3 py-2 text-sm font-semibold text-slate-700 transition hover:border-sky-200/80 hover:text-slate-900"
                  >
                    중복 확인
                  </button>
                )}
              </div>
              {isSignup && emailStatus === 'available' && (
                <p className="text-xs text-emerald-700">사용 가능한 이메일입니다.</p>
              )}
              {isSignup && emailStatus === 'duplicate' && (
                <p className="text-xs text-amber-700">이미 사용 중인 이메일입니다.</p>
              )}
            </div>

            {isSignup && (
              <div className="space-y-2">
                <label className="block text-sm font-medium text-slate-700" htmlFor="name">
                  이름
                </label>
                <input
                  id="name"
                  name="name"
                  type="text"
                  required
                  minLength={2}
                  maxLength={50}
                  placeholder="홍길동"
                  className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                />
              </div>
            )}

            <div className="space-y-2">
              <label
                className="block text-sm font-medium text-slate-700"
                htmlFor="password"
              >
                비밀번호
              </label>
              <input
                id="password"
                name="password"
                type="password"
                required
                placeholder="••••••••"
                className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                onChange={handlePasswordChange}
                value={passwordValue}
              />
            </div>

            {isSignup && (
              <div className="space-y-2">
                <label
                  className="block text-sm font-medium text-slate-700"
                  htmlFor="confirmPassword"
                >
                  비밀번호 확인
                </label>
                <input
                  id="confirmPassword"
                  name="confirmPassword"
                  type="password"
                  required
                  placeholder="••••••••"
                  className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                  onChange={handleConfirmChange}
                  value={confirmValue}
                />
              </div>
            )}

            {isSignup && selectedRole === 'INSTRUCTOR' && (
              <>
                <div className="space-y-2">
                  <label className="block text-sm font-medium text-slate-700" htmlFor="school">
                    학교
                  </label>
                  <input
                    id="school"
                    name="school"
                    type="text"
                    required
                    placeholder="예: A고등학교"
                    className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                  />
                </div>
                <div className="space-y-2">
                  <label className="block text-sm font-medium text-slate-700" htmlFor="department">
                    학과
                  </label>
                  <input
                    id="department"
                    name="department"
                    type="text"
                    required
                    placeholder="예: 컴퓨터공학과"
                    className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                  />
                </div>
              </>
            )}

            {isSignup && selectedRole === 'STUDENT' && (
              <>
                <div className="space-y-2">
                  <label className="block text-sm font-medium text-slate-700" htmlFor="school">
                    학교
                  </label>
                  <input
                    id="school"
                    name="school"
                    type="text"
                    required
                    placeholder="예: A고등학교"
                    className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                  />
                </div>
                <div className="space-y-2">
                  <label className="block text-sm font-medium text-slate-700" htmlFor="schoolLevel">
                    학제
                  </label>
                  <select
                    id="schoolLevel"
                    name="schoolLevel"
                    required
                    value={selectedSchoolLevel}
                    onChange={handleSchoolLevelChange}
                    className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                  >
                    {STUDENT_SCHOOL_LEVEL_OPTIONS.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label}
                      </option>
                    ))}
                  </select>
                </div>

                {!isUniversitySelected && (
                  <div className="grid grid-cols-3 gap-3">
                    <div className="space-y-2">
                      <label
                        className="block text-sm font-medium text-slate-700"
                        htmlFor="studentGrade"
                      >
                        학년
                      </label>
                      <input
                        id="studentGrade"
                        name="studentGrade"
                        type="number"
                        min={1}
                        required
                        placeholder="1"
                        className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                      />
                    </div>
                    <div className="space-y-2">
                      <label
                        className="block text-sm font-medium text-slate-700"
                        htmlFor="studentClass"
                      >
                        반
                      </label>
                      <input
                        id="studentClass"
                        name="studentClass"
                        type="number"
                        min={1}
                        required
                        placeholder="3"
                        className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                      />
                    </div>
                    <div className="space-y-2">
                      <label
                        className="block text-sm font-medium text-slate-700"
                        htmlFor="studentNumber"
                      >
                        번호
                      </label>
                      <input
                        id="studentNumber"
                        name="studentNumber"
                        type="number"
                        min={1}
                        required
                        placeholder="14"
                        className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                      />
                    </div>
                  </div>
                )}

                {isUniversitySelected && (
                  <div className="space-y-2">
                    <label className="block text-sm font-medium text-slate-700" htmlFor="studentId">
                      학번
                    </label>
                    <input
                      id="studentId"
                      name="studentId"
                      type="number"
                      min={1}
                      required
                      placeholder="20261234"
                      className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 outline-none ring-sky-200 transition focus:ring-2"
                    />
                  </div>
                )}
              </>
            )}

            {isSignup && (
              <div className="space-y-2 rounded-xl border border-slate-200 bg-slate-50 p-4">
                <label className="flex items-start gap-3 text-sm text-slate-700">
                  <input
                    type="checkbox"
                    checked={privacyPolicyAgreed}
                    onChange={handlePrivacyPolicyChange}
                    className="mt-0.5 rounded border-slate-300 bg-white text-sky-500 focus:ring-sky-200"
                  />
                  <span>
                    <span className="font-semibold text-slate-900">개인정보보호정책 동의(필수)</span>
                    <span className="ml-1 text-slate-500">
                      학생과 강사 모두 회원가입을 진행하려면 동의가 필요합니다.
                    </span>
                  </span>
                </label>
              </div>
            )}

            {formError && (
              <p className="text-sm font-medium text-amber-700">{formError}</p>
            )}

            <button
              className="inline-flex w-full items-center justify-center rounded-lg bg-sky-400/70 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-400/85 disabled:cursor-not-allowed disabled:opacity-70"
              type="submit"
              disabled={isSignup ? !selectedRole : false}
            >
              {currentCta}
            </button>

            {!isSignup && (
              <Link
                to="/admin/auth"
                className="block text-center text-sm text-slate-500 transition hover:text-slate-700"
              >
                관리자 로그인으로 이동
              </Link>
            )}

            {isSignup && (
              <div className="space-y-2 rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs text-slate-600">
                <p className="font-semibold text-slate-700">비밀번호 복잡도 체크</p>
                <ul className="space-y-1">
                  {passwordChecklist.map((item) => (
                    <li
                      key={item.label}
                      className={[
                        'flex items-center gap-2',
                        item.ok ? 'text-emerald-700' : 'text-slate-500',
                      ].join(' ')}
                    >
                      <span
                        className={[
                          'inline-block h-2.5 w-2.5 rounded-full',
                          item.ok ? 'bg-emerald-400' : 'bg-slate-700',
                        ].join(' ')}
                      />
                      {item.label}
                    </li>
                  ))}
                </ul>
                <p className="text-[11px] text-slate-500">
                  최종 검증은 서버에서 다시 수행되어야 합니다.
                </p>
              </div>
            )}
          </form>
        </div>

        {isSignup && (
          <div className="rounded-2xl border border-slate-200 bg-slate-50 p-6 shadow-sm">
            <p className="text-sm font-semibold text-slate-700">역할 선택</p>
            <p className="mt-1 text-xs text-slate-500">
              회원가입 시 선택한 역할이 저장되어 이후 로그인에 사용됩니다.
            </p>
            <div className="mt-4 space-y-2">
              {ROLE_OPTIONS.map((r) => (
                <button
                  key={r}
                  type="button"
                  onClick={() => handleRoleChange(r)}
                  className={[
                    'w-full rounded-lg border px-3 py-2 text-left text-sm font-medium transition',
                    selectedRole === r
                      ? 'border-sky-200/80 bg-sky-100/55 text-slate-900'
                      : 'border-slate-200 bg-white text-slate-700 hover:border-sky-200/80',
                  ].join(' ')}
                >
                  {roleLabel(r)}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  )
}

const roleLabel = (role: UserRole) => {
  if (role === 'STUDENT') return '학생'
  if (role === 'INSTRUCTOR') return '강사'
  return '관리자'
}

export default AuthPage
