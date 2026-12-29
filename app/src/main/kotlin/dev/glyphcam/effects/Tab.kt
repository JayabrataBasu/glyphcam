package dev.glyphcam.effects

/** Short ways to write down the settings of one style, all in one tab named [name]. */
internal class Tab(private val name: String) {
    fun amount(id: String, label: String, min: Int, max: Int, default: Int, visible: (Values) -> Boolean = { true }) =
        Slider(id, label, name, min, max, default, visible)
    fun pick(id: String, label: String, vararg options: String, default: String = options[0], sets: (String) -> Map<String, Any> = { emptyMap() }) =
        Choice(id, label, name, options.toList(), default, sets)
    fun color(id: String, label: String, default: Long, visible: (Values) -> Boolean = { true }) =
        ColorPick(id, label, name, default.toInt(), visible)
    fun switch(id: String, label: String, default: Boolean, visible: (Values) -> Boolean = { true }) = Toggle(id, label, name, default, visible)
    fun centre() = arrayOf<Setting>(amount("x", "Centre X", 0, 100, 50), amount("y", "Centre Y", 0, 100, 50))
    fun variation(visible: (Values) -> Boolean = { true }) = amount("seed", "Variation", 1, 50, 1, visible)
}
