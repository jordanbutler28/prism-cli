import io.github.oshai.kotlinlogging.KotlinLogging
import model.Category
import model.Component
import model.State
import model.Token
import model.Type
import persistence.CSSTokenExporter
import persistence.JSONSerializer
import service.ComponentService
import service.TokenComponentService
import service.TokenService
import utils.formatTokenValuePreview
import utils.readNextInt
import utils.readNonBlankLine
import utils.readValidCategory
import utils.readValidDimension
import utils.readValidState
import utils.readValidType
import java.io.File

val tokenService = TokenService(JSONSerializer(File("tokens.json")))
val componentService = ComponentService(JSONSerializer(File("components.json")))
val tokenComponentService = TokenComponentService(JSONSerializer(File("tokenComponents.json")))
private val cssTokenExporter = CSSTokenExporter()
private val logger = KotlinLogging.logger {}

fun main() {
    logger.info { "Prism CLI started" }
    load()
    var running = true

    while (running) {
        printMainMenu()
        when (readNextInt("Choose an option: ")) {
            1 -> {
                tokenMenu()
            }

            2 -> {
                componentMenu()
            }

            3 -> {
                associationMenu()
            }

            4 -> {
                reportsMenu()
            }

            5 -> {
                save()
                println("Saved data to JSON files.")
            }

            6 -> {
                load()
                println("Loaded saved data")
            }

            7 -> {
                exportTokensToCSS()
            }

            0 -> {
                save()
                running = false
                println("Exiting Prism CLI.")
            }

            else -> {
                println("Invalid option. Please try again.")
            }
        }
    }
}

private fun printMainMenu() {
    println(
        """
        === Prism CLI ===
        
        1. Manage Tokens
        2. Manage Components
        3. Manage Token Component Links
        4. Relational Search & Impact Reports
        5. Save Data
        6. Load Data
        7. Export Tokens to CSS
        0. Exit
        
        """.trimIndent(),
    )
}

// --- Token Menu ---

private fun tokenMenu() {
    var inMenu = true
    while (inMenu) {
        println(
            """
            --- Tokens ---
            
            1. Add Token
            2. List Tokens
            3. Update Token
            4. Delete Token
            5. Search Tokens by name/value
            6. Filter By Type
            0. Back
            
            """.trimIndent(),
        )
        when (readNextInt("Choose an option: ")) {
            1 -> addToken()
            2 -> listAllTokens()
            3 -> updateToken()
            4 -> deleteToken()
            5 -> searchTokensMenu()
            6 -> filterTokensByType()
            0 -> inMenu = false
            else -> println("Invalid option. Please try again.")
        }
    }
}

fun addToken() {
    val name = readNonBlankLine("Token name: ")
    if (tokenService.getTokens().any { it.name.equals(name, ignoreCase = true) }) {
        println("A token named '$name' already exists.")
        return
    }

    val rawType = readValidType("Token type: ").trim()
    val type = Type.entries.first { it.display.equals(rawType, ignoreCase = true) }
    val value = readNonBlankLine("Token value: ")

    val token = Token(id = 0, name = name, type = type, value = value)
    tokenService.addToken(token)
    println("Token added with ID ${token.id}.")
}

fun listAllTokens() {
    val tokens = tokenService.getTokens()
    if (tokens.isEmpty()) {
        println("No tokens found.")
        return
    }
    tokens.forEach { printTokenSummary(it) }
}

fun updateToken() {
    val id = readNextInt("Enter token ID to update: ")
    val existing = tokenService.getTokens().firstOrNull { it.id == id }
    if (existing == null) {
        println("Token $id not found.")
        return
    }

    val name = readNonBlankLine("New token name (${existing.name}): ")
    val duplicateName =
        tokenService.getTokens().any {
            it.id != id && it.name.equals(name, ignoreCase = true)
        }
    if (duplicateName) {
        println("Another token named '$name' already exists.")
        return
    }

    val rawType = readValidType("New token type (${existing.type.display}): ").trim()
    val type = Type.entries.first { it.display.equals(rawType, ignoreCase = true) }
    val value = readNonBlankLine("New token value (${existing.value}): ")

    val updated = Token(name = name, type = type, value = value)
    if (tokenService.updateToken(id, updated)) {
        println("Token $id updated.")
    } else {
        println("Token $id not found.")
    }
}

fun deleteToken() {
    val id = readNextInt("Enter token ID to delete: ")
    if (tokenService.deleteToken(id)) {
        tokenComponentService.removeLinksForToken(id)
        println("Token $id deleted and its links cleaned up.")
    } else {
        println("Token $id not found.")
    }
}

