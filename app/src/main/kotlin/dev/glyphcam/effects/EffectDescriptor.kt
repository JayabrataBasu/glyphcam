package dev.glyphcam.effects

data class EffectDescriptor(
    val id: String,
    val name: String,
    val category: String,
    val settings: List<Setting>,
) {
    init {
        val ids = settings.map { it.id }
        require(ids.size == ids.toSet().size) { "$id has two settings with the same id" }
    }

    fun defaults(): Values = Values(settings)
}
