package dev.glyphcam.effects

/** The current value of every setting of one effect. Immutable; [with] returns a changed copy. */
class Values private constructor(
    private val settings: Map<String, Setting>,
    private val values: Map<String, Any>,
) {
    internal constructor(settings: List<Setting>) :
        this(settings.associateBy { it.id }, settings.associate { it.id to it.default })

    fun int(id: String): Int = read(id)
    fun string(id: String): String = read(id)
    fun bool(id: String): Boolean = read(id)
    fun color(id: String): Int = read(id)

    /** Sliders are clamped to their range; a value the setting cannot use keeps the previous one. */
    fun with(id: String, value: Any): Values {
        val setting = requireNotNull(settings[id]) { "No setting called $id" }
        val accepted = setting.accept(value) ?: return this
        return Values(settings, values + (id to accepted))
    }

    /** Only the settings that differ from their defaults. */
    fun changes(): Map<String, Any> = values.filter { (id, value) -> value != settings.getValue(id).default }

    private inline fun <reified T> read(id: String): T {
        val value = requireNotNull(values[id]) { "No setting called $id" }
        require(value is T) { "$id is not a ${T::class.simpleName}" }
        return value
    }

    override fun equals(other: Any?) = other is Values && other.values == values
    override fun hashCode() = values.hashCode()
    override fun toString() = "Values$values"
}
