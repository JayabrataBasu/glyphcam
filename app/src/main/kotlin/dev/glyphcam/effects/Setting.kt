package dev.glyphcam.effects

/** One adjustable setting. The settings screen, saved looks and random looks are built from these. */
sealed interface Setting {
    val id: String
    val label: String
    val group: String
    val visibleWhen: (Values) -> Boolean
    val default: Any

    /** The value to store when [value] is requested, or null if it cannot be used at all. */
    fun accept(value: Any): Any?
}

private val always: (Values) -> Boolean = { true }

class Slider(
    override val id: String, override val label: String, override val group: String,
    val min: Int, val max: Int, override val default: Int,
    override val visibleWhen: (Values) -> Boolean = always,
) : Setting {
    init {
        require(min <= max) { "$id: min $min is above max $max" }
        require(default in min..max) { "$id: default $default is outside $min..$max" }
    }

    override fun accept(value: Any): Any? = (value as? Int)?.coerceIn(min, max)
}

class Choice(
    override val id: String, override val label: String, override val group: String,
    val options: List<String>, override val default: String,
    /** Other settings to fill in when the user picks an option, such as the characters of a ramp. */
    val sets: (String) -> Map<String, Any> = { emptyMap() },
    override val visibleWhen: (Values) -> Boolean = always,
) : Setting {
    init {
        require(default in options) { "$id: default $default is not an option" }
    }

    override fun accept(value: Any): Any? = value.takeIf { it in options }
}

class Toggle(
    override val id: String, override val label: String, override val group: String,
    override val default: Boolean,
    override val visibleWhen: (Values) -> Boolean = always,
) : Setting {
    override fun accept(value: Any): Any? = value as? Boolean
}

class TextInput(
    override val id: String, override val label: String, override val group: String,
    override val default: String,
    override val visibleWhen: (Values) -> Boolean = always,
    /** The most lines the box shows; above 1 the user can start new lines. */
    val lines: Int = 1,
) : Setting {
    override fun accept(value: Any): Any? = value as? String
}

/** A colour as an ARGB integer. */
class ColorPick(
    override val id: String, override val label: String, override val group: String,
    override val default: Int,
    override val visibleWhen: (Values) -> Boolean = always,
) : Setting {
    override fun accept(value: Any): Any? = value as? Int
}
