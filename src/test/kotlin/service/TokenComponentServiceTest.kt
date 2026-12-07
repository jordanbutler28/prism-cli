package service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import persistence.JSONSerializer
import java.io.File
import java.nio.file.Path

class TokenComponentServiceTest {
    private lateinit var emptyService: TokenComponentService
    private lateinit var populatedService: TokenComponentService

    @BeforeEach
    fun setUp() {
        emptyService = TokenComponentService(JSONSerializer(File("tokenComponents.json")))
        populatedService = TokenComponentService(JSONSerializer(File("tokenComponents.json")))

        // Component 1 linked to Tokens 1 and 2; Component 2 linked to Token 2
        populatedService.linkTokenToComponent(componentId = 1, tokenId = 1)
        populatedService.linkTokenToComponent(componentId = 1, tokenId = 2)
        populatedService.linkTokenToComponent(componentId = 2, tokenId = 2)
    }

    @Nested
    inner class LinkTokens {
        @Test
        fun `linking a new token to a component returns true`() {
            assertTrue(emptyService.linkTokenToComponent(componentId = 1, tokenId = 10))
            assertEquals(listOf(10), emptyService.getTokenIdsForComponent(componentId = 1))
        }

        @Test
        fun `linking same token to different components is allowed`() {
            assertTrue(emptyService.linkTokenToComponent(componentId = 1, tokenId = 5))
            assertTrue(emptyService.linkTokenToComponent(componentId = 2, tokenId = 5))
            assertEquals(listOf(1, 2), emptyService.getComponentIdsForToken(tokenId = 5))
        }

        @Test
        fun `linking duplicate token and component pair returns false`() {
            assertFalse(populatedService.linkTokenToComponent(componentId = 1, tokenId = 1))
            assertEquals(listOf(1, 2), populatedService.getTokenIdsForComponent(componentId = 1))
        }

        @Test
        fun `linkTokenToComponent delegates and blocks duplicates`() {
            assertTrue(emptyService.linkTokenToComponent(componentId = 3, tokenId = 7))
            assertFalse(emptyService.linkTokenToComponent(componentId = 3, tokenId = 7))
        }

        @Test
        fun `re-linking a previously unlinked pair is allowed`() {
            assertTrue(populatedService.unlinkTokenFromComponent(componentId = 1, tokenId = 1))
            assertTrue(populatedService.linkTokenToComponent(componentId = 1, tokenId = 1))
            assertTrue(populatedService.getTokenIdsForComponent(componentId = 1).contains(1))
        }

        @Test
        fun `re-linking after removeLinksForToken is allowed`() {
            populatedService.removeLinksForToken(tokenId = 2)
            assertTrue(populatedService.linkTokenToComponent(componentId = 1, tokenId = 2))
            assertEquals(listOf(1), populatedService.getComponentIdsForToken(tokenId = 2))
        }
    }

    @Nested
    inner class UnlinkTokens {
        @Test
        fun `unlinking existing token from component returns true`() {
            assertTrue(populatedService.unlinkTokenFromComponent(componentId = 1, tokenId = 1))
            assertEquals(listOf(2), populatedService.getTokenIdsForComponent(componentId = 1))
        }

        @Test
        fun `unlinking non-existent pair returns false`() {
            assertFalse(populatedService.unlinkTokenFromComponent(componentId = 1, tokenId = 99))
            assertFalse(emptyService.unlinkTokenFromComponent(componentId = 1, tokenId = 1))
        }

        @Test
        fun `unlinking from one component does not remove link on another component`() {
            assertTrue(populatedService.unlinkTokenFromComponent(componentId = 1, tokenId = 2))
            assertEquals(listOf(2), populatedService.getComponentIdsForToken(tokenId = 2))
        }

        @Test
        fun `unlinking the same pair twice returns false on second attempt`() {
            assertTrue(populatedService.unlinkTokenFromComponent(componentId = 1, tokenId = 1))
            assertFalse(populatedService.unlinkTokenFromComponent(componentId = 1, tokenId = 1))
        }
    }

    @Nested
    inner class LookupAndCleanup {
        @Test
        fun `getTokenIdsForComponent returns linked token ids or empty list`() {
            assertEquals(listOf(1, 2), populatedService.getTokenIdsForComponent(componentId = 1))
            assertTrue(emptyService.getTokenIdsForComponent(componentId = 1).isEmpty())
        }

        @Test
        fun `getComponentIdsForToken returns linked component ids or empty list`() {
            assertEquals(listOf(1, 2), populatedService.getComponentIdsForToken(tokenId = 2))
            assertTrue(emptyService.getComponentIdsForToken(tokenId = 99).isEmpty())
        }

        @Test
        fun `removeLinksForComponent removes all links for that component only`() {
            populatedService.removeLinksForComponent(componentId = 1)

            assertTrue(populatedService.getTokenIdsForComponent(componentId = 1).isEmpty())
            assertEquals(listOf(2), populatedService.getComponentIdsForToken(tokenId = 2))
        }

        @Test
        fun `removeLinksForToken removes all links for that token only`() {
            populatedService.removeLinksForToken(tokenId = 2)

            assertEquals(listOf(1), populatedService.getTokenIdsForComponent(componentId = 1))
            assertTrue(populatedService.getTokenIdsForComponent(componentId = 2).isEmpty())
        }

        // Inside LookupAndCleanup:
        @Test
        fun `getAllLinks returns empty list when no links exist and all links when populated`() {
            assertTrue(emptyService.getAllLinks().isEmpty())
            assertEquals(3, populatedService.getAllLinks().size)
        }

        @Test
        fun `non-existent or boundary ids return empty results and false on unlink`() {
            assertTrue(populatedService.getTokenIdsForComponent(componentId = 0).isEmpty())
            assertTrue(populatedService.getComponentIdsForToken(tokenId = -1).isEmpty())
            assertFalse(populatedService.unlinkTokenFromComponent(componentId = 0, tokenId = -1))
        }
    }

