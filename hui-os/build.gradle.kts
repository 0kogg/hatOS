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
            packageName = "Aurora"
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

val auditSettings by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Step 0 audit harness for the pre-existing Settings app (report only)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.SettingsAuditKt")
}

val auditContacts by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Step 0 audit harness for the pre-existing Contacts app (report only)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.ContactsAuditKt")
}

val auditCamera by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Step 0 audit harness for the pre-existing Camera app (report only)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.CameraAuditKt")
}

val auditPhotos by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Step 0 audit harness for the pre-existing Photos app (report only)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.PhotosAuditKt")
}

val auditFiles by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Step 0 audit harness for the pre-existing Files app (report only)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.FilesAuditKt")
}

val auditMessages by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Step 0 audit harness for the pre-existing Messages app (report only)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.MessagesAuditKt")
}

val auditPhone by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Step 0 audit harness for the pre-existing Phone/Dialer (report only)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.PhoneAuditKt")
}

val auditCalculator by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Step 0 audit harness for the pre-existing Calculator (report only)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.CalculatorAuditKt")
}

val auditClock by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Step 0 audit harness for the pre-existing Clock app (report only)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.ClockAuditKt")
}

val verifyPhone by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Checks lockscreen security, shared settings, notifications and local app behavior"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.hui.os.PhoneVerificationKt")
}
tasks.named("check") { dependsOn(verifyPhone) }
