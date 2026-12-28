type HttpError = {
  code?: string
  message?: string
  response?: {
    status?: number
    data?: {
      message?: string
      error?: {
        message?: string
      }
    }
  }
}

export const RECORDING_FILE_MAX_SIZE = 1536 * 1024 * 1024
export const ATTACHMENT_FILE_MAX_SIZE = 10 * 1024 * 1024

export const extractHttpErrorMessage = (error: unknown, fallback: string) => {
  const maybe = error as HttpError
  if (!maybe.response) {
    if (maybe.code === 'ECONNABORTED') {
      return '서버 응답 시간이 초과되었습니다. 잠시 후 다시 시도해 주세요.'
    }
    const networkMessage =
      '서버에 연결할 수 없습니다. 백엔드 실행 상태와 API 주소를 확인해 주세요.'
    if (typeof maybe.message === 'string' && maybe.message.toLowerCase().includes('network')) {
      return networkMessage
    }
    if (typeof maybe.message === 'string' && maybe.message.trim()) {
      return `${networkMessage} (${maybe.message.trim()})`
    }
    return networkMessage
  }

  const raw =
    maybe.response?.data?.error?.message ??
    maybe.response?.data?.message ??
    maybe.message
  const message = typeof raw === 'string' ? raw.trim() : ''
  if (!message) return fallback
  return message
}

export const isFileSizeExceeded = (file: File | null | undefined, maxBytes: number) =>
  !!file && file.size > maxBytes

export const formatFileSizeLimit = (maxBytes: number) => {
  const gigabytes = maxBytes / (1024 * 1024 * 1024)
  if (gigabytes >= 1) {
    return Number.isInteger(gigabytes) ? `${gigabytes}GB` : `${gigabytes.toFixed(1)}GB`
  }

  const megabytes = maxBytes / (1024 * 1024)
  return Number.isInteger(megabytes) ? `${megabytes}MB` : `${megabytes.toFixed(1)}MB`
}

export const buildFileSizeLimitMessage = (label: string, maxBytes: number) =>
  `${label}은 ${formatFileSizeLimit(maxBytes)} 이하만 업로드할 수 있습니다.`