    @Nested
    inner class UsageAndImpactQueries {
        @Test
        fun `token impact returns all dependent component ids or empty when unused`() {
            assertEquals(listOf(1, 2), populatedService.getComponentIdsForToken(tokenId = 2))
            assertEquals(listOf(1), populatedService.getComponentIdsForToken(tokenId = 1))
            assertTrue(populatedService.getComponentIdsForToken(tokenId = 99).isEmpty())
            assertTrue(emptyService.getComponentIdsForToken(tokenId = 2).isEmpty())
        }

        @Test
        fun `component dependency returns all linked token ids or empty when unlinked`() {
            assertEquals(listOf(1, 2), populatedService.getTokenIdsForComponent(componentId = 1))
            assertEquals(listOf(2), populatedService.getTokenIdsForComponent(componentId = 2))
            assertTrue(populatedService.getTokenIdsForComponent(componentId = 99).isEmpty())
            assertTrue(emptyService.getTokenIdsForComponent(componentId = 1).isEmpty())
        }

        @Test
        fun `usage counts per token reflect active links and update after unlink or removal`() {
            val initialCounts = populatedService.getAllLinks().groupingBy { it.tokenId }.eachCount()
            assertEquals(1, initialCounts[1])
            assertEquals(2, initialCounts[2])
            assertEquals(null, initialCounts[3]) // Unused token has 0 links

            populatedService.unlinkTokenFromComponent(componentId = 2, tokenId = 2)
            val afterUnlinkCounts = populatedService.getAllLinks().groupingBy { it.tokenId }.eachCount()
            assertEquals(1, afterUnlinkCounts[2])

            populatedService.removeLinksForToken(tokenId = 2)
            val afterRemoveCounts = populatedService.getAllLinks().groupingBy { it.tokenId }.eachCount()
            assertEquals(null, afterRemoveCounts[2])
        }

        @Test
        fun `distinct linked tokens and components match active associations`() {
            val links = populatedService.getAllLinks()
            assertEquals(3, links.size)
            assertEquals(setOf(1, 2), links.map { it.tokenId }.toSet())
            assertEquals(setOf(1, 2), links.map { it.componentId }.toSet())
            assertTrue(emptyService.getAllLinks().isEmpty())
        }
    }

    @Nested
    inner class Persistence {
        @TempDir
        lateinit var tempDir: Path

        private fun tempJsonFile(name: String = "tokenComponents.json"): File = tempDir.resolve(name).toFile()

        @Test
        fun `store writes links to json file`() {
            val file = tempJsonFile()
            val service = TokenComponentService(JSONSerializer(file))
            service.linkTokenToComponent(componentId = 1, tokenId = 1)
            service.linkTokenToComponent(componentId = 1, tokenId = 2)

            service.store()

            assertTrue(file.exists())
            assertTrue(file.length() > 0L)
        }

        @Test
        fun `load restores all stored token-component links`() {
            val file = tempJsonFile()
            val writer = TokenComponentService(JSONSerializer(file))
            writer.linkTokenToComponent(componentId = 1, tokenId = 1)
            writer.linkTokenToComponent(componentId = 1, tokenId = 2)
            writer.linkTokenToComponent(componentId = 2, tokenId = 2)
            writer.store()

            val reader = TokenComponentService(JSONSerializer(file))
            reader.load()

            assertEquals(3, reader.getAllLinks().size)
            assertEquals(listOf(1, 2), reader.getTokenIdsForComponent(componentId = 1))
            assertEquals(listOf(2), reader.getTokenIdsForComponent(componentId = 2))
            assertEquals(listOf(1, 2), reader.getComponentIdsForToken(tokenId = 2))
        }

        @Test
        fun `reloaded service still blocks duplicate links`() {
            val file = tempJsonFile()
            val writer = TokenComponentService(JSONSerializer(file))
            writer.linkTokenToComponent(componentId = 1, tokenId = 4)
            writer.store()

            val reloaded = TokenComponentService(JSONSerializer(file))
            reloaded.load()

            assertFalse(reloaded.linkTokenToComponent(componentId = 1, tokenId = 4))
            assertEquals(1, reloaded.getAllLinks().size)
        }

        @Test
        fun `store and load handle empty links list`() {
            val file = tempJsonFile()
            val writer = TokenComponentService(JSONSerializer(file))
            writer.store()

            val reloaded = TokenComponentService(JSONSerializer(file))
            reloaded.load()

            assertTrue(reloaded.getAllLinks().isEmpty())
        }

        @Test
        fun `store reflects unlinks and cascade removals after reload`() {
            val file = tempJsonFile()
            val service = TokenComponentService(JSONSerializer(file))
            service.linkTokenToComponent(componentId = 1, tokenId = 1)
            service.linkTokenToComponent(componentId = 1, tokenId = 2)
            service.linkTokenToComponent(componentId = 2, tokenId = 2)

            service.unlinkTokenFromComponent(componentId = 1, tokenId = 1)
            service.removeLinksForToken(tokenId = 2)
            service.store()

            val reloaded = TokenComponentService(JSONSerializer(file))
            reloaded.load()

            assertTrue(reloaded.getAllLinks().isEmpty())
        }
    }
}
