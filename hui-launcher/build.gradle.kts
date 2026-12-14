plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

val verifyProfiles by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Checks Launcher3 fallback math, profile bounds and launcher navigation"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.launcher.LauncherVerificationKt")
}

tasks.named("check") { dependsOn(verifyProfiles) }

group = "com.hui.launcher"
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
    implementation(project(":hui-tokens"))
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.runtime:runtime:1.13.0")
    implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
    implementation("org.jetbrains.compose.ui:ui:1.13.0")
    implementation("org.jetbrains.compose.animation:animation:1.13.0")
    implementation("org.jetbrains.compose.material3:material3:1.13.0")
}