fun searchTokensMenu() {
    if (tokenService.getTokens().isEmpty()) {
        println("No tokens stored.")
        return
    }
    val query = readNonBlankLine("Enter search term (name or value): ")
    val matches = tokenService.searchTokens(query)
    if (matches.isEmpty()) {
        println("No tokens matching '$query'.")
    } else {
        println("Matching tokens (${matches.size}):")
        matches.forEach { printTokenSummary(it) }
    }
}

fun filterTokensByType() {
    if (tokenService.getTokens().isEmpty()) {
        println("No tokens stored.")
        return
    }
    val type = readValidType("Token type: ")
    val matches = tokenService.getTokensByType(type)
    if (matches.isEmpty()) {
        println("No tokens found for type '$type'.")
    } else {
        println("Tokens with type '$type' (${matches.size}):")
        matches.forEach { printTokenSummary(it) }
    }
}

// --- Component Menu ---

private fun componentMenu() {
    var inMenu = true
    while (inMenu) {
        println(
            """
            --- Components ---
            
            1. Add Component
            2. List Components
            3. Update Component
            4. Delete Component
            5. Search Components (name)
            6. Find Components by Category
            7. Find Components by State
            0. Back
            
            """.trimIndent(),
        )
        when (readNextInt("Choose an option: ")) {
            1 -> addComponent()
            2 -> listAllComponents()
            3 -> updateComponent()
            4 -> deleteComponent()
            5 -> searchComponents()
            6 -> findCompByCategory()
            7 -> findCompByState()
            0 -> inMenu = false
            else -> println("Invalid option. Please try again.")
        }
    }
}

fun addComponent() {
    val name = readNonBlankLine("Component name: ")
    if (componentService.getComponents().any { it.name.equals(name, ignoreCase = true) }) {
        println("A component named '$name' already exists.")
        return
    }

    val rawCategory = readValidCategory("Component category: ").trim()
    val category = Category.entries.first { it.display.equals(rawCategory, ignoreCase = true) }

    val rawState = readValidState("Component state: ").trim()
    val state = State.entries.first { it.display.equals(rawState, ignoreCase = true) }

    val minWidth = readValidDimension("Minimum width: ")
    val minHeight = readValidDimension("Minimum height: ")

    val component =
        Component(
            name = name,
            category = category,
            state = state,
            minWidth = minWidth,
            minHeight = minHeight,
        )
    componentService.addComponent(component)
    println("Component added with ID ${component.id}.")
}

fun listAllComponents() {
    val components = componentService.getComponents()
    if (components.isEmpty()) {
        println("No components found.")
        return
    }
    components.forEach { println(it) }
}

fun updateComponent() {
    val id = readNextInt("Enter component ID to update: ")
    val existing = componentService.getComponents().firstOrNull { it.id == id }
    if (existing == null) {
        println("Component $id not found.")
        return
    }

    val name = readNonBlankLine("New component name (${existing.name}): ")
    val duplicateName =
        componentService.getComponents().any {
            it.id != id && it.name.equals(name, ignoreCase = true)
        }
    if (duplicateName) {
        println("Another component named '$name' already exists.")
        return
    }

    val rawCategory = readValidCategory("New component category (${existing.category.display}): ").trim()
    val category = Category.entries.first { it.display.equals(rawCategory, ignoreCase = true) }

    val rawState = readValidState("New component state (${existing.state.display}): ").trim()
    val state = State.entries.first { it.display.equals(rawState, ignoreCase = true) }

    val minWidth = readValidDimension("New minimum width (${existing.minWidth}): ")
    val minHeight = readValidDimension("New minimum height (${existing.minHeight}): ")

    val updated =
        Component(
            name = name,
            category = category,
            state = state,
            minWidth = minWidth,
            minHeight = minHeight,
        )
    if (componentService.updateComponent(id, updated)) {
        println("Component $id updated.")
    } else {
        println("Component $id not found.")
    }
}

fun deleteComponent() {
    val id = readNextInt("Enter component ID to delete: ")
    if (componentService.deleteComponent(id)) {
        tokenComponentService.removeLinksForComponent(id)
        println("Component $id deleted and its links cleaned up.")
    } else {
        println("Component $id not found.")
    }
}

fun searchComponents() {
    if (componentService.getComponents().isEmpty()) {
        println("No components stored.")
        return
    }
    val query = readNonBlankLine("Enter component name to search: ")
    val matches = componentService.searchComponentsByName(query)
    if (matches.isEmpty()) {
        println("No components matching '$query'.")
    } else {
        println("Matching components (${matches.size}):")
        matches.forEach { println(it) }
    }
}

