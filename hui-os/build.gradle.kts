plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

group = "com.hui.os"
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
    implementation(project(":hui-systemui"))
    implementation(project(":hui-launcher"))
    implementation(project(":hui-settings"))
    implementation(project(":hui-apps"))
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.runtime:runtime:1.13.0")
    implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
    implementation("org.jetbrains.compose.ui:ui:1.13.0")
    implementation("org.jetbrains.compose.animation:animation:1.13.0")
    implementation("org.jetbrains.compose.material3:material3:1.13.0")
}

compose.desktop {
    application {
        mainClass = "com.hui.os.preview.HuiDesktopPreviewKt"
        jvmArgs += listOf("-Dsun.java2d.uiScale=1.0")
        nativeDistributions {
            packageName = "hatOS"
            packageVersion = project.version.toString()
        }
    }
}

tasks.register<JavaExec>("verifyScreens") {
    group = "verification"
    description = "Renders Android 17 QPR2 Pixel 10 verification captures headlessly via ImageComposeScene"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.hui.os.verify.HeadlessVerifyKt")
    args(project.findProperty("verifyOutDir")?.toString() ?: "build/verify-screens")
}

val verifyPhone by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Checks lockscreen security, shared settings, notifications and local app behavior"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.PhoneVerificationKt")
}
tasks.named("check") { dependsOn(verifyPhone) }
