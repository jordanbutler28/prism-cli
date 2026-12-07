package model

/**
 * Represents an association between a [Token] and a [Component].
 *
 * @property tokenId identifier of the linked token.
 * @property componentId identifier of the linked component.
 * @constructor Creates a [TokenComponent] link between a token and component.
 */
data class TokenComponent(
    var componentId: Int = 0,
    var tokenId: Int = 0,
)
