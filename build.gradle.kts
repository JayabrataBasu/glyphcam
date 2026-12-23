buildscript {
    dependencies {
        // Android Gradle Plugin 9 has Kotlin built in; this pins which Kotlin it uses.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
}
