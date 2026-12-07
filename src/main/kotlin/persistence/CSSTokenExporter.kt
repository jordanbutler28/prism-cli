package persistence

import model.Token
import java.io.File

class CSSTokenExporter {
    fun formatTokensAsCss(tokens: List<Token>): String {
        if (tokens.isEmpty()) {
            return ":root {\n}\n"
        }

        val declarations =
            tokens.joinToString(separator = "\n") { token ->
                val propName = sanitiseTokenName(token.name)
                val cleanValue = token.value.trim()
                "  --$propName: $cleanValue;"
            }

        return ":root {\n$declarations\n}\n"
    }

    fun exportToFile(
        tokens: List<Token>,
        outputFile: File,
    ) {
        val targetFile = ensureCssExtension(outputFile)
        targetFile.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) {
                throw IllegalStateException("Could not create directory: ${parent.absolutePath}")
            }
        }
        val cssContent = formatTokensAsCss(tokens)
        targetFile.writeText(cssContent, Charsets.UTF_8)
    }

    fun sanitiseTokenName(rawName: String): String {
        val slug =
            rawName
                .trim()
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')

        return if (slug.isEmpty()) "token" else slug
    }

    private fun ensureCssExtension(file: File): File {
        val path = file.path
        return if (path.endsWith(".css", ignoreCase = true)) {
            file
        } else {
            File("$path.css")
        }
    }
}
