package dev.glyphcam.effects.character

const val STANDARD_RAMP = "@%#*+=-:. "

/** Our own character sets, dense to empty. */
val RAMPS: Map<String, String> = linkedMapOf(
    "Standard" to STANDARD_RAMP,
    "Classic ASCII" to "\$@B%8&WM#*oahkbdpqwmZO0QLCJUYXzcvunxrjft/\\|()1{}[]?-_+~<>i!lI;:,\"^'. ",
    "Ink" to "@&8#o*:·. ",
    "Minimal" to "#+-. ",
    "Forensic" to "MNHQ\$OC?7>!:-;. ",
    "Blocks" to "█▓▒░ ",
    "Bars" to "█▇▆▅▄▃▂▁ ",
    "Quadrants" to "█▙▚▖ ",
    "Braille" to "⣿⣷⣧⣇⡇⡆⡄⡀ ",
    "Numeric" to "8096532471 ",
    "Binary" to "10 ",
    "Hacker" to "#01<>/\\|;:. ",
    "Alpha" to "MWNBHKRADEFGSPQOUVXYZTCJLI ",
    "Dots" to "●◉◎○•· ",
    "Geometric" to "■▲◆●▪▴• ",
    "Math" to "∑∫≈≠±÷×+−· ",
    "Katakana" to "ﾎﾈﾇﾑﾂｵｱｶｻﾀﾅｼﾐﾘｰ･ ",
)
