const sqlTokens = [
  /(\b)(select|union|insert|update|delete|drop|alter|exec|xp_)(\b)/i,
  /(--|;|\/\*|\*\/)/,
]

/**
 * 매우 기초적인 SQL 인젝션 위험 패턴을 클라이언트에서 차단한다.
 * 최종 방어는 반드시 서버/DB 층에서 수행되어야 한다.
 */
export const hasSqlInjectionRisk = (value: string) =>
  sqlTokens.some((pattern) => pattern.test(value))

export type PasswordComplexityResult = {
  ok: boolean
  reasons: string[]
}

export const validatePasswordComplexity = (value: string): PasswordComplexityResult => {
  const reasons: string[] = []
  if (value.length < 10) reasons.push('10자 이상')
  if (!/[A-Z]/.test(value)) reasons.push('대문자 1자 이상')
  if (!/[a-z]/.test(value)) reasons.push('소문자 1자 이상')
  if (!/[0-9]/.test(value)) reasons.push('숫자 1자 이상')
  if (!/[^A-Za-z0-9\s]/.test(value)) reasons.push('특수문자 1자 이상')
  if (/\s/.test(value)) reasons.push('공백 사용 불가')
  if (/(.)\1\1/.test(value)) reasons.push('같은 문자 3회 연속 금지')

  return { ok: reasons.length === 0, reasons }
}
