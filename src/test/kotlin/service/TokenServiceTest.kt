package service

import model.Token
import model.Type
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import persistence.CSSTokenExporter
import persistence.JSONSerializer
import java.io.File
import java.nio.file.Path

class TokenServiceTest {
    private lateinit var emptyTokenService: TokenService
    private lateinit var populatedTokenService: TokenService
    private lateinit var token1: Token
    private lateinit var token2: Token
    private lateinit var token3: Token
    private lateinit var token4: Token
    private lateinit var token5: Token

    @BeforeEach
    fun setUp() {
        token1 = Token(0, "Brand Primary", Type.COLOUR, "#0057FF")
        token2 = Token(0, "Body Font Size", Type.TYPOGRAPHY, "16px")
        token3 = Token(0, "Space Medium", Type.SPACING, "16")
        token4 = Token(0, "Card Radius", Type.BORDER_RADIUS, "8px")
        token5 = Token(0, "Elevation Low", Type.SHADOW, "0 2px 4px rgba(0,0,0,0.1)")

        emptyTokenService = TokenService(JSONSerializer(File("tokens.json")))
        populatedTokenService = TokenService(JSONSerializer(File("tokens.json")))

        populatedTokenService.addToken(token1)
        populatedTokenService.addToken(token2)
        populatedTokenService.addToken(token3)
        populatedTokenService.addToken(token4)
    }

    @Nested
    inner class AddTokens {
        @Test
        fun `add token to an empty service increases size correctly`() {
            assertEquals(0, emptyTokenService.getTokens().size)
            emptyTokenService.addToken(token1)
            assertEquals(1, emptyTokenService.getTokens().size)
        }

        @Test
        fun `add token to a populated service increases size correctly`() {
            assertEquals(4, populatedTokenService.getTokens().size)
            populatedTokenService.addToken(token5)
            assertEquals(5, populatedTokenService.getTokens().size)
        }

        @Test
        fun `add token stores correct values`() {
            emptyTokenService.addToken(token1)

            val retrieved = emptyTokenService.getTokens().first()
            assertEquals("Brand Primary", retrieved.name)
            assertEquals(Type.COLOUR, retrieved.type)
            assertEquals("#0057FF", retrieved.value)
        }

        @Test
        fun `add token assigns auto-incrementing ids starting at 1`() {
            emptyTokenService.addToken(token1)
            emptyTokenService.addToken(token2)

            val tokens = emptyTokenService.getTokens()
            assertEquals(1, tokens[0].id)
            assertEquals(2, tokens[1].id)
        }

        @Test
        fun `ensure ids remain unique after multiple inserts`() {
            val ids = populatedTokenService.getTokens().map { it.id }
            assertEquals(listOf(1, 2, 3, 4), ids)
        }
    }

    @Nested
    inner class GetTokens {
        @Test
        fun `getTokens returns an empty list when service is empty`() {
            assertTrue(emptyTokenService.getTokens().isEmpty())
        }

        @Test
        fun `getTokens returns all tokens when populated`() {
            val tokens = populatedTokenService.getTokens()
            assertEquals(4, tokens.size)
            assertTrue(tokens.containsAll(listOf(token1, token2, token3, token4)))
        }
    }

    @Nested
    inner class UpdateTokens {
        @Test
        fun `update existing token returns true`() {
            val updated = Token(0, "Brand Primary Updated", Type.COLOUR, "#0044CC")
            assertTrue(populatedTokenService.updateToken(1, updated))
        }

        @Test
        fun `update non-existing token returns false`() {
            val updated = Token(0, "Missing Token", Type.SPACING, "24")
            assertFalse(populatedTokenService.updateToken(99, updated))
        }

        @Test
        fun `update empty service returns false`() {
            val updated = Token(0, "Brand Primary Updated", Type.COLOUR, "#0044CC")
            assertFalse(emptyTokenService.updateToken(1, updated))
        }

        @Test
        fun `update existing token changes its stored values`() {
            val updated = Token(0, "Space Large", Type.SPACING, "32")
            populatedTokenService.updateToken(3, updated)

            val retrieved = populatedTokenService.getTokens().first { it.id == 3 }
            assertEquals("Space Large", retrieved.name)
            assertEquals(Type.SPACING, retrieved.type)
            assertEquals("32", retrieved.value)
        }

        @Test
        fun `update existing token does not change number of tokens`() {
            val sizeBefore = populatedTokenService.getTokens().size
            val updated = Token(0, "Updated Font Size", Type.TYPOGRAPHY, "18px")

            populatedTokenService.updateToken(2, updated)

            assertEquals(sizeBefore, populatedTokenService.getTokens().size)
        }

        @Test
        fun `update existing token preserves its id even if updated object has different id`() {
            val updated = Token(999, "Pinned ID Token", Type.OPACITY, "0.5")
            populatedTokenService.updateToken(4, updated)

            val retrieved = populatedTokenService.getTokens().first { it.id == 4 }
            assertEquals(4, retrieved.id)
            assertEquals("Pinned ID Token", retrieved.name)
            assertEquals(Type.OPACITY, retrieved.type)
            assertEquals("0.5", retrieved.value)
        }
    }

