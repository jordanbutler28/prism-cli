package utils

import model.Token
import model.Type
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class AnsiColourTest {
    @Nested
    inner class HexParsing {
        @Test
        fun `parseHexRgb parses 6-digit hex codes with or without hash`() {
            assertEquals(Triple(37, 99, 235), parseHexRgb("#2563EB"))
            assertEquals(Triple(0, 87, 255), parseHexRgb("0057ff"))
            assertEquals(Triple(255, 255, 255), parseHexRgb("  #FFFFFF  "))
        }

        @Test
        fun `parseHexRgb expands shorthand 3-digit hex codes`() {
            assertEquals(Triple(0, 85, 255), parseHexRgb("#05f"))
            assertEquals(Triple(255, 0, 170), parseHexRgb("f0a"))
        }

        @Test
        fun `parseHexRgb returns null for malformed or wrong-length hex strings`() {
            assertNull(parseHexRgb(""))
            assertNull(parseHexRgb("   "))
            assertNull(parseHexRgb("#"))
            assertNull(parseHexRgb("#12"))
            assertNull(parseHexRgb("#1234"))
            assertNull(parseHexRgb("#1234567"))
            assertNull(parseHexRgb("#gggggg"))
            assertNull(parseHexRgb("rgb(37, 99, 235)"))
        }
    }

    @Nested
    inner class TokenValueFormatting {
        @Test
        fun `formatTokenValuePreview renders ANSI swatch and reset for valid RRGGBB colour`() {
            val formatted = formatTokenValuePreview("#2563EB", Type.COLOUR)

            assertNotNull(formatted)
            assertTrue(formatted.contains("\u001B[48;2;37;99;235m"))
            assertTrue(formatted.contains("\u001B[38;2;37;99;235m"))
            assertTrue(formatted.contains("\u001B[0m"))
            assertTrue(formatted.endsWith("#2563EB"))
        }

        @Test
        fun `formatTokenValuePreview expands shorthand RGB hex into 24-bit ANSI RGB values`() {
            val formatted = formatTokenValuePreview("#05f", Type.COLOUR)

            assertTrue(formatted.contains("\u001B[48;2;0;85;255m"))
            assertTrue(formatted.contains("\u001B[38;2;0;85;255m"))
            assertTrue(formatted.contains("\u001B[0m"))
        }

        @Test
        fun `formatTokenValuePreview falls back to plain text on invalid hex`() {
            val invalidValues = listOf("not-a-colour", "#12345", "#zzzzzz", "")

            invalidValues.forEach { raw ->
                val result = formatTokenValuePreview(raw, Type.COLOUR)
                assertEquals(raw, result)
                assertFalse(result.contains("\u001B"))
            }
        }

        @Test
        fun `formatTokenValuePreview ignores ANSI swatch for non-colour tokens`() {
            val typographyToken = Token(id = 2, name = "Body Size", type = Type.TYPOGRAPHY, value = "16px")
            val spacingToken = Token(id = 3, name = "Space Medium", type = Type.SPACING, value = "#ffffff")

            assertEquals("16px", formatTokenValuePreview(typographyToken))
            assertFalse(formatTokenValuePreview(typographyToken).contains("\u001B"))

            assertEquals("#ffffff", formatTokenValuePreview(spacingToken))
            assertFalse(formatTokenValuePreview(spacingToken).contains("\u001B"))
        }
    }
}