fun findCompByCategory() {
    if (componentService.getComponents().isEmpty()) {
        println("No components stored.")
        return
    }
    val category = readValidCategory("Component category: ")
    val matches = componentService.getComponentsByCategory(category)
    if (matches.isEmpty()) {
        println("No components found for category '$category'.")
    } else {
        println("Components in category '$category' (${matches.size}):")
        matches.forEach { println(it) }
    }
}

fun findCompByState() {
    if (componentService.getComponents().isEmpty()) {
        println("No components stored.")
        return
    }
    val state = readValidState("Component state: ")
    val matches = componentService.getComponentsByState(state)
    if (matches.isEmpty()) {
        println("No components found for state '$state'.")
    } else {
        println("Components in state '$state' (${matches.size}):")
        matches.forEach { println(it) }
    }
}

// --- Token-Component Association Menu ---

private fun associationMenu() {
    var inMenu = true
    while (inMenu) {
        println(
            """
            --- Token Component Links ---
            
            1. Link Token to Component
            2. Unlink Token from Component
            3. List All Links
            0. Back
            
            """.trimIndent(),
        )
        when (readNextInt("Choose an option: ")) {
            1 -> linkTokenToComponent()
            2 -> unlinkTokenFromComponent()
            3 -> listAllLinks()
            0 -> inMenu = false
            else -> println("Invalid option. Please try again.")
        }
    }
}

fun linkTokenToComponent() {
    val componentId = readNextInt("Enter component ID: ")
    val component = componentService.getComponents().firstOrNull { it.id == componentId }
    if (component == null) {
        println("Component $componentId not found.")
        return
    }

    val tokenId = readNextInt("Enter token ID: ")
    val token = tokenService.getTokens().firstOrNull { it.id == tokenId }
    if (token == null) {
        println("Token $tokenId not found.")
        return
    }

    if (tokenComponentService.linkTokenToComponent(componentId, tokenId)) {
        println("Linked component '${component.name}' (#$componentId) to token '${token.name}' (#$tokenId).")
    } else {
        println("Component #$componentId is already linked to token #$tokenId.")
    }
}

fun unlinkTokenFromComponent() {
    val componentId = readNextInt("Enter component ID: ")
    if (componentService.getComponents().none { it.id == componentId }) {
        println("Component $componentId not found.")
        return
    }

    val tokenId = readNextInt("Enter token ID: ")
    if (tokenService.getTokens().none { it.id == tokenId }) {
        println("Token $tokenId not found.")
        return
    }

    if (tokenComponentService.unlinkTokenFromComponent(componentId, tokenId)) {
        println("Unlinked component #$componentId from token #$tokenId.")
    } else {
        println("No link found between component #$componentId and token #$tokenId.")
    }
}

fun listAllLinks() {
    val links = tokenComponentService.getAllLinks()
    if (links.isEmpty()) {
        println("No token-component links found.")
        return
    }

    links.forEach { link ->
        val componentName = componentService.getComponents().firstOrNull { it.id == link.componentId }?.name ?: "Unknown Component"
        val tokenName = tokenService.getTokens().firstOrNull { it.id == link.tokenId }?.name ?: "Unknown Token"
        println("Component #${link.componentId} ($componentName) <-> Token #${link.tokenId} ($tokenName)")
    }
}

// --- Usage & Impact Reports Menu ---

private fun reportsMenu() {
    var inMenu = true
    while (inMenu) {
        println(
            """
            --- Usage & Impact Reports ---
            
            1. Token Impact Report
            2. Component Dependency Report
            3. Token Usage Summary & Unused Tokens
            4. Design System Overview
            0. Back
            
            """.trimIndent(),
        )
        when (readNextInt("Choose an option: ")) {
            1 -> tokenImpactReport()
            2 -> componentDependencyReport()
            3 -> tokenUsageSummaryReport()
            4 -> systemOverviewReport()
            0 -> inMenu = false
            else -> println("Invalid option. Please try again.")
        }
    }
}

fun tokenImpactReport() {
    val tokenId = readNextInt("Enter token ID: ")
    val token = tokenService.getTokens().firstOrNull { it.id == tokenId }
    if (token == null) {
        println("Token $tokenId not found.")
        return
    }

    val affectedIds = tokenComponentService.getComponentIdsForToken(tokenId).toSet()
    val affectedComponents = componentService.getComponents().filter { it.id in affectedIds }

    println("\n=== Impact Report: Token #${token.id} '${token.name}' (${token.type.display}: ${formatTokenValuePreview(token)}) ===")
    if (affectedComponents.isEmpty()) {
        println("No components currently use this token (safe to modify or remove).")
        return
    }

    println("Affected components (${affectedComponents.size}):")
    affectedComponents.forEach { comp ->
        println("  - #${comp.id} ${comp.name} [${comp.category.display} | ${comp.state.display}]")
    }
}

