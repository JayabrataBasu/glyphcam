package dev.glyphcam.effects

/** The current value of every setting of one effect. Immutable; [with] returns a changed copy. */
class Values private constructor(
    private val settings: Map<String, Setting>,
    private val values: Map<String, Any>,
) {
    internal constructor(settings: List<Setting>) :
        this(settings.associateBy { it.id }, settings.associate { it.id to it.default })

    /** Whether the effect has a setting called [id]. */
    fun has(id: String): Boolean = id in settings

    fun get(id: String): Any = read(id)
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

    /** Like [with], for a change made by the user: a choice also fills in the settings that depend on it. */
    fun choose(id: String, value: Any): Values {
        val changed = with(id, value)
        val setting = settings[id] as? Choice ?: return changed
        return setting.sets(changed.string(id)).entries.fold(changed) { v, (other, filled) -> v.with(other, filled) }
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
