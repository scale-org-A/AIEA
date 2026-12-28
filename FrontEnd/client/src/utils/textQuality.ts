const CONTROL_OR_REPLACEMENT_PATTERN = /[\u0000-\u001f\u007f�]/u
const MEANINGFUL_CHAR_PATTERN = /[\p{Script=Hangul}\p{Script=Latin}\p{Nd}]/u
const SYMBOL_OR_PUNCTUATION_PATTERN = /[\p{P}\p{S}]/u

function countMatches(text: string, pattern: RegExp) {
  const matches = text.match(new RegExp(pattern.source, pattern.flags.includes('g') ? pattern.flags : `${pattern.flags}g`))
  return matches?.length ?? 0
}

export function isRenderableText(text: string | null | undefined, threshold = 0.35) {
  if (typeof text !== 'string') return false

  const trimmed = text.trim()
  if (!trimmed) return false
  if (CONTROL_OR_REPLACEMENT_PATTERN.test(trimmed)) return false

  const totalLength = [...trimmed].length
  if (totalLength < 4) return MEANINGFUL_CHAR_PATTERN.test(trimmed)

  const meaningfulCount = countMatches(trimmed, MEANINGFUL_CHAR_PATTERN)
  const symbolCount = countMatches(trimmed, SYMBOL_OR_PUNCTUATION_PATTERN)
  const meaningfulRatio = meaningfulCount / totalLength

  if (meaningfulCount === 0) return false
  if (meaningfulRatio < threshold && symbolCount > meaningfulCount) return false

  return true
}

export function getSafeText(
  text: string | null | undefined,
  fallback: string,
  threshold = 0.35,
) {
  if (!isRenderableText(text, threshold)) return fallback
  return text!.trim()
}
