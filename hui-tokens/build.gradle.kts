plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

group = "com.hui.tokens"
version = "17.2.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.runtime:runtime:1.13.0")
    implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
    implementation("org.jetbrains.compose.ui:ui:1.13.0")
    implementation("org.jetbrains.compose.animation:animation:1.13.0")
    implementation("org.jetbrains.compose.material3:material3:1.13.0")
    implementation("com.google.errorprone:error_prone_annotations:2.36.0")
    implementation("androidx.annotation:annotation-jvm:1.9.1")
    testImplementation(kotlin("test"))
    testImplementation(compose.desktop.currentOs)
}
