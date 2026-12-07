package service

import model.Token
import persistence.Serializer

class TokenService(
    serializerType: Serializer,
    ) {
    private var serializer: Serializer = serializerType
    private var tokens = ArrayList<Token>()
    private var lastId = 0

    private fun getId(): Int = ++lastId

    fun addToken(token: Token) {
        token.id = getId()
        tokens.add(token)
    }

    fun getTokens(): List<Token> = tokens

    fun updateToken(
        id: Int,
        updated: Token,
    ): Boolean {
        val index = tokens.indexOfFirst { it.id == id }
        if (index != -1) {
            val oldToken = tokens[index]
            updated.id = id
            tokens[index] = updated
            return true
        }
        return false
    }

    fun deleteToken(id: Int): Boolean = tokens.removeIf { it.id == id }

    /**
     * Searches stored tokens whose [Token.name] or [Token.value] contains [query].
     *
     * @param query substring to match against token names and values (case-insensitive).
     * @return list of matching [Token] instances.
     */
    fun searchTokens(query: String): List<Token> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return tokens.toList()
        return tokens.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.value.contains(trimmed, ignoreCase = true)
        }
    }

    /**
     * Filters stored tokens matching the given [typeName] (display label or enum name).
     *
     * @param typeName token type display label or name to match (case-insensitive).
     * @return list of matching [Token] instances.
     */
    fun getTokensByType(typeName: String): List<Token> {
        val enumType = typeName.trim()
        return tokens.filter {
            it.type.display.equals(enumType, ignoreCase = true) ||
                it.type.name.equals(enumType, ignoreCase = true)
        }
    }

    fun load() {
        val array = serializer.read(Array<Token>::class.java)
        tokens = array.toCollection(ArrayList())
        lastId = tokens.maxOfOrNull { it.id } ?: 0
    }

    fun store() {
        serializer.write(tokens)
    }
}
