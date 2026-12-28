import axios from 'axios'

const DEFAULT_API_BASE_URL = '/api'
const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? DEFAULT_API_BASE_URL).replace(/\/$/, '')
const isDev = import.meta.env.DEV
const AUTH_STORAGE_KEY = 'audit-client:auth'
const ROLE_STORAGE_KEY = 'audit-client:role'

const isAuthEndpoint = (url?: string) => {
  if (!url) return false
  return (
    url.includes('/auth/login') ||
    url.includes('/auth/register') ||
    url.includes('/auth/refresh') ||
    url.includes('/admin/auth/login')
  )
}

const extractApiErrorCode = (error: unknown): string | undefined => {
  if (typeof error !== 'object' || error === null) return undefined
  const maybeError = error as {
    response?: {
      data?: {
        error?: {
          code?: unknown
        }
      }
    }
  }
  const code = maybeError.response?.data?.error?.code
  return typeof code === 'string' ? code : undefined
}

const redirectToLoginOnUnauthorized = () => {
  localStorage.removeItem(AUTH_STORAGE_KEY)
  localStorage.removeItem(ROLE_STORAGE_KEY)
  if (window.location.pathname !== '/') {
    window.location.assign('/')
  }
}

const clearHeaderValue = (headers: unknown, headerName: string) => {
  if (!headers || typeof headers !== 'object') return
  const headerBag = headers as Record<string, unknown> & {
    delete?: (name: string) => void
    set?: (name: string, value: unknown) => void
  }

  headerBag.delete?.(headerName)
  delete headerBag[headerName]
}

const clearContentTypeHeader = (headers: unknown) => {
  clearHeaderValue(headers, 'Content-Type')
  clearHeaderValue(headers, 'content-type')
}

const apiClient = axios.create({
  baseURL: apiBaseUrl,
  timeout: 15000,
})

if (isDev) {
  const source = import.meta.env.VITE_API_BASE_URL ? 'VITE_API_BASE_URL' : 'default'
  console.info(`[API][INIT] baseURL=${apiBaseUrl} (${source})`)
}

apiClient.interceptors.request.use((config) => {
  const raw = localStorage.getItem(AUTH_STORAGE_KEY)
  let hasToken = false
  const requestUrl = config.url as string | undefined

  if (config.data instanceof FormData) {
    clearContentTypeHeader(config.headers)
  }

  if (isAuthEndpoint(requestUrl)) {
    delete config.headers.Authorization
  } else if (raw) {
    try {
      const parsed = JSON.parse(raw) as { accessToken?: string | null }
      if (parsed.accessToken) {
        config.headers.Authorization = `Bearer ${parsed.accessToken}`
        hasToken = true
      } else {
        delete config.headers.Authorization
      }
    } catch {
      delete config.headers.Authorization
    }
  } else {
    delete config.headers.Authorization
  }

  if (isDev) {
    const method = (config.method ?? 'GET').toUpperCase()
    const url = `${config.baseURL ?? ''}${config.url ?? ''}`
    console.info(`[API][REQ] ${method} ${url}`, { params: config.params, hasToken })
  }

  return config
})

apiClient.interceptors.response.use(
  (response) => {
    if (isDev) {
      const method = (response.config.method ?? 'GET').toUpperCase()
      const url = `${response.config.baseURL ?? ''}${response.config.url ?? ''}`
      console.info(`[API][RES] ${response.status} ${method} ${url}`)
    }
    return response
  },
  (error) => {
    const status = error.response?.status
    const requestUrl = error.config?.url as string | undefined
    const errorCode = extractApiErrorCode(error)

    const shouldRedirectToAuth =
      !isAuthEndpoint(requestUrl) && (status === 401 || errorCode === 'USER_NOT_FOUND')

    if (shouldRedirectToAuth) {
      redirectToLoginOnUnauthorized()
      // Avoid page-level catch blocks pushing /error while login redirect is in progress.
      return new Promise(() => {})
    }

    if (isDev) {
      const method = (error.config?.method ?? 'GET').toUpperCase()
      const url = `${error.config?.baseURL ?? ''}${error.config?.url ?? ''}`
      const devStatus = status ?? 'NO_RESPONSE'
      const message = error.response?.data?.error?.message ?? error.message
      console.error(`[API][ERR] ${devStatus} ${method} ${url} - ${message}`)
    }
    return Promise.reject(error)
  },
)

export default apiClient