fun componentDependencyReport() {
    val componentId = readNextInt("Enter component ID: ")
    val component = componentService.getComponents().firstOrNull { it.id == componentId }
    if (component == null) {
        println("Component $componentId not found.")
        return
    }

    val linkedTokenIds = tokenComponentService.getTokenIdsForComponent(componentId).toSet()
    val linkedTokens = tokenService.getTokens().filter { it.id in linkedTokenIds }

    println("\n=== Dependency Report: Component #${component.id} '${component.name}' (${component.category.display}) ===")
    if (linkedTokens.isEmpty()) {
        println("This component has no linked design tokens.")
        return
    }

    println("Linked tokens (${linkedTokens.size}):")
    linkedTokens.forEach { token ->
        println("  - #${token.id} ${token.name} [${token.type.display}] = ${formatTokenValuePreview(token)}")
    }
}

fun tokenUsageSummaryReport() {
    val tokens = tokenService.getTokens()
    if (tokens.isEmpty()) {
        println("No tokens available to report on.")
        return
    }

    val links = tokenComponentService.getAllLinks()
    val countsByTokenId = links.groupingBy { it.tokenId }.eachCount()

    println("\n=== Token Usage Summary ===")
    tokens
        .sortedByDescending { countsByTokenId[it.id] ?: 0 }
        .forEach { token ->
            val count = countsByTokenId[token.id] ?: 0
            val status = if (count == 0) " [UNUSED]" else ""
            println("  - #${token.id} ${token.name} (${token.type.display}: ${formatTokenValuePreview(token)}): $count component(s)$status")
        }
}

fun systemOverviewReport() {
    val tokens = tokenService.getTokens()
    val components = componentService.getComponents()
    val links = tokenComponentService.getAllLinks()

    val usedTokenIds = links.map { it.tokenId }.toSet()
    val styledComponentIds = links.map { it.componentId }.toSet()

    val unusedTokenCount = tokens.count { it.id !in usedTokenIds }
    val unstyledComponentCount = components.count { it.id !in styledComponentIds }
    val avgTokensPerComponent = if (components.isEmpty()) 0.0 else links.size.toDouble() / components.size

    println(
        """
        === Design System Overview ===
        
        Total Tokens:              ${tokens.size}
        Total Components:          ${components.size}
        Total Active Links:        ${links.size}
        Unused Tokens:             $unusedTokenCount
        Components Without Tokens: $unstyledComponentCount
        Avg Tokens / Component:    ${"%.2f".format(avgTokensPerComponent)}
        
        """.trimIndent(),
    )
}

// Token Colour Preview Display Helper

private fun printTokenSummary(token: Token) {
    println("#${token.id}")
    println("Name: ${token.name}")
    println("Type: ${token.type.display}")
    println("Value: ${formatTokenValuePreview(token)}")
}

// Persistence

fun save() {
    try {
        tokenService.store()
        componentService.store()
        tokenComponentService.store()
    } catch (e: Exception) {
        System.err.println("Error writing to file: $e")
    }
}

fun load() {
    try {
        val tokensFile = File("tokens.json")
        if (tokensFile.exists() && tokensFile.length() > 0L) {
            tokenService.load()
        }

        val componentsFile = File("components.json")
        if (componentsFile.exists() && componentsFile.length() > 0L) {
            componentService.load()
        }

        val linksFile = File("tokenComponents.json")
        if (linksFile.exists() && linksFile.length() > 0L) {
            tokenComponentService.load()
        }
    } catch (e: Exception) {
        logger.error(e) { "Error reading from file" }
        e.printStackTrace()
    }
}

fun exportTokensToCSS() {
    val tokens = tokenService.getTokens()
    if (tokens.isEmpty()) {
        println("No tokens available to export.")
        return
    }

    val rawPath = readNonBlankLine("Enter output .css file path (e.g. tokens.css): ")
    val targetFile = File(rawPath.trim())

    try {
        cssTokenExporter.exportToFile(tokens, targetFile)
        val resolvedFile =
            if (targetFile.path.endsWith(".css", ignoreCase = true)) {
                targetFile
            } else {
                File("${targetFile.path}.css")
            }
        println("Exported ${tokens.size} token(s) to ${resolvedFile.path}.")
    } catch (e: Exception) {
        logger.error(e) { "Failed to export tokens to CSS" }
        println("Could not export CSS file: ${e.message ?: "unknown error"}.")
    }
}