    @Nested
    inner class DeleteTokens {
        @Test
        fun `delete existing token returns true`() {
            assertTrue(populatedTokenService.deleteToken(1))
        }

        @Test
        fun `delete non-existing token returns false`() {
            assertFalse(populatedTokenService.deleteToken(99))
        }

        @Test
        fun `delete from empty service returns false`() {
            assertFalse(emptyTokenService.deleteToken(1))
        }

        @Test
        fun `delete from populated service reduces size by one`() {
            val sizeBefore = populatedTokenService.getTokens().size
            populatedTokenService.deleteToken(2)
            assertEquals(sizeBefore - 1, populatedTokenService.getTokens().size)
        }

        @Test
        fun `delete existing token removes correct token`() {
            populatedTokenService.deleteToken(2)
            assertFalse(populatedTokenService.getTokens().any { it.id == 2 })
        }

        @Test
        fun `delete one token does not remove other tokens`() {
            populatedTokenService.deleteToken(1)
            val remainingIds = populatedTokenService.getTokens().map { it.id }
            assertEquals(listOf(2, 3, 4), remainingIds)
        }
    }

    @Nested
    inner class SearchAndFilterTokens {
        @Test
        fun `searchTokens matches by name or value case-insensitively`() {
            val byName = populatedTokenService.searchTokens("BRAND")
            assertEquals(listOf(token1), byName)

            val byValue = populatedTokenService.searchTokens("#0057ff")
            assertEquals(listOf(token1), byValue)
        }

        @Test
        fun `searchTokens returns all tokens when query is blank or whitespace`() {
            assertEquals(populatedTokenService.getTokens(), populatedTokenService.searchTokens(""))
            assertEquals(populatedTokenService.getTokens(), populatedTokenService.searchTokens("   "))
        }

        @Test
        fun `searchTokens returns empty list on non-match or empty service`() {
            assertTrue(populatedTokenService.searchTokens("nonexistent-xyz").isEmpty())
            assertTrue(emptyTokenService.searchTokens("brand").isEmpty())
        }

        @Test
        fun `getTokensByType matches display label or enum name case-insensitively`() {
            assertEquals(listOf(token1), populatedTokenService.getTokensByType("Colour"))
            assertEquals(listOf(token1), populatedTokenService.getTokensByType("colour"))
            assertEquals(listOf(token1), populatedTokenService.getTokensByType("COLOUR"))
        }

        @Test
        fun `getTokensByType returns empty list for unmatched type or empty service`() {
            assertTrue(populatedTokenService.getTokensByType("Shadow").isEmpty())
            assertTrue(emptyTokenService.getTokensByType("Colour").isEmpty())
        }
    }

