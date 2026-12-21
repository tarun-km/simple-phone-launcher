// EasyHome Launcher. Two modules:
//   :core  pure Kotlin (profiles, design audit, metrics, config codec, PIN hashing), unit-tested on the JVM
//   :app   the Android launcher (Jetpack Compose)
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
