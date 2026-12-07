package utils

import model.Token
import model.Type

private const val ANSI_RESET = "\u001B[0m"

/**
 * Formats [value] with a 24-bit ANSI swatch block if [tokenType] is [Type.COLOUR]
 * and [value] is a valid `#RGB` or `#RRGGBB` hex string.
 *
 * Falls back safely to [value] without ANSI escape sequences when invalid or non-colour.
 */
fun formatTokenValuePreview(
    value: String,
    tokenType: Type? = Type.COLOUR,
): String {
    if (tokenType != Type.COLOUR) return value

    val rgb = parseHexRgb(value) ?: return value
    val (r, g, b) = rgb
    val swatch = "\u001B[48;2;$r;$g;${b}m   $ANSI_RESET"
    return "$swatch $value"
}

/**
 * Convenience overload for formatting a [Token] value in CLI listings and reports.
 */
fun formatTokenValuePreview(token: Token): String = formatTokenValuePreview(value = token.value, tokenType = token.type)

internal fun parseHexRgb(raw: String): Triple<Int, Int, Int>? {
    val cleaned = raw.trim().removePrefix("#")
    val expanded =
        when (cleaned.length) {
            3 -> {
                buildString(6) {
                    for (ch in cleaned) {
                        append(ch)
                        append(ch)
                    }
                }
            }

            6 -> {
                cleaned
            }

            else -> {
                return null
            }
        }

    if (!expanded.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
        return null
    }

    val r = expanded.substring(0, 2).toInt(16)
    val g = expanded.substring(2, 4).toInt(16)
    val b = expanded.substring(4, 6).toInt(16)
    return Triple(r, g, b)
}