    @Nested
    inner class Persistence {
        @TempDir
        lateinit var tempDir: Path

        private fun tempJsonFile(name: String = "tokens.json"): File = tempDir.resolve(name).toFile()

        @Test
        fun `store writes tokens to json file`() {
            val file = tempJsonFile()
            val service = TokenService(JSONSerializer(file))
            service.addToken(token1)
            service.addToken(token2)

            service.store()

            assertTrue(file.exists())
            assertTrue(file.length() > 0L)
        }

        @Test
        fun `load restores stored tokens with all properties and ids`() {
            val file = tempJsonFile()
            val writer = TokenService(JSONSerializer(file))
            writer.addToken(token1)
            writer.addToken(token2)
            writer.store()

            val reader = TokenService(JSONSerializer(file))
            reader.load()

            val loaded = reader.getTokens()
            assertEquals(2, loaded.size)
            assertEquals(1, loaded[0].id)
            assertEquals("Brand Primary", loaded[0].name)
            assertEquals(Type.COLOUR, loaded[0].type)
            assertEquals("#0057FF", loaded[0].value)

            assertEquals(2, loaded[1].id)
            assertEquals("Body Font Size", loaded[1].name)
            assertEquals(Type.TYPOGRAPHY, loaded[1].type)
            assertEquals("16px", loaded[1].value)
        }

        @Test
        fun `load recovers lastId so newly added tokens receive next id`() {
            val file = tempJsonFile()
            val writer = TokenService(JSONSerializer(file))
            writer.addToken(token1) // id 1
            writer.addToken(token2) // id 2
            writer.addToken(token3) // id 3
            writer.store()

            val reloaded = TokenService(JSONSerializer(file))
            reloaded.load()
            reloaded.addToken(token5)

            val added = reloaded.getTokens().last()
            assertEquals("Elevation Low", added.name)
            assertEquals(4, added.id)
        }

        @Test
        fun `store and load handle empty token list`() {
            val file = tempJsonFile()
            val writer = TokenService(JSONSerializer(file))
            writer.store()

            val reloaded = TokenService(JSONSerializer(file))
            reloaded.load()

            assertTrue(reloaded.getTokens().isEmpty())
        }

        @Test
        fun `store reflects updates and deletions after reload`() {
            val file = tempJsonFile()
            val service = TokenService(JSONSerializer(file))
            service.addToken(token1)
            service.addToken(token2)
            service.updateToken(1, Token(0, "Brand Primary Dark", Type.COLOUR, "#003399"))
            service.deleteToken(2)
            service.store()

            val reloaded = TokenService(JSONSerializer(file))
            reloaded.load()

            val tokens = reloaded.getTokens()
            assertEquals(1, tokens.size)
            assertEquals(1, tokens[0].id)
            assertEquals("Brand Primary Dark", tokens[0].name)
            assertEquals("#003399", tokens[0].value)
        }
    }

    @Nested
    inner class CssExport {
        @TempDir
        lateinit var tempDir: Path

        private val exporter = CSSTokenExporter()

        @Test
        fun `formatTokensAsCss outputs token-only root custom properties`() {
            val service = TokenService(JSONSerializer(tempDir.resolve("tokens.json").toFile()))
            service.addToken(token1)
            service.addToken(token2)

            val css = exporter.formatTokensAsCss(service.getTokens())

            assertEquals(
                """
                :root {
                  --brand-primary: #0057FF;
                  --body-font-size: 16px;
                }
                """.trimIndent() + "\n",
                css,
            )
            assertFalse(css.contains("Component"))
        }

        @Test
        fun `sanitiseTokenName normalises spaces uppercase and punctuation`() {
            assertEquals("brand-primary-bg-01", exporter.sanitiseTokenName("  Brand Primary / BG_01!  "))
            assertEquals("spacing-base-md", exporter.sanitiseTokenName("---Spacing.Base.Md---"))
            assertEquals("token", exporter.sanitiseTokenName("   ***   "))
        }

        @Test
        fun `formatTokensAsCss handles empty token list cleanly`() {
            val css = exporter.formatTokensAsCss(emptyList())
            assertEquals(":root {\n}\n", css)
        }

        @Test
        fun `exportToFile appends css extension creates directories and writes valid stylesheet`() {
            val service = TokenService(JSONSerializer(tempDir.resolve("tokens.json").toFile()))
            service.addToken(Token(0, "Accent / Hover_01!", Type.COLOUR, "#112233"))

            val outputWithoutExtension = tempDir.resolve("nested/theme").toFile()
            exporter.exportToFile(service.getTokens(), outputWithoutExtension)

            val expectedFile = tempDir.resolve("nested/theme.css").toFile()
            assertTrue(expectedFile.exists())
            assertEquals(
                """
                :root {
                  --accent-hover-01: #112233;
                }
                """.trimIndent() + "\n",
                expectedFile.readText(Charsets.UTF_8),
            )
        }

        @Test
        fun `exportToFile throws when target path is an existing directory`() {
            val existingDir = tempDir.resolve("blocked.css").toFile().apply { mkdirs() }
            val service = TokenService(JSONSerializer(tempDir.resolve("tokens.json").toFile()))
            service.addToken(token1)

            assertThrows<Exception> {
                exporter.exportToFile(service.getTokens(), existingDir)
            }
        }
    }
}
