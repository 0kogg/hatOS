plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

group = "com.hui"
version = "0.1.0-prototype"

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
}

compose.desktop {
    application {
        mainClass = "com.hui.preview.HuiDesktopPreviewKt"
        jvmArgs += listOf("-Dsun.java2d.uiScale=1.0")
    }
}

tasks.register<JavaExec>("verifyScreens") {
    group = "verification"
    description = "Renders key HUI (HelloUI) Prototype screens headlessly via ImageComposeScene"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.hui.render.HeadlessVerifyKt")
    args(project.findProperty("verifyOutDir")?.toString() ?: "build/verify-screens")
}
