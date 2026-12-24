package dev.glyphcam.video

/** One of the three parts of a video picture: brightness, or one of the two colour differences at half size. */
class Plane(val bytes: ByteArray, val rowStride: Int, val pixelStride: Int)

private const val ONE = 1 shl 16
private fun fixed(v: Float) = Math.round(v * ONE)

/** Fills the planes with an even-sized picture, in HD colours and the usual limited range. See-through pixels are laid over black. */
fun fromArgb(argb: IntArray, w: Int, h: Int, y: Plane, u: Plane, v: Plane) {
    val kr = 0.2126f; val kb = 0.0722f
    val kg = 1 - kr - kb
    val yr = fixed(kr * 219 / 255); val yg = fixed(kg * 219 / 255); val yb = fixed(kb * 219 / 255)
    val su = 224f / 255 / (2 * (1 - kb))
    val sv = 224f / 255 / (2 * (1 - kr))
    val ur = fixed(-kr * su); val ug = fixed(-kg * su); val ub = fixed((1 - kb) * su)
    val vr = fixed((1 - kr) * sv); val vg = fixed(-kg * sv); val vb = fixed(-kb * sv)
    for (top in 0 until h step 2) for (left in 0 until w step 2) {
        var sr = 0; var sg = 0; var sb = 0
        for (dy in 0..1) for (dx in 0..1) {
            val p = argb[(top + dy) * w + left + dx]
            val a = p ushr 24
            var r = p shr 16 and 0xFF
            var g = p shr 8 and 0xFF
            var b = p and 0xFF
            if (a != 255) { r = r * a / 255; g = g * a / 255; b = b * a / 255 }
            y.bytes[(top + dy) * y.rowStride + (left + dx) * y.pixelStride] = (16 + (yr * r + yg * g + yb * b + ONE / 2 shr 16)).toByte()
            sr += r; sg += g; sb += b
        }
        // The colour of four pixels together.
        u.bytes[top / 2 * u.rowStride + left / 2 * u.pixelStride] = (128 + (ur * sr + ug * sg + ub * sb + 2 * ONE shr 18)).toByte()
        v.bytes[top / 2 * v.rowStride + left / 2 * v.pixelStride] = (128 + (vr * sr + vg * sg + vb * sb + 2 * ONE shr 18)).toByte()
    }
}
