package model

/**
 * Classifies token types with human-readable display labels.
 *
 * @property display label shown in console output and prompts.
 */
enum class Type (
    val display: String
) {
    COLOUR("Colour"),
    TYPOGRAPHY("Typography"),
    SPACING("Spacing"),
    BORDER_WIDTH("Border Width"),
    BORDER_RADIUS("Border Radius"),
    OPACITY("Opacity"),
    SHADOW("Shadow"),
    OTHER("Other"),
}

/**
 * Represents a design token in the system.
 *
 * @property id unique identifier assigned when stored.
 * @property name token name used for lookup and duplicate checks.
 * @property type design category of this token.
 * @property value concrete token value (such as a colour hex code or size).
 * @constructor Creates a [Token] with default values when omitted.
 */
class Token (
    var id: Int = 0,
    var name: String = "",
    var type: Type = Type.OTHER,
    var value: String = "",
) {
    /**
     * Formats this token using its human-readable [Type.display] label.
     *
     * @return formatted multi-line representation of the token.
     */
    override fun toString(): String =
        """
        #$id
        Name: $name
        Type: ${type.display}
        Value: $value
        """.trimIndent() + "\n"
}